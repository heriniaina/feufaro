import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    linuxX64 {
        binaries {
            executable {

            }
        }
    }
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    
    jvm("desktop")

    afterEvaluate {
        afterEvaluate {
            tasks.configureEach {
                if (
                    name.startsWith("compile")
                    && name.endsWith("KotlinMetadata")
                ) {
                    println("disabling $name")
                    enabled = false
                }
            }
        }
    }
    sourceSets {
        val desktopMain by getting
        
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android) // Koin Android-specific extensions
            implementation(libs.koin.androidx.compose)
            implementation("com.google.zxing:core:3.5.4")
            implementation("androidx.camera:camera-view:1.5.2")
            implementation("androidx.camera:camera-core:1.5.2")
            implementation("androidx.camera:camera-camera2:1.5.2")
            implementation("androidx.camera:camera-lifecycle:1.5.2")
        }
        commonMain.dependencies {
            implementation(compose.components.resources)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.koin.core) // Koin core for shared logic
            implementation(libs.koin.compose) // Koin for Compose Multiplatform UI
            implementation(libs.koin.core.viewmodel) // Koin for KMP ViewModels
            implementation(libs.core) // Dépendance sous-jacente pour XML
            implementation(libs.serialization)
            api(libs.kmp.observableviewmodel.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.androidx.material3)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.compose.viewmodel.navigation)
            implementation(libs.bundles.voyager)
            implementation(libs.cafe.voyager.koin)
            implementation(libs.androidx.material.icons.extended)
            implementation(kotlin("stdlib-jdk8"))
            implementation(compose.desktop.currentOs)
            //implementation("org.jetbrains.compose.foundation:foundation-desktop")
            implementation("com.russhwolf:multiplatform-settings-no-arg:1.3.0")

            //implementation(libs.ktmidi)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
            implementation("com.google.zxing:core:3.5.4")
            implementation("com.google.zxing:javase:3.5.4")
        }
    }
    targets.all {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    freeCompilerArgs.add("-Xexpect-actual-classes")
                }
            }
        }
    }
}

android {
    namespace = "mg.dot.feufaro"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "mg.dot.feufaro"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    debugImplementation(compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "mg.dot.feufaro.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "mg.dot.feufaro"
            packageVersion = "1.0.0"
        }
    }
}
