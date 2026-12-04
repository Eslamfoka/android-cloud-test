plugins { id("com.android.application") }
android {
    namespace = "kw.gov.csc.diwani"
    compileSdk = 34
    defaultConfig { applicationId = "kw.gov.csc.diwani"; minSdk = 24; targetSdk = 34; versionCode = 1; versionName = "1.0" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
