package com.bytespath.marketplace.data.repository

import android.content.Context
import android.net.Uri
import com.bytespath.marketplace.data.local.TokenManager
import com.bytespath.marketplace.data.models.GenerateContentRequest
import com.bytespath.marketplace.data.models.PostActionResponse
import com.bytespath.marketplace.data.models.PostResponse
import com.bytespath.marketplace.data.remote.MarketplaceApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.Base64

class PostRepository(
    private val api: MarketplaceApi,
    context: Context,
    private val tokenManager: TokenManager? = null
) {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val inMemoryPosts = mutableListOf<PostResponse>()

    private suspend fun readLocalPosts(): Result<List<PostResponse>> {
        val manager = tokenManager ?: return Result.success(inMemoryPosts.toList())
        val saved = manager.getPostsJson()
        if (saved == null) {
            inMemoryPosts.clear()
            return Result.success(emptyList())
        }
        return try {
            val posts = json.decodeFromString(ListSerializer(PostResponse.serializer()), saved)
            inMemoryPosts.clear()
            inMemoryPosts.addAll(posts)
            Result.success(posts)
        } catch (exception: SerializationException) {
            Result.failure(exception)
        }
    }

    private suspend fun saveLocalPosts(posts: List<PostResponse>) {
        inMemoryPosts.clear()
        inMemoryPosts.addAll(posts)
        tokenManager?.savePostsJson(json.encodeToString(ListSerializer(PostResponse.serializer()), posts))
    }

    suspend fun generateContent(request: GenerateContentRequest): Result<PostResponse> {
        val response = try {
            api.generateContent(request)
        } catch (exception: IOException) {
            return Result.failure(
                IllegalStateException(
                    "Could not reach the content API: ${exception.message ?: "network error"}",
                    exception
                )
            )
        } catch (exception: SerializationException) {
            return Result.failure(
                IllegalStateException("The content API returned an invalid response.", exception)
            )
        }

        if (!response.isSuccessful) {
            val errorBody = try {
                response.errorBody()?.string()?.trim()?.take(300)?.takeIf(String::isNotEmpty)
            } catch (exception: IOException) {
                "Could not read error response: ${exception.message ?: "I/O error"}"
            }
            val detail = errorBody?.let { ": $it" }.orEmpty()
            return Result.failure(
                IllegalStateException("Content generation failed (HTTP ${response.code()})$detail")
            )
        }

        val post = response.body()
            ?: return Result.failure(
                IllegalStateException(
                    "Content generation returned HTTP ${response.code()} without a post body."
                )
            )

        return try {
                val postWithLocalImage = persistGeneratedImage(post)
            val localPosts = readLocalPosts().getOrElse { return Result.failure(it) }
                saveLocalPosts((listOf(postWithLocalImage) + localPosts).distinctBy { it.id })
                Result.success(postWithLocalImage)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    private suspend fun persistGeneratedImage(post: PostResponse): PostResponse {
            val imageDataUri = post.generatedImage
                ?.takeIf { it.startsWith("data:", ignoreCase = true) }
                ?: return post

            return withContext(Dispatchers.IO) {
                val decoded = decodeGeneratedImageDataUri(imageDataUri)
                val directory = File(appContext.filesDir, "generated_post_images")
                if (!directory.exists() && !directory.mkdirs()) {
                    throw IOException("Could not create local image storage.")
                }

                val safePostId = post.id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
                if (safePostId.isBlank()) {
                    throw IllegalArgumentException("The generated post has an invalid ID.")
                }

                val destination = File(directory, "$safePostId.${decoded.extension}")
                val temporary = File(directory, "$safePostId.${decoded.extension}.tmp")
                try {
                    temporary.writeBytes(decoded.bytes)
                    if (destination.exists() && !destination.delete()) {
                        throw IOException("Could not replace the saved post image.")
                    }
                    if (!temporary.renameTo(destination)) {
                        throw IOException("Could not save the generated post image.")
                    }
                } finally {
                    if (temporary.exists()) temporary.delete()
                }

                post.copy(generatedImage = Uri.fromFile(destination).toString())
            }
    }

    suspend fun listPosts(status: String? = null): Result<List<PostResponse>> {
        val localPosts = readLocalPosts().getOrElse { return Result.failure(it) }
        val posts = localPosts.map(::withoutPresetImage)
        return Result.success(if (status == null) posts else posts.filter { it.status == status })
    }

    private fun withoutPresetImage(post: PostResponse): PostResponse {
        val image = post.generatedImage ?: return post
        val sampleImageIds = listOf(
            "photo-1504674900247-0877df9cc836",
            "photo-1441986300917-64674bd600d8",
            "photo-1518770660439-4636190af475",
            "photo-1522337360788-8b13dee7a37e",
            "photo-1460925895917-afdab827c52f"
        )
        return if (sampleImageIds.any { image.contains(it) }) {
            post.copy(generatedImage = null)
        } else {
            post
        }
    }

    suspend fun approvePost(postId: String): Result<PostActionResponse> =
        updatePostStatus(postId, "approved")

    suspend fun rejectPost(postId: String): Result<PostActionResponse> =
        updatePostStatus(postId, "rejected")

    private suspend fun updatePostStatus(
        postId: String,
        newStatus: String
    ): Result<PostActionResponse> {
        val localPosts = readLocalPosts().getOrElse { return Result.failure(it) }
        if (localPosts.none { it.id == postId }) {
            return Result.failure(IllegalArgumentException("Post not found on this device"))
        }
        saveLocalPosts(localPosts.map {
            if (it.id == postId) it.copy(status = newStatus) else it
        })
        return Result.success(PostActionResponse(id = postId, status = newStatus))
    }

}

internal data class DecodedGeneratedImage(
    val bytes: ByteArray,
    val extension: String
)

internal fun decodeGeneratedImageDataUri(dataUri: String): DecodedGeneratedImage {
    val separator = dataUri.indexOf(',')
    require(separator > 5) { "Gemini returned an invalid image data URI." }

    val metadata = dataUri.substring(5, separator).split(';')
    require(metadata.size == 2 && metadata[1].equals("base64", ignoreCase = true)) {
        "Gemini returned an unsupported image encoding."
    }
    val extension = when (metadata[0].lowercase()) {
        "image/png" -> "png"
        "image/jpeg" -> "jpg"
        "image/webp" -> "webp"
        else -> throw IllegalArgumentException("Gemini returned an unsupported image type.")
    }

    val encoded = dataUri.substring(separator + 1)
    require(encoded.length <= MAX_GENERATED_IMAGE_BASE64_SIZE) {
        "Generated image exceeds the maximum supported size."
    }
    val imageBytes = try {
        Base64.getDecoder().decode(encoded)
    } catch (exception: IllegalArgumentException) {
        throw IllegalArgumentException("Gemini returned invalid Base64 image data.", exception)
    }
    require(imageBytes.isNotEmpty() && imageBytes.size <= MAX_GENERATED_IMAGE_BYTES) {
        "Generated image exceeds the maximum supported size."
    }

    return DecodedGeneratedImage(imageBytes, extension)
}

private const val MAX_GENERATED_IMAGE_BYTES = 15 * 1024 * 1024
private const val MAX_GENERATED_IMAGE_BASE64_SIZE = 4 * ((MAX_GENERATED_IMAGE_BYTES + 2) / 3)
