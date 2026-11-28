plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val samsungJars = fileTree("libs") { include("spenremote-*.jar", "sdk-*.jar") }
val hasSamsungSdk = samsungJars.any { it.name.startsWith("spenremote-") } &&
    samsungJars.any { it.name.startsWith("sdk-") }
if (providers.gradleProperty("requireSpenSdk").orNull == "true") {
    check(hasSamsungSdk) { "Place Samsung's spenremote-*.jar and sdk-*.jar in app/libs." }
}

android {
    namespace = "vn.spenairmouse.dex"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    ndkVersion = "27.2.12479018"
    packaging.jniLibs.useLegacyPackaging = true
    externalNativeBuild.ndkBuild.path = file("src/main/jni/Android.mk")

    defaultConfig {
        applicationId = "vn.spenairmouse.dex"
        minSdk = 30
        targetSdk = 35
        versionCode = 15
        versionName = if (hasSamsungSdk) "1.3.7" else "1.3.7-diagnostics"
        buildConfigField("boolean", "HAS_SPEN_SDK", hasSamsungSdk.toString())
        ndk.abiFilters += listOf("arm64-v8a", "x86_64")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        aidl = true
        buildConfig = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    if (hasSamsungSdk) implementation(samsungJars)
}
