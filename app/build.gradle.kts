import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Module :app : application Android (écrans, navigation, ViewModels, base Room).
// AGP 9 intègre le support Kotlin : le plugin org.jetbrains.kotlin.android n'est pas appliqué.
plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.ksp)
	alias(libs.plugins.room)
	alias(libs.plugins.compose.screenshot)
}

android {
	namespace = "com.touristplus.app"
	compileSdk = libs.versions.android.compileSdk.get().toInt()

	defaultConfig {
		applicationId = "com.touristplus.app"
		minSdk = libs.versions.android.minSdk.get().toInt()
		targetSdk = libs.versions.android.targetSdk.get().toInt()
		versionCode = property("touristplus.versionCode").toString().toInt()
		versionName = property("touristplus.version").toString()
	}

	buildTypes {
		release {
			isMinifyEnabled = true
			isShrinkResources = true
			// Pas encore de clé de publication : la release est signée avec la clé de debug.
			signingConfig = signingConfigs.getByName("debug")
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
		}
	}

	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}

	buildFeatures {
		compose = true
	}

	// Captures des aperçus : ./gradlew :app:updateDebugScreenshotTest
	experimentalProperties["android.experimental.enableScreenshotTest"] = true

	testOptions {
		// Exigé par le rendu des @Preview (ressources compilées disponibles hors appareil).
		unitTests.isIncludeAndroidResources = true
	}
}

room {
	schemaDirectory("$projectDir/schemas")
}

kotlin {
	jvmToolchain(21)
	compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
	implementation(libs.androidx.core.ktx)
	implementation(libs.androidx.activity.compose)
	implementation(libs.androidx.lifecycle.runtime.compose)
	implementation(libs.androidx.lifecycle.viewmodel.compose)
	implementation(libs.androidx.navigation.compose)
	implementation(libs.kotlinx.coroutines.android)
	implementation(libs.kotlinx.serialization.json)
	implementation(platform(libs.compose.bom))
	implementation(libs.compose.ui)
	implementation(libs.compose.ui.graphics)
	implementation(libs.compose.ui.tooling.preview)
	implementation(libs.compose.material3)
	implementation(libs.compose.material.icons.extended)
	debugImplementation(libs.compose.ui.tooling)

	implementation(libs.room.runtime)
	ksp(libs.room.compiler)

	implementation(libs.osmdroid)

	screenshotTestImplementation(libs.screenshot.validation.api)
	screenshotTestImplementation(libs.compose.ui.tooling)

	testImplementation(libs.kotlin.test.junit)
	testImplementation(libs.junit)
}
