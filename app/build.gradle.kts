import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(notation = libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.protobuf)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.kotlin.parcelize)
}

val localProps = Properties().also { props ->
    val file = project.rootProject.file("local.properties")
    if (file.exists()) props.load(file.inputStream())
}

android {
    namespace = "fr.harmoniamk.statsmkworld"
    compileSdk = 37

    defaultConfig {
        applicationId = "fr.harmoniamk.statsmkworld"
        minSdk = 28
        targetSdk = 37
        versionCode = 27
        versionName = "4.1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "DISCORD_API_SECRET", localProps.getProperty("DISCORD_API_SECRET", "\"\""))
        buildConfigField("String", "DISCORD_API_CLIENT", localProps.getProperty("DISCORD_API_CLIENT", "\"\""))
        ksp {
            arg(k = "room.schemaLocation", v = "$projectDir/schemas")
        }

    }

    signingConfigs {
        create("release") {
            localProps.getProperty("KEYSTORE_PATH")?.let { storeFile = file(it) }
            storePassword = localProps.getProperty("KEYSTORE_PASSWORD")
            keyPassword = localProps.getProperty("KEY_PASSWORD")
            keyAlias = localProps.getProperty("KEY_ALIAS") ?: "statsmkworld"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isDebuggable = false
            enableUnitTestCoverage = false
            manifestPlaceholders["appLabel"] = "Stats MKWorld"
            buildConfigField("boolean", "IS_DEBUG", "false")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")

        }
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            applicationIdSuffix = ".debug"
            manifestPlaceholders["appLabel"] = "Stats MKWorld (Dev)"
            buildConfigField("boolean", "IS_DEBUG", "true")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui.tooling.preview)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // JetPack COMPOSE
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.fragment.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)


    //Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.database)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.config)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)

    // Traduction sur l'appareil des textes officiels des tournois
    implementation(libs.mlkit.translate)


    // Hilt
    implementation(libs.dagger.hilt.android)
    debugImplementation(libs.androidx.ui.tooling)
    ksp(libs.hilt.android.compiler)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)

    //OkHttp - Retrofit
    implementation(dependencyNotation = libs.okhttp)
    implementation(dependencyNotation = libs.retrofit2.retrofit)
    implementation(dependencyNotation = libs.logging.interceptor)
    // Moshi
    implementation(dependencyNotation = libs.moshi)
    implementation(dependencyNotation = libs.moshi.kotlin)
    implementation(dependencyNotation = libs.moshi.adapters)
    implementation(dependencyNotation = libs.converter.moshi)
    ksp(dependencyNotation = libs.moshi.kotlin.codegen)

    //Room
    implementation( libs.androidx.room.runtime)
    implementation( libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(dependencyNotation = libs.work.runtime)

    implementation(libs.lottie.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore)
    implementation(libs.protobuf.kotlin.lite)
    //Serialization
    implementation(libs.kotlinx.serialization.json)

    // Splashscreen
    implementation(libs.androidx.core.splashscreen)
    implementation(dependencyNotation = libs.androidx.material)

}
protobuf {
    protoc {
        artifact = if (osdetector.os == "osx") {
            val arch = System.getProperty("os.arch")
            val suffix = if (arch == "x86_64") "x86_64" else "aarch_64"
            "${libs.google.protobuf.protoc.get()}:osx-$suffix"
        } else
            libs.google.protobuf.protoc.get().toString()
    }
    plugins {
        generateProtoTasks {
            all().forEach {
                it.builtins {
                    create("java") {
                        option("lite")
                    }
                }
            }
        }
    }
}



