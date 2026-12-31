import java.util.Properties
import java.io.FileInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")
    id("com.google.dagger.hilt.android")
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        load(FileInputStream(localPropertiesFile))
    }
}

val apiBaseUrlStaging = localProperties.getProperty("API_BASE_URL_STAGING") ?: "https://staging-api.edumind.edu.vn/api/"

android {
    namespace = "com.edumind.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.edumind.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrlStaging\"")

        val useFakeLessonApi = localProperties.getProperty("USE_FAKE_LESSON_API")?.toBoolean() ?: false
        buildConfigField("boolean", "USE_FAKE_LESSON_API", useFakeLessonApi.toString())

        val useFakeQuizApi = localProperties.getProperty("USE_FAKE_QUIZ_API")?.toBoolean() ?: false
        buildConfigField("boolean", "USE_FAKE_QUIZ_API", useFakeQuizApi.toString())

        val useFakeExerciseApi = localProperties.getProperty("USE_FAKE_EXERCISE_API")?.toBoolean() ?: false
        buildConfigField("boolean", "USE_FAKE_EXERCISE_API", useFakeExerciseApi.toString())

        val useFakeAi = localProperties.getProperty("USE_FAKE_AI")?.toBoolean() ?: false
        buildConfigField("boolean", "USE_FAKE_AI", useFakeAi.toString())

        val useFakePayment = localProperties.getProperty("USE_FAKE_PAYMENT")?.toBoolean() ?: false
        buildConfigField("boolean", "USE_FAKE_PAYMENT", useFakePayment.toString())
    }

    signingConfigs {
        create("release") {
            val storePath = localProperties.getProperty("RELEASE_STORE_FILE")
            if (!storePath.isNullOrBlank()) {
                storeFile = file(storePath)
                storePassword = localProperties.getProperty("RELEASE_STORE_PASSWORD")
                keyAlias = localProperties.getProperty("RELEASE_KEY_ALIAS")
                keyPassword = localProperties.getProperty("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
            val apiBaseUrlProd = localProperties.getProperty("API_BASE_URL_PROD")?.takeIf { it.isNotBlank() } ?: apiBaseUrlStaging
            buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrlProd\"")
            buildConfigField("boolean", "USE_FAKE_LESSON_API", "false")
            buildConfigField("boolean", "USE_FAKE_QUIZ_API", "false")
            buildConfigField("boolean", "USE_FAKE_EXERCISE_API", "false")
            buildConfigField("boolean", "USE_FAKE_AI", "false")
            buildConfigField("boolean", "USE_FAKE_PAYMENT", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kapt {
    arguments {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}


dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Hilt DI
    implementation("com.google.dagger:hilt-android:2.50")
    kapt("com.google.dagger:hilt-android-compiler:2.50")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

    // Retrofit + OkHttp
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Room DB
    implementation("androidx.room:room-runtime:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")

    // Media3 / ExoPlayer
    implementation("androidx.media3:media3-exoplayer:1.2.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.2.1")
    implementation("androidx.media3:media3-ui:1.2.1")

    // Image Loading
    implementation("io.coil-kt:coil-compose:2.5.0")
    implementation("io.coil-kt:coil-svg:2.5.0")
    implementation("androidx.browser:browser:1.7.0")

    // Encrypted Preferences & DataStore
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // WorkManager (offline sync)
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Unit Test ViewModel & Repository
    testImplementation("io.mockk:mockk:1.13.9")
    testImplementation("app.cash.turbine:turbine:1.0.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("com.google.dagger:hilt-android-testing:2.50")
    kaptTest("com.google.dagger:hilt-android-compiler:2.50")

    // Material Icons Extended (cung cấp đầy đủ icon Outlined & Filled)
    implementation("androidx.compose.material:material-icons-extended")
}
