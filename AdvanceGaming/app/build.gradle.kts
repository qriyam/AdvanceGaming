import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// google-services.json আপনি Firebase Console থেকে নামিয়ে app/ ফোল্ডারে রাখবেন।
// ফাইলটি না থাকলে প্লাগইন বন্ধ থাকবে, যাতে বাকি অংশ build হয়।
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun resolveGoogleWebClientId(): String {
    val fromProp = localProps.getProperty("google.web.client.id", "").trim()
    if (fromProp.isNotEmpty()) return fromProp
    val jsonFile = file("google-services.json")
    if (jsonFile.exists()) {
        val text = jsonFile.readText()
        // Firebase google-services.json-এ client_type: 3 (Web client) থাকলে স্বয়ংক্রিয়ভাবে তুলে নেয়
        val webClientRegex = Regex(""""client_id"\s*:\s*"([^"]+)"\s*,\s*"client_type"\s*:\s*3""")
        val webMatch = webClientRegex.find(text)
        if (webMatch != null && webMatch.groupValues.size > 1) {
            return webMatch.groupValues[1]
        }
        val fallbackRegex = Regex(""""client_id"\s*:\s*"([^"]+\.apps\.googleusercontent\.com)"""")
        val fallbackMatch = fallbackRegex.find(text)
        if (fallbackMatch != null && fallbackMatch.groupValues.size > 1) {
            return fallbackMatch.groupValues[1]
        }
    }
    return ""
}

android {
    namespace = "com.advancegaming.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nasah.advance.gaming"
        minSdk = 24
        targetSdk = 36
        versionCode = 8
        versionName = "8.0"
        // Web client ID: local.properties অথবা google-services.json থেকে স্বয়ংক্রিয়ভাবে লোড হয়
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${resolveGoogleWebClientId()}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.coroutines.play.services)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)

    implementation(libs.coil.compose)
    implementation(libs.lottie.compose)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
