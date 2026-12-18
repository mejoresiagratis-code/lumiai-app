import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// versionCode monotono y comun a v1 y v2 (ADR-001): minutos desde 2026-01-01 + 1000.
// Siempre sube, en cualquier rama o maquina; se puede fijar con -PversionCode=N.
val lumiVersionCode: Int = (project.findProperty("versionCode") as String?)?.toInt()
    ?: (((System.currentTimeMillis() / 1000L) - 1_767_225_600L) / 60L + 1000L).toInt()

android {
    namespace = "com.mejoresiagratis.lumiai"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mejoresiagratis.lumiai"
        minSdk = 26
        targetSdk = 36
        versionCode = lumiVersionCode
        versionName = "2.0.0-dev"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("lumiai-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val ksB64 = System.getenv("LUMI_KEYSTORE_BASE64")
            if (!ksB64.isNullOrBlank()) {
                val ksFile = layout.buildDirectory.file("lumi-release.keystore").get().asFile
                ksFile.parentFile.mkdirs()
                val clean = ksB64.filter { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' }
                ksFile.writeBytes(Base64.getDecoder().decode(clean))
                storeFile = ksFile
                storePassword = System.getenv("LUMI_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LUMI_KEY_ALIAS")
                keyPassword = System.getenv("LUMI_KEY_PASSWORD")
            } else {
                // Sin secretos: firma de debug. Instalable para pruebas, Play nunca la aceptara.
                storeFile = file("lumiai-debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            // Se instala JUNTO a la app de Play (v1) en el S26: otro id, otro nombre.
            applicationIdSuffix = ".v2dev"
            versionNameSuffix = "-lab"
            resValue("string", "app_name", "LumiAI v2 lab")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            resValue("string", "app_name", "LumiAI")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "ObsoleteLintCustomCheck")
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:torch"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
