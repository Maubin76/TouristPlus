import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// Module :app : application Android (écrans, navigation, ViewModels, base Room).
// AGP 9 intègre le support Kotlin : le plugin org.jetbrains.kotlin.android n'est pas appliqué.
plugins {
	alias(libs.plugins.android.application)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.ksp)
	alias(libs.plugins.room)
	alias(libs.plugins.compose.screenshot)
}

// Clé de signature de la version release : passée par la CI (-Ptouristplus.keystore…), ou lue dans le
// gradle.properties de l'utilisateur ou dans local.properties (jamais versionnés), comme pour ChessPlus.
// Absente : la release est signée avec la clé de debug, ce qui suffit pour l'installer sur son téléphone.
val kLocal = Properties().apply { rootProject.file("local.properties").takeIf { it.exists() }?.reader()?.use { load(it) } }
val kSigning = { inName: String -> (findProperty("touristplus.$inName") ?: kLocal.getProperty("touristplus.$inName"))?.toString() }
val kKeystore = kSigning("keystore")?.let { file(it) }?.takeIf { it.exists() }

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

	signingConfigs {
		if (kKeystore != null) {
			create("publication") {
				storeFile = kKeystore
				storePassword = kSigning("keyPassword")
				keyAlias = kSigning("keyAlias")
				keyPassword = kSigning("keyPassword")
			}
		}
	}

	buildTypes {
		release {
			isMinifyEnabled = true
			isShrinkResources = true
			signingConfig = signingConfigs.findByName("publication") ?: signingConfigs.getByName("debug")
			// Bibliothèques natives (moteur de carte MapLibre) pour les téléphones 64 bits ARM seulement :
			// tous les téléphones récents. Les autres architectures doubleraient la taille de l'APK.
			ndk { abiFilters += "arm64-v8a" }
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
		}
	}

	compileOptions {
		sourceCompatibility = JavaVersion.VERSION_17
		targetCompatibility = JavaVersion.VERSION_17
	}

	buildFeatures {
		compose = true
		// Version et type de build lus par les mises à jour (vérification en release seulement).
		buildConfig = true
	}

	// Moteur de carte compressé dans l'APK (13 Mo → 4,5 Mo) : l'APK se télécharge hors Play Store, sa
	// taille compte plus que la copie faite à l'installation.
	packaging {
		jniLibs { useLegacyPackaging = true }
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

	implementation(libs.maplibre)

	screenshotTestImplementation(libs.screenshot.validation.api)
	screenshotTestImplementation(libs.compose.ui.tooling)

	testImplementation(libs.kotlin.test.junit)
	testImplementation(libs.junit)
}
