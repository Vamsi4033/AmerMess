package com.example.features.bazar

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.toCoilImageModel
import com.example.model.AppLanguage
import com.example.model.BazarEntry
import com.example.model.BazarItemHelper
import com.example.model.MessMember
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.ui.theme.FLAT_2D_UI
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddBazarScreen(
  uiState: MessUiState,
  strings: AppStrings,
  entryToEdit: BazarEntry?,
  onDismiss: () -> Unit,
  onSave: (
    buyerIds: List<String>,
    dateIso: String,
    items: String,
    amountText: String,
    note: String,
    photoUri: Uri?,
    removeExistingPhoto: Boolean,
  ) -> Unit,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val membersById = remember(uiState.members) { uiState.members.associateBy { it.id } }

  val initialBuyerIds = remember(entryToEdit?.id) {
    entryToEdit?.resolvedBuyerIds().orEmpty()
  }

  var currentStep by rememberSaveable(entryToEdit?.id) { mutableIntStateOf(1) }
  var selectedBuyerIds by rememberSaveable(
    entryToEdit?.id,
    stateSaver = listSaver(
      save = { it },
      restore = { it.toList() },
    ),
  ) { mutableStateOf(initialBuyerIds) }

  var selectedDateIso by rememberSaveable(entryToEdit?.id) {
    mutableStateOf(entryToEdit?.date?.takeIf { it.isNotBlank() } ?: uiState.todayDateIso)
  }
  var itemsText by rememberSaveable(entryToEdit?.id) {
    mutableStateOf(entryToEdit?.itemsBn.orEmpty())
  }
  var amountText by rememberSaveable(entryToEdit?.id) {
    mutableStateOf(entryToEdit?.amount?.takeIf { it > 0 }?.toString().orEmpty())
  }
  var noteText by rememberSaveable(entryToEdit?.id) {
    mutableStateOf(entryToEdit?.note.orEmpty())
  }
  var pickedPhotoUri by remember(entryToEdit?.id) { mutableStateOf<Uri?>(null) }
  var removeExistingPhoto by rememberSaveable(entryToEdit?.id) { mutableStateOf(false) }
  var showDatePicker by rememberSaveable { mutableStateOf(false) }
  var formError by remember { mutableStateOf<String?>(null) }

  val handleBack: () -> Unit = {
    if (!uiState.isSavingBazar) {
      if (currentStep == 2) {
        currentStep = 1
        formError = null
      } else {
        onDismiss()
      }
    }
  }

  val toggleBuyer: (String) -> Unit = { memberId ->
    if (!uiState.isSavingBazar) {
      selectedBuyerIds = if (memberId in selectedBuyerIds) {
        selectedBuyerIds.filterNot { it == memberId }
      } else {
        selectedBuyerIds + memberId
      }
      formError = null
    }
  }

  BackHandler(enabled = !uiState.isSavingBazar, onBack = handleBack)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .navigationBarsPadding()
      .imePadding()
      .testTag("add_bazar_flow_screen"),
  ) {
      // Deep green flat header (Fresh Green Minimal — no gradients)
      Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 4.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = handleBack,
              enabled = !uiState.isSavingBazar,
              modifier = Modifier.testTag("bazar_flow_back_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = strings.backToHomeBtn,
                tint = Color.White,
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (currentStep == 1) strings.bazarStep1Title else strings.bazarStep2Title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("bazar_flow_header_title"),
              )
              Spacer(modifier = Modifier.height(2.dp))
              val modeTitle = if (entryToEdit == null) strings.addBazarTitle else strings.editBazarTitle
              val stepLabel = "${strings.bazarStepProgressLabel} ${localizedDigits(currentStep.toString())}/${localizedDigits("2")}"
              Text(
                text = "$modeTitle • $stepLabel",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White),
            )
            Box(
              modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(if (currentStep == 2) Color.White else Color.White.copy(alpha = 0.30f)),
            )
          }
        }
      }

      AnimatedContent(
        targetState = currentStep,
        transitionSpec = {
          val forward = targetState > initialState
          val enter = slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 } +
            fadeIn(tween(200))
          val exit = slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 } +
            fadeOut(tween(160))
          enter togetherWith exit
        },
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        label = "bazar_step_transition",
      ) { step ->
        if (step == 1) {
          BazarStep1SelectBuyers(
            members = uiState.members,
            memberPhotoUrls = uiState.memberPhotoUrls,
            selectedBuyerIds = selectedBuyerIds,
            isBn = isBn,
            isSaving = uiState.isSavingBazar,
            strings = strings,
            onToggleBuyer = toggleBuyer,
            onNext = {
              if (selectedBuyerIds.isNotEmpty()) {
                formError = null
                currentStep = 2
              }
            },
          )
        } else {
          BazarStep2ItemDetails(
            selectedBuyerIds = selectedBuyerIds,
            membersById = membersById,
            memberPhotoUrls = uiState.memberPhotoUrls,
            entryToEdit = entryToEdit,
            isBn = isBn,
            isSaving = uiState.isSavingBazar,
            strings = strings,
            selectedDateIso = selectedDateIso,
            itemsText = itemsText,
            amountText = amountText,
            noteText = noteText,
            pickedPhotoUri = pickedPhotoUri,
            removeExistingPhoto = removeExistingPhoto,
            formError = formError,
            onChangeBuyers = {
              if (!uiState.isSavingBazar) {
                formError = null
                currentStep = 1
              }
            },
            onOpenDatePicker = { showDatePicker = true },
            onTogglePresetItem = { preset ->
              itemsText = BazarItemHelper.togglePresetItem(itemsText, preset)
              formError = null
            },
            onItemsChange = {
              itemsText = it
              formError = null
            },
            onAmountChange = {
              amountText = it.filter { ch -> ch.isDigit() }
              formError = null
            },
            onNoteChange = { noteText = it },
            onPickPhoto = { uri ->
              pickedPhotoUri = uri
              removeExistingPhoto = false
            },
            onRemovePhoto = {
              pickedPhotoUri = null
              removeExistingPhoto = true
            },
            onSave = {
              val cleanItems = itemsText.trim()
              val amount = amountText.trim().toIntOrNull()
              when {
                selectedBuyerIds.isEmpty() -> {
                  currentStep = 1
                  formError = strings.selectMemberError
                }
                cleanItems.isEmpty() -> formError = strings.invalidBazarItemsError
                amount == null || amount <= 0 -> formError = strings.invalidAmountError
                else -> {
                  formError = null
                  onSave(
                    selectedBuyerIds,
                    selectedDateIso,
                    cleanItems,
                    amountText,
                    noteText,
                    pickedPhotoUri,
                    removeExistingPhoto,
                  )
                }
              }
            },
          )
        }
      }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val selectedMillis = datePickerState.selectedDateMillis
            if (selectedMillis != null) {
              val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
              }
              selectedDateIso = fmt.format(Date(selectedMillis))
            }
            showDatePicker = false
          },
        ) {
          Text(strings.okBtn, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

@Composable
private fun BazarStep1SelectBuyers(
  members: List<MessMember>,
  memberPhotoUrls: Map<String, String>,
  selectedBuyerIds: List<String>,
  isBn: Boolean,
  isSaving: Boolean,
  strings: AppStrings,
  onToggleBuyer: (String) -> Unit,
  onNext: () -> Unit,
) {
  val messColors = LocalMessColors.current
  val selectedCountText = localizedDigits(selectedBuyerIds.size.toString())
  val counterText = if (selectedBuyerIds.isEmpty()) {
    strings.selectMemberLabel
  } else if (isBn) {
    "${strings.bazarSelectedBuyersCounter} $selectedCountText জন"
  } else {
    val unit = if (selectedBuyerIds.size == 1) "buyer" else "buyers"
    "${strings.bazarSelectedBuyersCounter} $selectedCountText $unit"
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Counter badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = if (selectedBuyerIds.isNotEmpty()) messColors.advanceGreenSoft else MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            width = 1.dp,
            color = if (selectedBuyerIds.isNotEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else messColors.border,
          ),
          modifier = Modifier.testTag("bazar_buyer_counter"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Group,
              contentDescription = null,
              tint = if (selectedBuyerIds.isNotEmpty()) messColors.textAccentGreen else messColors.secondaryText,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = counterText,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = if (selectedBuyerIds.isNotEmpty()) messColors.textAccentGreen else MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      // 2-column grid of member cards
      if (members.isEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = flatCornerShape(10, 16),
          border = BorderStroke(1.dp, messColors.border),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.selectMemberError,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp),
          )
        }
      } else {
        Column(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("bazar_buyer_grid"),
        ) {
          members.chunked(2).forEach { rowMembers ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowMembers.forEach { member ->
                val isSelected = member.id in selectedBuyerIds
                val memberName = (if (isBn) member.nameBn else member.nameEn).ifBlank {
                  member.nameBn.ifBlank { member.nameEn }
                }.ifBlank { strings.memberBadge }
                val memberPhoto = memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
                  ?: member.resolvedPhoto()
                BuyerSelectionCard(
                  member = member,
                  memberName = memberName,
                  memberPhotoUrl = memberPhoto,
                  roleLabel = if (member.isManager) strings.managerBadge else strings.memberBadge,
                  isSelected = isSelected,
                  enabled = !isSaving,
                  onClick = { onToggleBuyer(member.id) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (rowMembers.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }

    // Sticky bottom Next bar
    Surface(
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.navigationBarsPadding()) {
        HorizontalDivider(color = messColors.border, thickness = 1.dp)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
          Button(
            onClick = onNext,
            enabled = selectedBuyerIds.isNotEmpty() && !isSaving,
            shape = flatCornerShape(8, 14),
            elevation = flatButtonElevation(),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              disabledContainerColor = messColors.border,
              disabledContentColor = messColors.secondaryText,
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("bazar_next_btn"),
          ) {
            Text(
              text = strings.nextBtn,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BuyerSelectionCard(
  member: MessMember,
  memberName: String,
  memberPhotoUrl: String,
  roleLabel: String,
  isSelected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val borderColor = if (isSelected) primaryColor else messColors.border
  val borderWidth = if (isSelected) 2.dp else 1.dp
  val containerColor = if (isSelected) {
    messColors.advanceGreenSoft.copy(alpha = 0.55f)
  } else {
    MaterialTheme.colorScheme.surface
  }

  val chipShape = RoundedCornerShape(if (FLAT_2D_UI) 10.dp else 16.dp)
  Surface(
    shape = chipShape,
    color = containerColor,
    border = BorderStroke(borderWidth, borderColor),
    shadowElevation = if (FLAT_2D_UI || isSelected) 0.dp else 1.dp,
    modifier = modifier
      .heightIn(min = 136.dp)
      .clip(chipShape)
      .clickable(enabled = enabled, onClick = onClick)
      .semantics { selected = isSelected }
      .testTag("bazar_buyer_chip_${member.id}"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
    ) {
      // Top-right selection indicator (green check circle when selected)
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .size(24.dp)
          .clip(CircleShape)
          .then(
            if (isSelected) {
              Modifier.background(primaryColor)
            } else {
              Modifier
                .background(Color.Transparent)
                .border(1.5.dp, messColors.border, CircleShape)
            }
          ),
      ) {
        if (isSelected) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp, bottom = 4.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(62.dp)
            .clip(CircleShape)
            .border(
              width = if (isSelected) 2.dp else 0.dp,
              color = if (isSelected) primaryColor else Color.Transparent,
              shape = CircleShape,
            )
            .padding(if (isSelected) 2.dp else 0.dp),
        ) {
          MemberAvatar(
            initials = member.initials.ifBlank { memberName.take(1) },
            photoUrl = memberPhotoUrl,
            photoData = member.photoData,
            size = 56.dp,
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = memberName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
          color = if (isSelected) messColors.textAccentGreen else MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = roleLabel,
          style = MaterialTheme.typography.labelSmall,
          color = messColors.secondaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BazarStep2ItemDetails(
  selectedBuyerIds: List<String>,
  membersById: Map<String, MessMember>,
  memberPhotoUrls: Map<String, String>,
  entryToEdit: BazarEntry?,
  isBn: Boolean,
  isSaving: Boolean,
  strings: AppStrings,
  selectedDateIso: String,
  itemsText: String,
  amountText: String,
  noteText: String,
  pickedPhotoUri: Uri?,
  removeExistingPhoto: Boolean,
  formError: String?,
  onChangeBuyers: () -> Unit,
  onOpenDatePicker: () -> Unit,
  onTogglePresetItem: (String) -> Unit,
  onItemsChange: (String) -> Unit,
  onAmountChange: (String) -> Unit,
  onNoteChange: (String) -> Unit,
  onPickPhoto: (Uri) -> Unit,
  onRemovePhoto: () -> Unit,
  onSave: () -> Unit,
) {
  val messColors = LocalMessColors.current
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onPickPhoto(uri)
    }
  }

  val existingPhotoSource = if (!removeExistingPhoto) entryToEdit?.resolvedReceiptPhoto().orEmpty() else ""
  val previewPhotoModel = remember(pickedPhotoUri, existingPhotoSource) {
    pickedPhotoUri ?: toCoilImageModel(existingPhotoSource)
  }
  val hasAnyPhoto = previewPhotoModel != null

  val selectedPresetCount = remember(itemsText) {
    BazarItemHelper.PRESET_ITEMS.count { BazarItemHelper.isPresetSelected(itemsText, it) }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Selected buyers summary card with Change button
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, messColors.border),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("bazar_selected_buyers_bar"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = strings.selectBuyerLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = messColors.secondaryText,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              selectedBuyerIds.forEachIndexed { idx, buyerId ->
                val member = membersById[buyerId]
                val name = member?.let { if (isBn) it.nameBn else it.nameEn }?.trim()
                  ?.ifEmpty { member.nameBn.ifBlank { member.nameEn } }
                  ?: entryToEdit?.buyerNames?.getOrNull(idx)?.trim()
                  ?: strings.memberBadge
                val photoUrl = memberPhotoUrls[buyerId]?.takeIf { it.isNotBlank() }
                  ?: member?.resolvedPhoto().orEmpty()
                Surface(
                  shape = RoundedCornerShape(50),
                  color = messColors.advanceGreenSoft,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                ) {
                  Row(
                    modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    MemberAvatar(
                      initials = member?.initials?.ifBlank { name.take(1) } ?: name.take(1),
                      photoUrl = photoUrl,
                      photoData = member?.photoData.orEmpty(),
                      size = 22.dp,
                    )
                    Text(
                      text = name,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = messColors.textAccentGreen,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
          TextButton(
            onClick = onChangeBuyers,
            enabled = !isSaving,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("bazar_change_buyers_btn"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Edit,
              contentDescription = strings.changeBtn,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = strings.changeBtn,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // Quick-pick preset items card
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, messColors.border),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.quickPickBazarItemsLabel,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (selectedPresetCount > 0) {
              Surface(
                shape = RoundedCornerShape(50),
                color = messColors.advanceGreenSoft,
              ) {
                Text(
                  text = if (isBn) "${localizedDigits(selectedPresetCount.toString())} টি" else "${localizedDigits(selectedPresetCount.toString())} selected",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = messColors.textAccentGreen,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
          FlowRow(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("bazar_quick_pick_chips"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            BazarItemHelper.presetItems(isBn).forEach { presetItem ->
              val isSelected = BazarItemHelper.isPresetSelected(itemsText, presetItem)
              FilterChip(
                selected = isSelected,
                onClick = {
                  if (!isSaving) {
                    onTogglePresetItem(presetItem)
                  }
                },
                leadingIcon = if (isSelected) {
                  {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                } else {
                  null
                },
                label = {
                  Text(
                    text = presetItem,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                  )
                },
                shape = RoundedCornerShape(10.dp),
                colors = FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.background,
                  labelColor = MaterialTheme.colorScheme.onSurface,
                  selectedContainerColor = messColors.advanceGreenSoft,
                  selectedLabelColor = messColors.textAccentGreen,
                  selectedLeadingIconColor = messColors.textAccentGreen,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = !isSaving,
                  selected = isSelected,
                  borderColor = messColors.border,
                  selectedBorderColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("bazar_preset_chip_$presetItem"),
              )
            }
          }
        }
      }

      // Description, Amount, Date, Note, Receipt Photo card
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, messColors.border),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          MessTextField(
            value = itemsText,
            onValueChange = onItemsChange,
            label = strings.bazarItemsLabel,
            singleLine = false,
            enabled = !isSaving,
            testTag = "bazar_items_input",
          )

          MessTextField(
            value = amountText,
            onValueChange = onAmountChange,
            label = strings.amountTakaLabel,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = !isSaving,
            testTag = "bazar_amount_input",
          )

          // Date selector
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = strings.bazarDateLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = messColors.secondaryText,
            )
            OutlinedButton(
              onClick = onOpenDatePicker,
              enabled = !isSaving,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, messColors.border),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("bazar_date_picker_btn"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = strings.bazarDateLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = formatBengaliHandoverDate(selectedDateIso),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Text(
                  text = strings.changeBtn,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          MessTextField(
            value = noteText,
            onValueChange = onNoteChange,
            label = strings.bazarNoteLabel,
            singleLine = false,
            enabled = !isSaving,
            testTag = "bazar_note_input",
          )

          // Optional receipt photo picker
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = strings.bazarReceiptPhotoLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = messColors.secondaryText,
            )
            if (hasAnyPhoto) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                AsyncImage(
                  model = ImageRequest.Builder(LocalContext.current)
                    .data(previewPhotoModel)
                    .crossfade(true)
                    .build(),
                  contentDescription = strings.bazarReceiptTitle,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(10.dp)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  OutlinedButton(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                      )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                  ) {
                    Text(strings.changeReceiptPhotoBtn, style = MaterialTheme.typography.labelMedium)
                  }
                  TextButton(
                    onClick = onRemovePhoto,
                    enabled = !isSaving,
                    modifier = Modifier.heightIn(min = 48.dp),
                  ) {
                    Text(
                      text = strings.removePhotoBtn,
                      style = MaterialTheme.typography.labelMedium,
                      color = messColors.dueRed,
                    )
                  }
                }
              }
            } else {
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("bazar_pick_photo_btn"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.AddAPhoto,
                  contentDescription = strings.attachReceiptPhotoBtn,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.attachReceiptPhotoBtn,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }

    // Sticky bottom Save bar with inline error always visible
    Surface(
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.navigationBarsPadding()) {
        HorizontalDivider(color = messColors.border, thickness = 1.dp)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AnimatedVisibility(
            visible = !formError.isNullOrBlank(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(messColors.dueRedSoft)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("bazar_form_error"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = formError,
                tint = messColors.dueRed,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = formError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = messColors.dueRed,
                fontWeight = FontWeight.Medium,
              )
            }
          }
          Button(
            onClick = onSave,
            enabled = !isSaving,
            shape = flatCornerShape(8, 14),
            elevation = flatButtonElevation(),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("bazar_save_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Text(
                text = strings.saveBtn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}
