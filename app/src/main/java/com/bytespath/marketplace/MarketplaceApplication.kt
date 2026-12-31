package com.bytespath.marketplace
import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import com.bytespath.marketplace.data.local.BusinessProfileStore
import com.bytespath.marketplace.data.local.TokenManager
import com.bytespath.marketplace.data.remote.NetworkModule
import com.bytespath.marketplace.data.remote.PublishingApi
import com.bytespath.marketplace.data.repository.AuthRepository
import com.bytespath.marketplace.data.repository.BusinessRepository
import com.bytespath.marketplace.data.repository.PostRepository
import com.bytespath.marketplace.data.repository.PublishingRepository

class MarketplaceApplication : Application(), ImageLoaderFactory {

    lateinit var tokenManager: TokenManager
    lateinit var businessProfileStore: BusinessProfileStore
    lateinit var authRepository: AuthRepository
    lateinit var businessRepository: BusinessRepository
    lateinit var postRepository: PostRepository
    lateinit var publishingApi: PublishingApi
    lateinit var publishingRepository: PublishingRepository

    override fun onCreate() {
        super.onCreate()

        tokenManager = TokenManager(this)
        businessProfileStore = BusinessProfileStore(this)

        publishingApi = NetworkModule.providePublishingApi(tokenManager)
        authRepository = AuthRepository(this, tokenManager, publishingApi, businessProfileStore)
        val api = NetworkModule.provideMarketplaceApi(tokenManager, authRepository)

        businessRepository = BusinessRepository(api, businessProfileStore)
        postRepository = PostRepository(api, this, tokenManager)

        publishingRepository = PublishingRepository(publishingApi, tokenManager, authRepository)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(SvgDecoder.Factory())
            }
            .build()
    }
}
