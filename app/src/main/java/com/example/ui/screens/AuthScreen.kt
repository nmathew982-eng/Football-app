package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.UserRole
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.FolderActionCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
  onContinueDemo: (name: String, phone: String, city: String, role: UserRole) -> Unit,
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var visible by remember { mutableStateOf(false) }

  var demoName by remember { mutableStateOf("Aarav Nair") }
  var demoPhone by remember { mutableStateOf("+91 98201 12233") }
  var selectedRole by remember { mutableStateOf(UserRole.ORGANISER) }

  LaunchedEffect(Unit) {
    delay(40)
    visible = true
  }

  Surface(modifier = Modifier.fillMaxSize(), color = PureWhite) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Brand row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Image(
            painter = painterResource(id = R.drawable.matchroom_icon_fg_1798000881080),
            contentDescription = "Matchroom emblem",
            modifier = Modifier
              .size(38.dp)
              .clip(RoundedCornerShape(11.dp)),
            contentScale = ContentScale.Crop,
          )
          Text("Matchroom", style = MaterialTheme.typography.titleLarge, color = PitchBlack)
        }
        Surface(shape = RoundedCornerShape(20.dp), color = EmeraldSoft) {
          Text(
            text = "Preview Ready",
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldDeep,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      // Animated 2x2 preview cards
      AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 5 },
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FolderActionCard(
              title = "Screenings",
              value = "60 Seats",
              subtitle = "Live fill meter",
              icon = Icons.Outlined.ConfirmationNumber,
              primaryColor = VioletPrimary,
              deepColor = VioletDeep,
              onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
              modifier = Modifier.weight(1f).height(118.dp),
            )
            FolderActionCard(
              title = "Door Scans",
              value = "QR Pass",
              subtitle = "Offline ready",
              icon = Icons.Outlined.QrCodeScanner,
              primaryColor = AzurePrimary,
              deepColor = AzureDeep,
              onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
              modifier = Modifier.weight(1f).height(118.dp),
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FolderActionCard(
              title = "Collections",
              value = "UPI & Pay",
              subtitle = "Zero screenshots",
              icon = Icons.Outlined.Payments,
              primaryColor = EmeraldPrimary,
              deepColor = EmeraldDeep,
              onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
              modifier = Modifier.weight(1f).height(118.dp),
            )
            FolderActionCard(
              title = "Matchday",
              value = "POTM",
              subtitle = "Votes & ratings",
              icon = Icons.Outlined.SportsSoccer,
              primaryColor = TangerinePrimary,
              deepColor = TangerineDeep,
              onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
              modifier = Modifier.weight(1f).height(118.dp),
            )
          }
        }
      }

      // Dummy Onboarding Card (no real login required)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, CardBorder),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Jump right in",
            style = MaterialTheme.typography.headlineMedium,
            color = PitchBlack,
          )
          Text(
            text = "Pick a role and name to explore screening nights, RSVPs, QR check-ins, and matchday engagement.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UserRole.entries.forEach { role ->
              val active = selectedRole == role
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedRole = role
                  },
                shape = RoundedCornerShape(14.dp),
                color = if (active) PitchBlack else PureWhite,
                border = BorderStroke(1.dp, if (active) PitchBlack else CardBorder),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                  Text(
                    text = role.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) PureWhite else PitchBlack,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          OutlinedTextField(
            value = demoName,
            onValueChange = { demoName = it },
            label = { Text("Display name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              unfocusedContainerColor = PureWhite,
              focusedContainerColor = PureWhite,
            ),
            modifier = Modifier.fillMaxWidth().testTag("demo_name_input"),
          )

          OutlinedTextField(
            value = demoPhone,
            onValueChange = { demoPhone = it },
            label = { Text("Phone (dummy onboarding)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              unfocusedContainerColor = PureWhite,
              focusedContainerColor = PureWhite,
            ),
            modifier = Modifier.fillMaxWidth(),
          )

          Button(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onContinueDemo(demoName.ifBlank { "Aarav Nair" }, demoPhone, "Mumbai", selectedRole)
            },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("continue_demo_button"),
          ) {
            Text(
              text = "Continue to Matchroom",
              style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            )
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
          }
        }
      }

      if (errorText != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = DangerSoft,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = errorText!!,
            color = DangerRed,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
            textAlign = TextAlign.Center,
          )
        }
      }

      // Optional real Google Sign-In button
      OutlinedButton(
        onClick = {
          errorText = null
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
              errorText = msg
            },
            scope = scope,
            onAuthCancelled = { isLoading = false },
          )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PitchBlack, strokeWidth = 2.dp)
        } else {
          Box(
            modifier = Modifier
              .size(22.dp)
              .background(SurfacePill, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Text("G", color = PitchBlack, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
          }
          Spacer(Modifier.width(10.dp))
          Text("Or sync with Google account", color = PitchBlack, style = MaterialTheme.typography.labelLarge)
        }
      }
      Spacer(Modifier.height(4.dp))
    }
  }
}
