package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
}

sealed interface GoogleSignInResult {
    data class Success(val user: FirebaseUser) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Error(val message: String) : GoogleSignInResult
}

suspend fun attemptAutoSignIn(context: Context): GoogleSignInResult? {
    val activity = context.findActivity() ?: return null
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: return null

    return try {
        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val authResult = Firebase.auth.signInWithCredential(
                GoogleAuthProvider.getCredential(idToken, null)
            ).await()
            authResult.user?.let { GoogleSignInResult.Success(it) }
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: NoCredentialException) {
        null
    } catch (_: GetCredentialCancellationException) {
        null
    } catch (e: Exception) {
        Log.w("Auth", "Silent auto sign-in unavailable: ${e.message}")
        null
    }
}

suspend fun onGoogleSignInClicked(context: Context): GoogleSignInResult {
    val activity = context.findActivity()
        ?: return GoogleSignInResult.Error("Unable to find an active screen for Google Sign-In.")
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: return GoogleSignInResult.Error("Google Sign-In is not configured yet for this build.")

    return try {
        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val authResult = Firebase.auth.signInWithCredential(
                GoogleAuthProvider.getCredential(idToken, null)
            ).await()
            val user = authResult.user
                ?: return GoogleSignInResult.Error("Sign-in completed without a user profile.")
            GoogleSignInResult.Success(user)
        } else {
            GoogleSignInResult.Error("Unsupported credential returned by Google Sign-In.")
        }
    } catch (_: GetCredentialCancellationException) {
        Log.w("Auth", "Google Sign-In cancelled by user")
        GoogleSignInResult.Cancelled
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Log.e("Auth", "Credential Manager error during Google Sign-In", e)
        GoogleSignInResult.Error(e.message ?: "Google Sign-In failed. Please try again.")
    } catch (e: Exception) {
        Log.e("Auth", "Unexpected error during Google Sign-In", e)
        GoogleSignInResult.Error(e.message ?: "Could not sign in with Google.")
    }
}

suspend fun signOutFromGoogle(context: Context) {
    withContext(NonCancellable) {
        try {
            val credentialManager = CredentialManager.create(context)
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w("Auth", "Failed to clear credential state: ${e.message}")
        } finally {
            Firebase.auth.signOut()
        }
    }
}
