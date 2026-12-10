plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.a7.sports"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.a7.sports"; minSdk = 26; targetSdk = 34
        versionCode = 1; versionName = "1.0"
        val key = (project.findProperty("FOOTBALL_DATA_KEY") as String?) ?: ""
        buildConfigField("String", "FD_KEY", "\"$key\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildTypes {
        release {
            isMinifyEnabled = false
            // Explicit: a release build must never be debuggable, whatever a later change does.
            isDebuggable = false
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric reads the app's real resources, so a UI test sees the same strings and colours the app does.
        unitTests.isIncludeAndroidResources = true
    }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("io.coil-kt:coil-svg:2.6.0")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    // Item 46: Robolectric (free, Apache 2.0) runs the real composables on the JVM, no device and no emulator.
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
