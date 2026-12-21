package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun isGooglePlayServicesAvailable(context: Context): Boolean =
    runCatching {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) ==
            ConnectionResult.SUCCESS
    }.getOrDefault(false)

fun consumePendingGoogleWebSignIn(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val pending = runCatching { Firebase.auth.pendingAuthResult }.getOrNull() ?: return
    pending
        .addOnSuccessListener { onAuthSuccess() }
        .addOnFailureListener { e ->
            if (isWebAuthCancelled(e)) {
                Log.w("Auth", "Pending web Google Sign-In cancelled: ${e.message}")
            } else {
                Log.w("Auth", "Pending web Google Sign-In failed: ${e.message}", e)
                onAuthError(friendlyWebFallbackMessage(e))
            }
        }
}

private fun isWebAuthCancelled(error: Throwable): Boolean {
    val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
    return code == "ERROR_WEB_CONTEXT_CANCELED" || code == "ERROR_WEB_CONTEXT_ALREADY_PRESENTED"
}

private fun friendlyWebFallbackMessage(error: Throwable): String {
    val msg = error.message.orEmpty()
    return if (msg.contains("browser", ignoreCase = true) || msg.contains("No Activity", ignoreCase = true)) {
        "Este dispositivo no cuenta con un navegador compatible para abrir el inicio de sesión de Google. Podés ingresar en modo Vista Previa."
    } else {
        "No se pudo completar el inicio de sesión con Google en este dispositivo. Podés reintentar o ingresar directamente en modo Vista Previa."
    }
}

private fun signInWithGoogleWebProvider(
    activity: Activity,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val pending = runCatching { Firebase.auth.pendingAuthResult }.getOrNull()
    if (pending != null) {
        pending
            .addOnSuccessListener { onAuthSuccess() }
            .addOnFailureListener { e ->
                if (isWebAuthCancelled(e)) {
                    Log.w("Auth", "Google web sign-in cancelled: ${e.message}")
                    onAuthCancelled()
                } else {
                    Log.w("Auth", "Google web sign-in failed: ${e.message}", e)
                    onAuthError(friendlyWebFallbackMessage(e))
                }
            }
        return
    }

    val provider = OAuthProvider.newBuilder("google.com")
        .setScopes(listOf("email", "profile"))
        .build()

    runCatching {
        Firebase.auth.startActivityForSignInWithProvider(activity, provider)
            .addOnSuccessListener { onAuthSuccess() }
            .addOnFailureListener { e ->
                if (isWebAuthCancelled(e)) {
                    Log.w("Auth", "Google web sign-in cancelled: ${e.message}")
                    onAuthCancelled()
                } else {
                    Log.w("Auth", "Google web sign-in failed: ${e.message}", e)
                    onAuthError(friendlyWebFallbackMessage(e))
                }
            }
    }.onFailure { e ->
        Log.w("Auth", "Unable to launch web Google Sign-In flow: ${e.message}", e)
        onAuthError(friendlyWebFallbackMessage(e))
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    if (!isGooglePlayServicesAvailable(context)) {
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
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

@Composable
fun GoogleSignInButton(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = { isLoading = false }
            )
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.auth_cta_google),
                style = MaterialTheme.typography.titleMedium
            )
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
    val activity = context as? Activity
    if (activity == null) {
        onAuthError("No se pudo abrir el inicio de sesión en este momento.")
        return
    }

    // Dispositivos sin Google Play Services (ej. Fire OS / Amazon): usar flujo web OAuth de Google
    if (!isGooglePlayServicesAvailable(context)) {
        Log.i("Auth", "Google Play Services unavailable; launching web OAuth Google Sign-In")
        signInWithGoogleWebProvider(
            activity = activity,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onAuthCancelled = onAuthCancelled
        )
        return
    }

    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        signInWithGoogleWebProvider(
            activity = activity,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onAuthCancelled = onAuthCancelled
        )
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
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipo de credencial inesperado")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: GetCredentialUnsupportedException) {
            Log.w("Auth", "Credential Manager unsupported; falling back to web OAuth", e)
            signInWithGoogleWebProvider(activity, onAuthSuccess, onAuthError, onAuthCancelled)
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.w("Auth", "Credential provider unavailable; falling back to web OAuth", e)
            signInWithGoogleWebProvider(activity, onAuthSuccess, onAuthError, onAuthCancelled)
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google account found via Credential Manager; falling back to web OAuth", e)
            signInWithGoogleWebProvider(activity, onAuthSuccess, onAuthError, onAuthCancelled)
        } catch (e: Exception) {
            Log.w("Auth", "Google Sign-In failed via Credential Manager: ${e.message}", e)
            val msg = e.message.orEmpty()
            if (msg.contains("SERVICE_MISSING", ignoreCase = true) ||
                msg.contains("SERVICE_INVALID", ignoreCase = true) ||
                msg.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                msg.contains("no providers", ignoreCase = true)
            ) {
                signInWithGoogleWebProvider(activity, onAuthSuccess, onAuthError, onAuthCancelled)
            } else {
                onAuthError("No se pudo iniciar sesión con Google en este dispositivo. Podés reintentar o ingresar en modo Vista Previa.")
            }
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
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
