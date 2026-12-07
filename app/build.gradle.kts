import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.ultimatealarm.app"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }

    defaultConfig {
        applicationId = "com.ultimatealarm.app"
        minSdk = 26
        targetSdk = 37
        // CI sets both from the tag (docs/RELEASING.md); a local or dry-run build is 1.0.0 with code 1.
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing comes only from CI secrets (env vars); nothing secret is committed.
    val releaseStoreFile = System.getenv("RELEASE_STORE_FILE")

    // Dry run of the release workflow without the keystore secrets (a pull request or a manual run, never a tag):
    // the same R8 release bundle, signed with the debug key so the pipeline can be proven end to end.
    val debugSignedDryRun = releaseStoreFile == null && System.getenv("RELEASE_DEBUG_SIGNED_DRY_RUN") == "true"
    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (releaseStoreFile != null) signingConfig = signingConfigs.getByName("release")
            if (debugSignedDryRun) signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Release code after R8, debug-signed, plus the debug control receiver: the emulator e2e suite runs
        // against it so shrinking/obfuscation bugs (serialization, Hilt, receivers) fail CI, not users.
        create("r8Test") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = true // run-as is needed to read the local log
            matchingFallbacks += listOf("release")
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    sourceSets.getByName("r8Test") {
        kotlin.directories.add("src/debug/kotlin")
        manifest.srcFile("src/debug/AndroidManifest.xml")
    }

    // Exported Room schemas, for MigrationTestHelper in instrumented tests.
    sourceSets
        .getByName("androidTest")
        .assets.directories
        .add("$projectDir/schemas")

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

// A failed unit test prints its whole exception chain, so the CI log shows the cause, and scripts/retry-on-download-failure.sh can
// tell a Maven Central rate limit on Robolectric's android-all download ("response code: 429") from a real failure.
tasks.withType<Test>().configureEach {
    // Robolectric downloads android-all at test time; from the same mirror as Gradle (gradle.properties, ADR-031).
    systemProperty("robolectric.dependency.repo.url", providers.gradleProperty("ultimatealarm.mavenCentralMirror").get())
    systemProperty("robolectric.dependency.repo.id", "MavenCentralMirror")
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    // Hilt's own Kotlin metadata reader is older than the Kotlin compiler; drop this once Hilt ships a newer one.
    ksp(libs.kotlin.metadata.jvm)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.mlkit.text)
    implementation(libs.mlkit.barcode)

    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.room.testing)
    // Screenshot tests of the challenge screens (Robolectric + Roborazzi, ADR-031); references in src/test/screenshots.
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.uiautomator)
    androidTestImplementation(libs.truth)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

/**
 * R-004: the app is offline. Transitive dependencies (ML Kit's datatransport) merge INTERNET and
 * ACCESS_NETWORK_STATE into the manifest; the app manifest removes them and this check keeps it that way.
 */
abstract class VerifyNoNetworkPermissionTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val text = manifest.get().asFile.readText()
        val forbidden =
            listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.ACCESS_WIFI_STATE")
                .filter { Regex("<uses-permission[^>]*android:name=\"${Regex.escape(it)}\"").containsMatchIn(text) }
        if (forbidden.isNotEmpty()) {
            throw GradleException(
                "Merged manifest requests network permissions $forbidden (R-004). Remove them with tools:node=\"remove\".",
            )
        }
    }
}

androidComponents {
    onVariants { variant ->
        val name = "verify${variant.name.replaceFirstChar(Char::uppercase)}NoNetworkPermission"
        val verify =
            tasks.register<VerifyNoNetworkPermissionTask>(name) {
                group = "verification"
                description = "Fails if the merged ${variant.name} manifest requests network permissions."
                manifest.set(variant.artifacts.get(com.android.build.api.artifact.SingleArtifact.MERGED_MANIFEST))
            }
        tasks.named("check") { dependsOn(verify) }
    }
}

// :app:connectedDebugAndroidTest resolves the test platform's own runtime (UTP, JUnit Platform) only when it
// runs, on the emulator. CI resolves it in the build step instead, where a Maven Central 429 can be retried.
tasks.register("prefetchConnectedTestDependencies") {
    group = "build setup"
    description = "Downloads what connected tests resolve at run time, so the emulator step needs no downloads."
    inputs.files(configurations.matching { it.name.startsWith("unified-test-platform") }).withPropertyName("testPlatform")
    doLast { logger.lifecycle("connected-test dependencies resolved") }
}

// The plain `detekt` task skips src/debug (trace recorder, debug control receiver). detekt's debug-variant task
// analyses main and debug together with type resolution (restricted to src/debug, main's types would not resolve).
// Its classpath includes KSP's generated sources (Hilt, Room), so it runs after KSP. CI runs it with `detekt`.
tasks.matching { it.name == "detektDebug" }.configureEach {
    dependsOn("kspDebugKotlin")
}
