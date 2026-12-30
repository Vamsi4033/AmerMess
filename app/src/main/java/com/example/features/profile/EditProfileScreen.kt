package com.example.features.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Badge
import com.example.data.MessRepository
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun EditProfileScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onClearError: () -> Unit,
  onSaveProfile: (name: String, phone: String, selectedPhotoUri: Uri?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val profile = uiState.userProfile
  val initialName = uiState.realUserDisplayName()
  val initialPhone = profile?.phone?.trim().orEmpty()
  val email = profile?.email?.trim().orEmpty()
  val currentPhotoData = profile?.photoData?.trim()?.takeIf { it.isNotEmpty() }
    ?: uiState.currentMember?.photoData?.trim().orEmpty()
  val currentPhotoUrl = profile?.resolvedPhoto()?.takeIf { it.isNotEmpty() }
    ?: uiState.currentMember?.resolvedPhoto().orEmpty()
  val messName = if (uiState.hasMess) {
    if (isBn) uiState.messNameBn else uiState.messNameEn
  } else {
    strings.appName
  }

  val stateKey = profile?.uid?.takeIf { it.isNotBlank() } ?: uiState.currentMemberId
  var nameInput by rememberSaveable(stateKey) { mutableStateOf(initialName) }
  var phoneInput by rememberSaveable(stateKey) { mutableStateOf(initialPhone) }
  var selectedPhotoUri by rememberSaveable(stateKey) { mutableStateOf<Uri?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) {
        selectedPhotoUri = uri
        if (uiState.profileSaveError != null) {
          onClearError()
        }
      }
    },
  )

  DisposableEffect(Unit) {
    onDispose {
      onClearError()
    }
  }

  val avatarInitials = MessRepository.computeInitials(nameInput.ifBlank { initialName })

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("edit_profile_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.editProfileTitle,
      subtitle = messName,
      onBackClick = {
        if (!uiState.isSavingProfile) {
          onBackClick()
        }
      },
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .imePadding()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Photo Picker Card
      MessCard(contentPadding = PaddingValues(18.dp)) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .clip(flatCornerShape(10, 16))
              .clickable(enabled = !uiState.isSavingProfile) {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .padding(horizontal = 16.dp, vertical = 8.dp)
              .testTag("edit_profile_photo_picker"),
          ) {
            Box(contentAlignment = Alignment.BottomEnd) {
              if (selectedPhotoUri != null) {
                Surface(
                  shape = CircleShape,
                  color = messColors.advanceGreenSoft,
                  border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                  modifier = Modifier.size(92.dp),
                ) {
                  AsyncImage(
                    model = selectedPhotoUri,
                    contentDescription = strings.tapToChangePhotoHint,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .fillMaxSize()
                      .clip(CircleShape),
                  )
                }
              } else {
                MemberAvatar(
                  initials = avatarInitials,
                  photoUrl = currentPhotoUrl,
                  photoData = currentPhotoData,
                  size = 92.dp,
                  modifier = Modifier.border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    shape = CircleShape,
                  ),
                )
              }
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                  .offset(x = 2.dp, y = 2.dp)
                  .size(32.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = strings.tapToChangePhotoHint,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = strings.tapToChangePhotoHint,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = messColors.textAccentGreen,
            )
          }
        }
      }

      // Editable Fields + Read-Only Email Card
      MessCard(contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          MessTextField(
            value = nameInput,
            onValueChange = {
              nameInput = it
              if (uiState.profileSaveError != null) onClearError()
            },
            label = strings.fullNameLabel,
            leadingIcon = Icons.Outlined.Person,
            enabled = !uiState.isSavingProfile,
            testTag = "edit_profile_name_input",
          )

          MessTextField(
            value = phoneInput,
            onValueChange = {
              phoneInput = it
              if (uiState.profileSaveError != null) onClearError()
            },
            label = strings.phoneLabel,
            placeholder = strings.phoneHint,
            leadingIcon = Icons.Outlined.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            enabled = !uiState.isSavingProfile,
            testTag = "edit_profile_phone_input",
          )

          // Read-only Email Display
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = strings.emailLabel,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = messColors.secondaryText,
            )
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, messColors.border),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("edit_profile_email_readonly"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 14.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Email,
                  contentDescription = strings.emailLabel,
                  tint = messColors.secondaryText,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = email.ifBlank { strings.notProvidedLabel },
                  style = MaterialTheme.typography.bodyMedium,
                  color = messColors.secondaryText,
                  modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                  imageVector = Icons.Outlined.Lock,
                  contentDescription = strings.emailCannotChangeNote,
                  tint = messColors.secondaryText,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            Text(
              text = strings.emailCannotChangeNote,
              style = MaterialTheme.typography.labelSmall,
              color = messColors.secondaryText,
              modifier = Modifier.testTag("edit_profile_email_note"),
            )
          }

          if (uiState.hasMess) {
            val isManager = uiState.currentUserRole == UserRole.MANAGER
            val roleText = if (isManager) strings.managerBadge else strings.memberBadge
            val messDetail = if (uiState.messAddress.isNotBlank()) {
              "$messName (${uiState.messAddress})"
            } else {
              messName
            }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, messColors.border),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_mess_info_box"),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = roleText,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Text(
                    text = if (isBn) "পদবি: $roleText" else "Role: $roleText",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                if (messDetail.isNotBlank()) {
                  Row(verticalAlignment = Alignment.Top) {
                    Icon(
                      imageVector = Icons.Outlined.Home,
                      contentDescription = strings.messInfoLabel,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                      text = "${strings.messInfoLabel}: $messDetail",
                      style = MaterialTheme.typography.bodyMedium,
                      color = messColors.secondaryText,
                    )
                  }
                }
              }
            }
          }
        }
      }

      val errorMsg = uiState.profileSaveError
      if (!errorMsg.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = messColors.dueRedSoft,
          border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_profile_error_banner"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.ErrorOutline,
              contentDescription = errorMsg,
              tint = messColors.dueRed,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = errorMsg,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              color = messColors.dueRed,
            )
          }
        }
      }

      MessPrimaryButton(
        text = strings.saveBtn,
        onClick = { onSaveProfile(nameInput, phoneInput, selectedPhotoUri) },
        isLoading = uiState.isSavingProfile,
        enabled = !uiState.isSavingProfile,
        modifier = Modifier.testTag("edit_profile_save_button"),
      )
    }
  }
}
