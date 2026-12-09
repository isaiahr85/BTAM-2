package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bystander.AnonymousBystanderProvider
import com.example.bystander.AnonymousBystanderScreen
import com.example.security.configureAppCheck
import com.example.ui.AuthHelper
import com.example.ui.AuthResultState
import com.example.ui.ForensicViewModel
import com.example.ui.ThreatDashboardViewModel
import com.example.ui.components.FirebaseConfigErrorView
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.StartupDisclosureScreen
import com.example.ui.screens.VeriScopeAppShell
import com.example.ui.theme.VeriScopeTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()

    val firebaseReadyResult = runCatching {
      FirebaseApp.getInstance()
    }

    setContent {
      if (firebaseReadyResult.isFailure) {
        VeriScopeTheme {
          FirebaseConfigErrorView(
            detail = firebaseReadyResult.exceptionOrNull()?.localizedMessage ?: "FirebaseApp not initialized.",
          )
        }
        return@setContent
      }

      val context = LocalContext.current
      val forensicViewModel: ForensicViewModel = viewModel()
      val forensicState by forensicViewModel.uiState.collectAsStateWithLifecycle()
      var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
      var authNotice by remember { mutableStateOf<String?>(null) }
      var startupDisclosureAccepted by rememberSaveable { mutableStateOf(false) }
      var showDisclosureReview by rememberSaveable { mutableStateOf(false) }
      var showAnonymousBystanderScreen by remember { mutableStateOf(false) }

      DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
          currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
      }

      LaunchedEffect(startupDisclosureAccepted) {
        if (!startupDisclosureAccepted) return@LaunchedEffect
        // Let the frame complete SurfaceSyncGroup before launching
        // any CredentialManager overlay window.
        withFrameNanos { }
        delay(450L)
        if (Firebase.auth.currentUser == null) {
          when (val silent = AuthHelper.attemptAutoSignIn(context)) {
            is AuthResultState.Error -> authNotice = silent.message
            else -> Unit
          }
        }
      }

      VeriScopeTheme(
        themePosture = forensicState.themePosture,
        textScalePreset = forensicState.textScalePreset,
      ) {
        when {
          !startupDisclosureAccepted -> {
            StartupDisclosureScreen(
              isReviewOnly = false,
              onAccept = { startupDisclosureAccepted = true },
            )
          }
          showDisclosureReview -> {
            StartupDisclosureScreen(
              isReviewOnly = true,
              onDismissReview = { showDisclosureReview = false },
            )
          }
          showAnonymousBystanderScreen -> {
            AnonymousBystanderScreen(
              gateway = AnonymousBystanderProvider.gateway,
              onCallEmergencyServices = {
                runCatching {
                  startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")))
                }
              },
              onExitWithoutSaving = { showAnonymousBystanderScreen = false },
            )
          }
          else -> {
            val activeUser = currentUser
            if (activeUser == null) {
              AuthScreen(
                activeRole = forensicState.activeRole,
                onSelectRole = { forensicViewModel.selectActiveRole(it) },
                initialStatusMessage = authNotice,
                onOpenAnonymousBystanderReport = { showAnonymousBystanderScreen = true },
                onOpenDisclosures = { showDisclosureReview = true },
                onSignedInSuccess = {
                  currentUser = Firebase.auth.currentUser
                },
              )
            } else {
              val threatViewModel: ThreatDashboardViewModel = viewModel(
                factory = ThreatDashboardViewModel.factory(application),
              )
              key(activeUser.uid) {
                VeriScopeAppShell(
                  currentUserId = activeUser.uid,
                  userDisplayName = activeUser.displayName ?: activeUser.email,
                  threatViewModel = threatViewModel,
                  forensicViewModel = forensicViewModel,
                  onOpenAnonymousBystanderReport = { showAnonymousBystanderScreen = true },
                  onOpenDisclosures = { showDisclosureReview = true },
                )
              }
            }
          }
        }
      }
    }
  }
}
