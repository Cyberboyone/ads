plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    signingConfigs {
        create("release") {
            storeFile = providers.environmentVariable("NELFUND_RELEASE_STORE_FILE").orNull?.let { path -> rootProject.file(path) }
            storePassword = providers.environmentVariable("NELFUND_RELEASE_STORE_PASSWORD").orNull
            keyAlias = providers.environmentVariable("NELFUND_RELEASE_KEY_ALIAS").orNull
            keyPassword = providers.environmentVariable("NELFUND_RELEASE_KEY_PASSWORD").orNull
        }
    }

    namespace = "com.nelfrefund.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nelfrefund.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.10.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")

    implementation("androidx.room:room-runtime:2.8.3")
    implementation("androidx.room:room-ktx:2.8.3")
    ksp("androidx.room:room-compiler:2.8.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    systemProperty("app.assets.dir", file("src/main/assets").absolutePath)
    testLogging {
        events(org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED)
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    afterTest { descriptor, result ->
        if (result.resultType == org.gradle.api.tasks.testing.TestResult.ResultType.FAILURE) {
            val detail = result.exception?.message?.replace("\n", " ") ?: "Test failed"
            println("::error title=Android unit test failed::${descriptor.className}.${descriptor.name}: $detail")
        }
    }
}

gradle.taskGraph.afterTask { task ->
    if (task.state.failure != null && task.name.startsWith("lint")) {
        val reportDirectory = layout.buildDirectory.dir("reports").get().asFile
        fileTree(reportDirectory).matching { include("lint-results*.txt") }.files.forEach { report ->
            report.readLines().filter { it.contains(": Error:") || it.startsWith("Error:") }.forEach { line ->
                println("::error title=Android lint error::${line.replace("\n", " ")}")
            }
        }
    }
}
