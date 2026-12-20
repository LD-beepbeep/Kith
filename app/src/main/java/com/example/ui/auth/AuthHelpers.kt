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
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val existing = Firebase.auth.currentUser
    if (existing != null) {
        scope.launch {
            runCatching { existing.getIdToken(false).await() }
            onAuthSuccess()
        }
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                runCatching { res.user?.getIdToken(true)?.await() }
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                // Force fresh ID token propagation so immediate Firestore reads never hit stale-token PERMISSION_DENIED
                runCatching { res.user?.getIdToken(true)?.await() }
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }
}

fun onGitHubSignInClicked(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch GitHub Sign-In without an Activity context.")
        return
    }
    val provider = OAuthProvider.newBuilder("github.com")
        .addCustomParameter("allow_signup", "true")
        .build()

    val pending = Firebase.auth.pendingAuthResult
    if (pending != null) {
        scope.launch {
            try {
                val res = pending.await()
                runCatching { res.user?.getIdToken(true)?.await() }
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onAuthError(e.localizedMessage ?: "GitHub Sign-In failed.")
            }
        }
        return
    }

    Firebase.auth.startActivityForSignInWithProvider(activity, provider)
        .addOnSuccessListener { res ->
            scope.launch {
                runCatching { res.user?.getIdToken(true)?.await() }
                onAuthSuccess()
            }
        }
        .addOnFailureListener { e ->
            val msg = e.localizedMessage.orEmpty()
            if (msg.contains("canceled", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true)) {
                onAuthCancelled()
            } else {
                Log.e("Auth", "GitHub Sign-In failed", e)
                onAuthError(msg.ifBlank { "GitHub Sign-In failed." })
            }
        }
}

fun signInWithEmailPassword(
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    scope.launch {
        try {
            val res = Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
            runCatching { res.user?.getIdToken(true)?.await() }
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onAuthError(e.localizedMessage ?: "Could not sign in with email.")
        }
    }
}

fun signUpWithEmailPassword(
    displayName: String,
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    scope.launch {
        try {
            val res = Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val cleanName = displayName.trim().take(50)
            if (cleanName.isNotBlank()) {
                runCatching {
                    res.user?.updateProfile(
                        userProfileChangeRequest { this.displayName = cleanName }
                    )?.await()
                }
            }
            runCatching { res.user?.getIdToken(true)?.await() }
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onAuthError(e.localizedMessage ?: "Could not create account.")
        }
    }
}

fun sendPasswordReset(
    email: String,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val clean = email.trim()
    if (clean.isBlank()) {
        onError("Enter your email address first.")
        return
    }
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(clean).await()
            onSuccess("Password reset email sent to $clean.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Could not send reset email.")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            onBeforeSignOut()
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
