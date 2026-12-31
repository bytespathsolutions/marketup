import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val debugApiBaseUrl = providers.gradleProperty("marketupApiBaseUrl")
    .orElse(providers.environmentVariable("MARKETUP_API_BASE_URL"))
    .getOrElse("https://marketup-api-python-gty7.onrender.com/")
    .let { if (it.endsWith("/")) it else "$it/" }
val productionApiBaseUrl = providers.gradleProperty("marketupProductionApiBaseUrl")
    .orElse(providers.environmentVariable("MARKETUP_PRODUCTION_API_BASE_URL"))
    .orElse("https://marketup-api-python-gty7.onrender.com/")
    .get()
    .trim()
    .let { if (it.endsWith("/")) it else "$it/" }

val validateProductionApiUrl = tasks.register("validateProductionApiUrl") {
    inputs.property("productionApiBaseUrl", productionApiBaseUrl)
    doLast {
        val configuredUrl = inputs.properties["productionApiBaseUrl"] as String
        require(configuredUrl.isNotBlank()) {
            "Configure a public API URL with -PmarketupProductionApiBaseUrl before building a release."
        }
        val uri = URI(configuredUrl)
        require(
            uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() &&
                uri.query == null &&
                uri.fragment == null
        ) {
            "The production API URL must be a public HTTPS base URL without query or fragment."
        }
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(validateProductionApiUrl)
}

android {
    namespace = "com.bytespath.marketplace"
    //noinspection GradleDependency
    compileSdk = 36

    defaultConfig {
        applicationId = "in.bytespath.marketplace"
        minSdk = 26
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BASE_URL", "\"\"")
        manifestPlaceholders["appAuthRedirectScheme"] = "in.bytespath.marketplace"
    }

    signingConfigs {
        create("release") {
            val keystoreFile = file("release.jks")
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("KEY_ALIAS") ?: ""
                keyPassword = System.getenv("KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$debugApiBaseUrl\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "BASE_URL", "\"$productionApiBaseUrl\"")
            val keystoreFile = file("release.jks")
            if (keystoreFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation("androidx.compose.foundation:foundation-layout")
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation("androidx.compose.foundation:foundation")

    implementation(libs.androidx.navigation.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.retrofit)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.kotlinx.serialization.converter)
    implementation(libs.androidx.datastore.preferences)
    implementation("net.openid:appauth:0.11.1")

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}