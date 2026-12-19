import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// versionCode monotono y comun a v1 y v2 (ADR-001): minutos desde 2026-01-01 + 1000.
// Siempre sube, en cualquier rama o maquina; se puede fijar con -PversionCode=N.
// Con configuration-cache, un System.currentTimeMillis() suelto se congela en la caché y builds
// locales seguidas repiten (o bajan) el versionCode. Un ValueSource se recalcula en cada build e
// invalida la caché cuando cambia el minuto.
abstract class MinutesSince2026 : ValueSource<Int, ValueSourceParameters.None> {
    override fun obtain(): Int = (((System.currentTimeMillis() / 1000L) - 1_767_225_600L) / 60L + 1000L).toInt()
}
val lumiVersionCode: Int = (project.findProperty("versionCode") as String?)?.toInt()
    ?: providers.of(MinutesSince2026::class) {}.get()

fun adUnit(prop: String, env: String): String =
    (project.findProperty(prop) as String?) ?: System.getenv(env) ?: ""

android {
    namespace = "com.mejoresiagratis.lumiai"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mejoresiagratis.lumiai"
        minSdk = 26
        targetSdk = 36
        versionCode = lumiVersionCode
        versionName = "2.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // URL pública de la política de privacidad (pendiente de dominio): -PprivacyUrl=… o LUMI_PRIVACY_URL.
        buildConfigField("String", "PRIVACY_URL", "\"${adUnit("privacyUrl", "LUMI_PRIVACY_URL")}\"")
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
            // IDs de PRUEBA de Google en debug: nunca generan impresiones reales.
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_BANNER", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "ADMOB_REWARDED", "\"ca-app-pub-3940256099942544/5224354917\"")
        }
        release {
            isMinifyEnabled = true
            // Símbolos de depuración del código nativo dentro del AAB, para que Play muestre fallos y ANR
            // nativos con nombres de función (aviso de Play Console en la 508556).
            ndk { debugSymbolLevel = "SYMBOL_TABLE" }
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            resValue("string", "app_name", "LumiAI")
            // IDs reales de la cuenta AdMob de LumiAI (los mismos de v1). Banner e intersticial se pasan
            // con -PadmobBanner / -PadmobInterstitial (o variables LUMI_ADMOB_*); vacíos = ese formato no se pide.
            manifestPlaceholders["admobAppId"] = "ca-app-pub-4452549520942931~7390634923"
            buildConfigField("String", "ADMOB_BANNER", "\"${adUnit("admobBanner", "LUMI_ADMOB_BANNER")}\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL", "\"${adUnit("admobInterstitial", "LUMI_ADMOB_INTERSTITIAL")}\"")
            buildConfigField("String", "ADMOB_REWARDED", "\"ca-app-pub-4452549520942931/3592393086\"")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    // El CI pasa -PndkVersion con el NDK que trae el runner para extraer los símbolos nativos.
    // Sin él (p. ej. en el PC) el AAB se genera igual, solo que sin símbolos.
    providers.gradleProperty("ndkVersion").orNull?.let { ndkVersion = it }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "ObsoleteLintCustomCheck")
    }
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
    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)
    implementation(libs.billing.ktx)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
