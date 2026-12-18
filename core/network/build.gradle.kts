plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "com.example.core.network"
  compileSdk { version = release(37) { minorApiLevel = 0 } }
  defaultConfig { minSdk = 24 }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
}

dependencies {
  api(project(":core:model"))
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.ktor.client.okhttp)
  implementation(libs.ktor.client.websockets)
  implementation(libs.kotlinx.coroutines.core)

  // Supabase direct client dependencies are kept commented out so no client-side API keys
  // are required or bundled in the APK; all providers connect via Backend Proxy or Local Room.
  // api(platform(libs.supabase.bom))
  // api(libs.supabase.postgrest)
  // api(libs.supabase.auth)
  // api(libs.supabase.realtime)
  // api(libs.supabase.storage)
  // api(libs.supabase.functions)
}
