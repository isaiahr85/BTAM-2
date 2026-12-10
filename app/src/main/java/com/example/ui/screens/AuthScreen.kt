package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EmblemWheelMode
import com.example.model.IslandRole
import com.example.ui.AuthHelper
import com.example.ui.AuthResultState
import com.example.ui.components.VeriScopeEmblemWheel
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
  activeRole: IslandRole = IslandRole.COMMUNITY_MEDIATOR,
  onSelectRole: (IslandRole) -> Unit = {},
  initialStatusMessage: String? = null,
  onOpenAnonymousBystanderReport: () -> Unit = {},
  onOpenDisclosures: () -> Unit = {},
  onSignedInSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isSigningIn by remember { mutableStateOf(false) }
  var statusMessage by remember(initialStatusMessage) { mutableStateOf(initialStatusMessage) }
  var localRole by remember(activeRole) { mutableStateOf(activeRole) }

  fun handleSelectRole(role: IslandRole) {
    localRole = role
    onSelectRole(role)
  }

  fun launchGoogleSignIn() {
    if (isSigningIn) return
    isSigningIn = true
    statusMessage = null
    scope.launch {
      when (val res = AuthHelper.signInWithGoogle(context)) {
        AuthResultState.SignedIn -> onSignedInSuccess()
        AuthResultState.Cancelled -> {
          statusMessage = "Sign-in cancelled. Tap below whenever ready."
        }
        AuthResultState.NoSavedCredentials -> {
          statusMessage = "No Google account found on this device. Add a Google account in device Settings to sync your workspace."
        }
        is AuthResultState.Error -> {
          statusMessage = res.message
        }
      }
      isSigningIn = false
    }
  }

  val layout = com.example.ui.theme.LocalAdaptiveLayout.current
  val isDark = com.example.ui.theme.LocalIsDarkThemePosture.current
  val bgColor = MaterialTheme.colorScheme.background
  val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.05f)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        androidx.compose.ui.graphics.Brush.radialGradient(
          colors = listOf(primaryGlow, bgColor),
        ),
      )
      .background(bgColor.copy(alpha = if (isDark) 0.72f else 0.94f))
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = if (layout.isExpanded) 1040.dp else 560.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = layout.contentHorizontalPadding, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Crisp Centered AlohaIsaiah (AI) Brand Wordmark
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        androidx.compose.foundation.layout.Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.testTag("auth_ai_short_badge"),
          ) {
            Text(
              text = stringResource(R.string.app_short_name),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 1.sp,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
        }
        Text(
          text = stringResource(R.string.app_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      com.example.ui.theme.AdaptiveTwoPaneLayout(
        leftWeight = 1.05f,
        rightWeight = 0.95f,
        spacing = 24.dp,
        modifier = if (layout.isExpanded) Modifier.testTag("auth_tablet_two_pane") else Modifier,
        left = {
          VeriScopeEmblemWheel(
            activeRole = localRole,
            wheelMode = EmblemWheelMode.ROLE_SELECTOR,
            isLoginMode = true,
            onSelectRole = { handleSelectRole(it) },
            onSelectMode = {},
            onSelectSitemapSpoke = {},
            onCenterEmblemClick = { launchGoogleSignIn() },
            modifier = Modifier.testTag("auth_emblem_wheel"),
          )
        },
        right = {
          Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
          ) {
            if (layout.isExpanded) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "MISSION ACCESS BRIEF",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                  Text(
                    text = localRole.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = localRole.heroDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            if (!statusMessage.isNullOrBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = statusMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }

            // Primary Google Sign-In CTA dynamically tailored to the selected roundtable role
            Button(
              onClick = { launchGoogleSignIn() },
              enabled = !isSigningIn,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isDark) MaterialTheme.colorScheme.primary else localRole.tone.badgeTint,
                contentColor = if (isDark) MaterialTheme.colorScheme.onPrimary else androidx.compose.ui.graphics.Color.White,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .testTag("google_sign_in_button"),
            ) {
              if (isSigningIn) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = if (isDark) MaterialTheme.colorScheme.onPrimary else androidx.compose.ui.graphics.Color.White,
                )
                Spacer(Modifier.width(10.dp))
                Text("Authenticating as ${localRole.shortLabel}...")
              } else {
                Icon(
                  imageVector = Icons.Filled.AccountCircle,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "Continue as ${localRole.shortLabel} · Google Sign-In",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            // Unauthenticated Anonymous Bystander entry — zero sign-in, zero identity collected
            OutlinedButton(
              onClick = onOpenAnonymousBystanderReport,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("open_anonymous_bystander_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Report a Concern Anonymously (Zero Data Collected)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
              )
            }

            TextButton(
              onClick = onOpenDisclosures,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("auth_open_disclosures_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Gavel,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.open_disclosures_cta),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }

            Text(
              text = "You can switch roles or open the full Sitemap Wheel anytime from the circular emblem.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        },
      )
    }
  }
}
