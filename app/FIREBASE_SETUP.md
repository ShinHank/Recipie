# Firebase setup for Recipie

The code no longer reads `BuildConfig.GEMINI_API_KEY`. `RecipeAi.kt` now calls Gemini through
**Firebase AI Logic** (Gemini Developer API backend). The key lives in your Firebase project, not in the APK.

## 1. Firebase console
1. Create/open a project at https://console.firebase.google.com
2. Add an Android app with package name `com.example.recipie` (or your real applicationId).
3. Download `google-services.json` -> put it in your **app module folder** (next to `src/`).
4. Build > **AI Logic** > Get started > choose **Gemini Developer API** (free tier, no card). Let it enable the APIs.
5. Build > **App Check** > register the app (Play Integrity). Keep enforcement on for AI Logic.

## 2. Root `build.gradle.kts` (or settings plugins block)
```kotlin
plugins {
    id("com.google.gms.google-services") version "4.4.2" apply false
}
```

## 3. App module `build.gradle.kts`
```kotlin
plugins {
    id("com.google.gms.google-services")
    // ...existing plugins
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:34.14.1"))
    implementation("com.google.firebase:firebase-ai")
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    debugImplementation("com.google.firebase:firebase-appcheck-debug")
}
```
Remove the `GEMINI_API_KEY` `buildConfigField` and the `local.properties` key lookup; you can also drop
`buildFeatures { buildConfig = true }` if nothing else uses it.

## 4. Initialise App Check (add an Application class)
```kotlin
class RecipieApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        Firebase.appCheck.installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) DebugAppCheckProviderFactory.getInstance()
            else PlayIntegrityAppCheckProviderFactory.getInstance()
        )
    }
}
```
and in `AndroidManifest.xml`: `<application android:name=".RecipieApp" ...>`
(`BuildConfig.DEBUG` needs `buildFeatures { buildConfig = true }`.)

Run a debug build once, copy the debug token from Logcat (`DebugAppCheckProvider`), and add it in
Firebase console > App Check > your app > Manage debug tokens.

## Notes
- `INTERNET` permission is already in the manifest.
- Sideloaded release APKs fail Play Integrity; use the debug provider or distribute via Play.

---
# Community sharing (Firestore)

Extra Gradle deps (BoM-managed): `firebase-auth`, `firebase-firestore`.

Firebase console:
1. Build > **Authentication** > Sign-in method > enable **Anonymous**.
2. Build > **Firestore Database** > Create database (production mode).
3. Firestore > **Rules** > paste `firestore.rules` from this zip > Publish.
4. App Check: also register/enforce for Firestore and Authentication if you enforce it (debug token covers debug builds).

How it works: Saved > **Share** publishes a recipe to `shared_recipes`; Home > **Community** lists them with
search, cuisine / difficulty / time filters, "uses my ingredients", "hide saved", "my shares", and
Newest / Most saved sorting. **Save** copies a recipe into your own saved list; **Unshare** deletes your own.

Limits: anonymous accounts are lost on app reinstall (you can no longer unshare older posts). Filtering runs on
the newest/most-saved 200 recipes. There is no report/moderation tool yet.
