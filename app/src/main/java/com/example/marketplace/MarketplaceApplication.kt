package com.example.marketplace
import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import com.example.marketplace.data.local.BusinessProfileStore
import com.example.marketplace.data.local.TokenManager
import com.example.marketplace.data.remote.NetworkModule
import com.example.marketplace.data.remote.PublishingApi
import com.example.marketplace.data.repository.AuthRepository
import com.example.marketplace.data.repository.BusinessRepository
import com.example.marketplace.data.repository.PostRepository
import com.example.marketplace.data.repository.PublishingRepository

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
