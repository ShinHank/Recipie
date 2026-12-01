package com.example.recipie

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

internal class GoogleAccount(val idToken: String, val displayName: String?)

internal class GoogleSignInCancelled : Exception()

internal suspend fun requestGoogleAccount(context: Context): GoogleAccount {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) {
        error("Google sign-in isn't set up. Enable it in Firebase, add your SHA-1, and re-download google-services.json.")
    }
    val option = GetSignInWithGoogleOption.Builder(context.getString(resId)).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    val credential = try {
        CredentialManager.create(context).getCredential(context, request).credential
    } catch (e: GetCredentialCancellationException) {
        throw GoogleSignInCancelled()
    }
    if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        return GoogleAccount(google.idToken, google.displayName)
    }
    error("Unexpected sign-in response.")
}
