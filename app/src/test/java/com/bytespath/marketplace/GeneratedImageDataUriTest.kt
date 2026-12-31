package com.bytespath.marketplace

import com.bytespath.marketplace.data.repository.decodeGeneratedImageDataUri
import java.util.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class GeneratedImageDataUriTest {
    @Test
    fun decodesPngDataUriToBytesAndExtension() {
        val imageBytes = byteArrayOf(1, 2, 3, 4)
        val dataUri = "data:image/png;base64,${Base64.getEncoder().encodeToString(imageBytes)}"

        val decoded = decodeGeneratedImageDataUri(dataUri)

        assertArrayEquals(imageBytes, decoded.bytes)
        assertEquals("png", decoded.extension)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedImageMimeType() {
        decodeGeneratedImageDataUri("data:text/plain;base64,aGVsbG8=")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedBase64() {
        decodeGeneratedImageDataUri("data:image/png;base64,not-base64")
    }
}
