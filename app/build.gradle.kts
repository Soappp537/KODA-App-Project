plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.kodaapplication"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.kodaapplication"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // Resource shrinking actively processes/rewrites resource files
            // (unlike a normal debug build), and is the most likely thing
            // newly touching res/drawable/ic_bear_locked.xml -- an unusually
            // large vector (~49,000-character single pathData attribute,
            // pre-existing in the project, not something introduced this
            // session) that's the leading suspect for the "string too large
            // to encode using UTF-8" build warning. Disabling just resource
            // shrinking (keeping code minification) is the safer immediate
            // fix; the real fix is replacing that oversized vector with a
            // simpler asset (see chat notes) -- worth doing regardless of
            // this specific build warning, since a 49KB single path is
            // excessive for an icon either way (APK bloat + slow inflation).
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures{
        viewBinding = true
    }
}

dependencies {
    // Import the Firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:32.8.1"))
    // When using the BoM, don't specify versions in Firebase dependencies
    implementation("com.google.firebase:firebase-analytics")

    implementation("androidx.core:core-ktx:1.13.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("com.google.firebase:firebase-database:20.3.1")
    implementation("com.google.firebase:firebase-storage:20.3.0")
    implementation("com.google.firebase:firebase-auth:22.3.1")
    implementation("com.firebaseui:firebase-ui-auth:8.0.0")
    implementation("com.google.firebase:firebase-firestore-ktx:24.11.1")
    implementation("com.google.firebase:firebase-firestore:24.11.1")
    implementation("androidx.activity:activity-ktx:1.9.0")
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.7")
    implementation("androidx.test:core-ktx:1.5.0")
    implementation("androidx.test.ext:junit-ktx:1.1.5")
    implementation("androidx.annotation:annotation:1.7.1")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0") // provides lifecycleScope
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // TensorFlow Lite: bumped from 2.8.0 (2022) to 2.16.1. Note: the core
    // tensorflow-lite artifact did reach a later 2.17.0 release, but
    // tensorflow-lite-select-tf-ops was never published past 2.16.1 -- so
    // both are pinned to 2.16.1 here to keep them as a matched, actually
    // published pair. org.tensorflow:tensorflow-lite was relocated to
    // com.google.ai.edge.litert:litert going forward; migrating to the new
    // LiteRT artifact is a separate, larger effort (different package
    // coordinates, worth doing with a real build environment to validate the
    // existing .tflite model still loads/infers correctly), so for now this
    // just takes the latest release on the old coordinates.
    implementation("org.tensorflow:tensorflow-lite:2.16.1")
    implementation("org.tensorflow:tensorflow-lite-select-tf-ops:2.16.1")

    // --- Test dependencies ---
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito:mockito-core:3.12.4")
    testImplementation("org.mockito:mockito-android:3.12.4")
    testImplementation("org.easymock:easymock:4.0.2")
    testImplementation("androidx.test:runner:1.4.0")
    testImplementation("androidx.test:rules:1.4.0")
    //noinspection GradleDependency
    testImplementation("org.robolectric:robolectric:4.5.1")
    testImplementation("org.robolectric:shadows-framework:4.6.1")
    testImplementation("org.robolectric:annotations:4.6.1")
    testImplementation("androidx.test.ext:junit:1.2.0-alpha03")

    androidTestImplementation("androidx.test.espresso:espresso-core:3.4.0")
    androidTestImplementation("androidx.test.espresso:espresso-contrib:3.4.0")
    androidTestImplementation("androidx.test.espresso:espresso-intents:3.4.0")
    androidTestImplementation("androidx.test.espresso:espresso-web:3.4.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.3")
    androidTestImplementation("org.hamcrest:hamcrest-library:2.2")
}
