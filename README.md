# Recipie

A Jetpack Compose Android app that turns available ingredients into recipe ideas.

## Firebase setup

The app uses Firebase AI Logic, so your phone can call Gemini directly and no PC
relay or app-source API key is required.

1. Create or select a Firebase project.
2. Open Firebase Console > AI Services > AI Logic.
3. Use the guided setup and select **Gemini Developer API**.
4. Register the Android app with package name `com.example.recipie`.
5. Download `google-services.json` and place it in `app/google-services.json`.
6. Enable Firebase App Check for AI Logic. The app uses the App Check debug provider
   for debug builds and will print a debug secret in Logcat for allow-listing in
   Firebase Console.
7. Build and run the app. It no longer requires your PC to remain on.
