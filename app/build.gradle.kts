import com.android.build.api.variant.FilterConfiguration
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

val isBundleTask = gradle.startParameter.taskNames.any { it.contains("bundle", ignoreCase = true) }
val isReleaseApkTask = gradle.startParameter.taskNames.any {
  it.contains("assembleRelease", ignoreCase = true)
}
val enableSplitApks = providers.gradleProperty("splitApks").orNull?.toBoolean()
  ?: (isReleaseApkTask && !isBundleTask)
val targetStore = providers.gradleProperty("targetStore").orNull ?: "all"
val baseVersionCode = providers.gradleProperty("baseVersionCode").orNull?.toIntOrNull()?.coerceAtLeast(1) ?: 1
val appVersionName = providers.gradleProperty("versionName").orNull?.takeIf { it.isNotBlank() } ?: "1.0.$baseVersionCode"

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  val keystoreCredentials = Properties().apply {
    val credsFile = File(rootDir, "keystore/didban-keystore-credentials.txt")
    if (credsFile.isFile) {
      credsFile.inputStream().use { load(it) }
    }
  }

  defaultConfig {
    applicationId = "com.aistudio.didban.vision.qrvw"
    minSdk = 24
    targetSdk = 36
    versionCode = baseVersionCode * 10
    versionName = appVersionName

    buildConfigField("String", "TARGET_STORE", "\"$targetStore\"")
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  splits {
    abi {
      isEnable = enableSplitApks
      reset()
      include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
      isUniversalApk = false
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val repoKeystoreRel = keystoreCredentials.getProperty("KEYSTORE_FILE")
        ?: "keystore/didban-upload-key.jks"
      val repoKeystoreFile = File(rootDir, repoKeystoreRel)
      val keystorePath = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
        ?: repoKeystoreFile.takeIf { it.isFile }?.absolutePath
        ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
        ?: keystoreCredentials.getProperty("STORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
        ?: keystoreCredentials.getProperty("KEY_ALIAS")
        ?: "upload"
      keyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
        ?: keystoreCredentials.getProperty("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  androidResources {
    noCompress += "onnx"
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

androidComponents {
  onVariants(selector().withBuildType("release")) { variant ->
    if (android.splits.abi.isEnable) {
      // Cafe Bazaar & Android Multi-APK ABI priority ordering (64-bit strictly > 32-bit):
      // armeabi-v7a (1) < arm64-v8a (2) < x86 (3) < x86_64 (4)
      val abiCodes = mapOf(
        "armeabi-v7a" to 1,
        "arm64-v8a" to 2,
        "x86" to 3,
        "x86_64" to 4
      )
      variant.outputs.forEach { output ->
        val abi = output.filters.find {
          it.filterType == FilterConfiguration.FilterType.ABI
        }?.identifier
        if (abi != null) {
          val offset = abiCodes[abi] ?: 0
          output.versionCode.set(baseVersionCode * 10 + offset)
        }
      }
    }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

tasks.register("ensureYolov8nModel") {
  val modelFile = layout.projectDirectory.file("src/main/assets/yolov8n.onnx").asFile
  doLast {
    if (modelFile.exists() && modelFile.length() >= 1_000_000L) {
      return@doLast
    }
    modelFile.parentFile.mkdirs()
    val tempFile = File("${modelFile.absolutePath}.tmp")
    val urls = listOf(
      "https://huggingface.co/Kalray/yolov8/resolve/main/yolov8n.onnx",
      "https://huggingface.co/onnx-community/yolov8n-ONNX/resolve/main/onnx/model.onnx"
    )
    val client = HttpClient.newBuilder()
      .followRedirects(HttpClient.Redirect.ALWAYS)
      .connectTimeout(Duration.ofSeconds(15))
      .build()
    for (url in urls) {
      try {
        println("Downloading YOLOv8n ONNX model from $url ...")
        val request = HttpRequest.newBuilder()
          .uri(URI.create(url))
          .timeout(Duration.ofSeconds(60))
          .GET()
          .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofFile(tempFile.toPath()))
        if (response.statusCode() in 200..299 && tempFile.exists() && tempFile.length() >= 1_000_000L) {
          tempFile.copyTo(modelFile, overwrite = true)
          tempFile.delete()
          println("YOLOv8n ONNX model ready: ${modelFile.length()} bytes")
          break
        } else {
          println("YOLOv8n download from $url returned HTTP ${response.statusCode()} (${tempFile.length()} bytes)")
          tempFile.delete()
        }
      } catch (e: Exception) {
        println("Could not download YOLOv8n from $url: ${e.message}")
        tempFile.delete()
      }
    }
  }
}

tasks.register("ensureMobilenetEmbedderModel") {
  val modelFile = layout.projectDirectory.file("src/main/assets/mobilenetv3_embedder.onnx").asFile
  doLast {
    if (modelFile.exists() && modelFile.length() >= 1_000_000L) {
      return@doLast
    }
    modelFile.parentFile.mkdirs()
    val tempFile = File("${modelFile.absolutePath}.tmp")
    val url = "https://huggingface.co/t9749/mobilenetv3-small-features-onnx/resolve/main/mnv3s_feat_fp16.onnx"
    val client = HttpClient.newBuilder()
      .followRedirects(HttpClient.Redirect.ALWAYS)
      .connectTimeout(Duration.ofSeconds(15))
      .build()
    try {
      println("Downloading MobileNetV3-Small embedder ONNX model from $url ...")
      val request = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(60))
        .GET()
        .build()
      val response = client.send(request, HttpResponse.BodyHandlers.ofFile(tempFile.toPath()))
      if (response.statusCode() in 200..299 && tempFile.exists() && tempFile.length() >= 1_000_000L) {
        tempFile.copyTo(modelFile, overwrite = true)
        tempFile.delete()
        println("MobileNetV3-Small embedder ONNX model ready: ${modelFile.length()} bytes")
      } else {
        println("MobileNetV3 download returned HTTP ${response.statusCode()} (${tempFile.length()} bytes)")
        tempFile.delete()
      }
    } catch (e: Exception) {
      println("Could not download MobileNetV3 embedder from $url: ${e.message}")
      tempFile.delete()
    }
  }
}

tasks.named("preBuild").configure {
  dependsOn("ensureYolov8nModel")
  dependsOn("ensureMobilenetEmbedderModel")
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  // implementation(libs.mlkit.image.labeling)
  implementation(libs.onnxruntime.android)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
