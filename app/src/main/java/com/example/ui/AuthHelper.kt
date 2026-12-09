package com.example.ui

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthResultState {
  data object SignedIn : AuthResultState
  data object Cancelled : AuthResultState
  data object NoSavedCredentials : AuthResultState
  data class Error(val message: String) : AuthResultState
}

object AuthHelper {
  private const val TAG = "VeriScopeAuth"

  suspend fun attemptAutoSignIn(context: Context): AuthResultState {
    if (Firebase.auth.currentUser != null) return AuthResultState.SignedIn
    val cm = CredentialManager.create(context)
    val webClientId = context.getString(R.string.default_web_client_id)
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(webClientId)
      .setAutoSelectEnabled(true)
      .build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(googleIdOption)
      .build()
    return executeCredentialRequest(cm, context, request)
  }

  suspend fun signInWithGoogle(context: Context): AuthResultState {
    val cm = CredentialManager.create(context)
    val webClientId = context.getString(R.string.default_web_client_id)
    val option = GetSignInWithGoogleOption.Builder(webClientId).build()
    val request = GetCredentialRequest.Builder()
      .addCredentialOption(option)
      .build()
    return executeCredentialRequest(cm, context, request)
  }

  private suspend fun executeCredentialRequest(
    cm: CredentialManager,
    context: Context,
    request: GetCredentialRequest,
  ): AuthResultState {
    return try {
      val response = cm.getCredential(context = context, request = request)
      handleCredentialResponse(response)
    } catch (_: GetCredentialCancellationException) {
      AuthResultState.Cancelled
    } catch (_: NoCredentialException) {
      AuthResultState.NoSavedCredentials
    } catch (e: GetCredentialException) {
      Log.w(TAG, "Credential request failed", e)
      AuthResultState.Error(e.message ?: "Google sign-in was unavailable")
    } catch (e: Exception) {
      Log.e(TAG, "Unexpected auth error", e)
      AuthResultState.Error(e.message ?: "Authentication error")
    }
  }

  private suspend fun handleCredentialResponse(response: GetCredentialResponse): AuthResultState {
    val credential = response.credential
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
      Firebase.auth.signInWithCredential(firebaseCred).await()
      return AuthResultState.SignedIn
    }
    return AuthResultState.Error("Unsupported credential type returned")
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }.onFailure { err ->
        Log.w(TAG, "Failed clearing credential state", err)
      }
      runCatching {
        Firebase.auth.signOut()
      }.onFailure { err ->
        Log.w(TAG, "Failed signing out Firebase Auth", err)
      }
    }
  }
}
