plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// The Firelight kit, shared with the other apps of the family: the submodule firelight_kit, at a fixed version
extra["firelightPackage"] = "app.hearth.roost.firelight"
apply(from = rootProject.file("firelight_kit/firelight.gradle"))

// The name of the update, shared by the whole family. The build workflow reads it from this line for the release title.
val updateName = "Firelight"

/** Puts NOTICE.md, LICENSE and CHANGELOG.md into the app: Licences and "What changed" always show the texts of this repository. */
abstract class CopyLicenceTexts : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val texts: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outDir: DirectoryProperty

    @TaskAction
    fun copyTexts() {
        val dir = outDir.get().asFile.resolve("licences")
        dir.deleteRecursively()
        dir.mkdirs()
        // a missing file stops the build: the app must not ship without its licence
        texts.files.forEach { it.copyTo(dir.resolve(it.name)) }
    }
}

androidComponents {
    onVariants { variant ->
        val task = tasks.register<CopyLicenceTexts>("copyLicenceTexts" + variant.name.replaceFirstChar { it.uppercase() }) {
            texts.from(rootProject.file("NOTICE.md"), rootProject.file("LICENSE"), rootProject.file("CHANGELOG.md"), rootProject.fileTree("licences"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, CopyLicenceTexts::outDir)
    }
}

android {
    namespace = "app.hearth.roost"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.hearth.roost"
        minSdk = 31
        targetSdk = 35
        versionCode = (System.getenv("VERSION_CODE") ?: "11").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "0.3.0-rc31"
        buildConfigField("String", "UPDATE_NAME", "\"$updateName\"")
        buildConfigField("String", "GITHUB_REPO", "\"${System.getenv("GITHUB_REPOSITORY") ?: "robsretroroom/roost_lockscreen"}\"")
        // whose look, buttons and last game Roost follows
        buildConfigField("String", "HEARTH_PACKAGE", "\"app.hearth.home\"")
        manifestPlaceholders["hearth"] = "app.hearth.home"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Roost runs on Android 12 and newer: a call to anything newer stops the build instead of crashing on a device.
    lint {
        fatal += "NewApi"
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Without the release key the APK is signed with the debug key, so it still installs.
            signingConfig = if (System.getenv("KEYSTORE_FILE") != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    packaging {
        resources.excludes += setOf("META-INF/{AL2.0,LGPL2.1,DEPENDENCIES,LICENSE*,NOTICE*}", "META-INF/versions/9/OSGI-INF/MANIFEST.MF")
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("roborazzi.test.record", "true")
            it.environment("LC_ALL", "C.UTF-8")
            // the picture tests are dealt out to several classes, one for each core
            it.maxParallelForks = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
            it.maxHeapSize = "1500m"
            it.testLogging { events("passed", "failed", "skipped"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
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

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

val compose = "2024.10.01" // Hearth's

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:$compose")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // pictures of every screen, drawn by the tests (Shots*Test)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.11.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.11.0")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")

    // on a real Android: DeviceTest
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

/** Compose stays exactly Hearth's version. If a library brings a newer one along, the build stops here. */
val checkCompose by tasks.registering {
    val got = configurations.named("releaseRuntimeClasspath").flatMap { it.incoming.resolutionResult.rootComponent }
    val want = mapOf("androidx.compose.ui:ui" to "1.7.5", "androidx.compose.foundation:foundation" to "1.7.5", "androidx.compose.runtime:runtime" to "1.7.5", "androidx.compose.animation:animation-core" to "1.7.5")
    doLast {
        val seen = HashMap<String, String>(); val todo = ArrayDeque(listOf(got.get())); val done = HashSet<Any>()
        while (todo.isNotEmpty()) { val c = todo.removeFirst(); if (!done.add(c.id)) continue; c.moduleVersion?.let { seen["${it.group}:${it.name}"] = it.version }; c.dependencies.forEach { d -> (d as? org.gradle.api.artifacts.result.ResolvedDependencyResult)?.let { todo += it.selected } } }
        want.forEach { (k, v) -> if (seen[k] != v) throw GradleException("$k is ${seen[k]}, not $v: a library brought another Compose along") }
        println("Built with: " + seen.keys.sorted().joinToString())
        println("Compose is $compose: " + want.keys.joinToString { "$it ${seen[it]}" })
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkCompose) }
