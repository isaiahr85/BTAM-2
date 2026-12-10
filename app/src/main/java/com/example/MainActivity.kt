package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.MalamaEmblemBadge
import com.example.ui.components.VeriScopeImageLoader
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

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    VeriScopeImageLoader.install(applicationContext)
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

      LaunchedEffect(forensicState.preferencesLoaded, forensicState.startupDisclosureAccepted) {
        if (!forensicState.preferencesLoaded || !forensicState.startupDisclosureAccepted) return@LaunchedEffect
        // Let the frame complete SurfaceSyncGroup before launching
        // any CredentialManager overlay window.
        withFrameNanos { }
        delay(350L)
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
        forceOledTactical = forensicState.coopState.posture.autoEngagesOledTactical,
      ) {
        com.example.ui.theme.AdaptiveLayoutProvider {
          when {
            !forensicState.preferencesLoaded -> {
              AlohaIsaiahInitializationSplash()
            }
            !forensicState.startupDisclosureAccepted -> {
              StartupDisclosureScreen(
                isReviewOnly = false,
                onAccept = { forensicViewModel.acceptStartupDisclosure() },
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
}

@Composable
private fun AlohaIsaiahInitializationSplash() {
  val bg = MaterialTheme.colorScheme.background
  val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
  val secondaryGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        androidx.compose.ui.graphics.Brush.radialGradient(
          colors = listOf(primaryGlow, secondaryGlow, bg),
        ),
      )
      .background(bg.copy(alpha = 0.65f))
      .testTag("alohaisaiah_loading_splash"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier.padding(24.dp),
    ) {
      MalamaEmblemBadge(size = 92.dp)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = stringResource(R.string.app_short_name),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      }
      Spacer(Modifier.height(4.dp))
      CircularProgressIndicator(
        modifier = Modifier.size(26.dp),
        strokeWidth = 2.5.dp,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = stringResource(R.string.ai_initializing_message),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
