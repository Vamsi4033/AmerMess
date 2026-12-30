package com.example.features.notices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.LiveProfileHelper
import com.example.model.NoticeItem
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliDateTime
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun NoticesScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onOpenCreateNotice: () -> Unit = {},
  onDeleteNotice: (noticeId: String, onSuccess: () -> Unit) -> Unit,
  onTogglePin: (NoticeItem) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn

  var noticeToDelete by remember { mutableStateOf<NoticeItem?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("notices_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.noticesScreenTitle,
      subtitle = messName,
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (isManager) {
        item {
          MessPrimaryButton(
            text = strings.newNoticeBtn,
            onClick = onOpenCreateNotice,
            testTag = "notices_add_button",
          )
        }
      }

      if (uiState.notices.isEmpty()) {
        item {
          MessCard(contentPadding = PaddingValues(24.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(messColors.advanceGreenSoft),
              ) {
                Icon(
                  imageVector = Icons.Outlined.NotificationsActive,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(24.dp),
                )
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = strings.noNoticesMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
              )
            }
          }
        }
      } else {
        items(uiState.notices, key = { it.id }) { notice ->
          val titleText = if (isBn) notice.titleBn else notice.titleEn
          val bodyText = if (isBn) notice.bodyBn else notice.bodyEn
          val timeText = if (notice.createdAtMillis > 0L) {
            formatBengaliDateTime(notice.createdAtMillis)
          } else {
            if (isBn) notice.dateBn else notice.dateEn
          }
          val authorName = LiveProfileHelper.resolveNoticeAuthorName(
            createdBy = notice.createdBy,
            fallbackSnapshotName = notice.createdByName,
            members = uiState.members,
            currentUserId = uiState.currentMemberId,
            currentUserDisplayName = uiState.realUserDisplayName(),
            isBn = isBn,
            defaultLabel = strings.managerBadge,
          )
          val isDeleting = uiState.deletingNoticeId == notice.id

          MessCard(
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("notice_card_${notice.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(messColors.advanceGreenSoft),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  if (notice.isPinned) {
                    Text(
                      text = if (isBn) "পিন করা" else "Pinned",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = messColors.warningAmber,
                    )
                  }
                  Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
              if (isManager) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  val isTogglingPin = uiState.togglingNoticePinId == notice.id
                  IconButton(
                    enabled = !isTogglingPin && uiState.togglingNoticePinId == null,
                    onClick = { onTogglePin(notice) },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("pin_notice_button_${notice.id}"),
                  ) {
                    if (isTogglingPin) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    } else {
                      Icon(
                        imageVector = if (notice.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isBn) "পিন করুন" else "Pin notice",
                        tint = if (notice.isPinned) messColors.warningAmber else messColors.secondaryText,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  IconButton(
                    enabled = !isDeleting && uiState.deletingNoticeId == null,
                    onClick = { noticeToDelete = notice },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("delete_notice_button_${notice.id}"),
                  ) {
                    if (isDeleting) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = messColors.dueRed,
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = strings.deleteBtn,
                        tint = messColors.dueRed,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = bodyText,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = messColors.border, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.Person,
                  contentDescription = null,
                  tint = messColors.secondaryText,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = authorName,
                  style = MaterialTheme.typography.labelMedium,
                  color = messColors.secondaryText,
                )
              }
              Text(
                text = timeText,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
            }
          }
        }
      }
    }
  }

  val pendingDelete = noticeToDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { if (uiState.deletingNoticeId == null) noticeToDelete = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.deleteNoticeConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.deleteNoticeConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      confirmButton = {
        TextButton(
          enabled = uiState.deletingNoticeId == null,
          onClick = {
            onDeleteNotice(pendingDelete.id) {
              noticeToDelete = null
            }
          },
          modifier = Modifier.testTag("delete_notice_confirm_btn"),
        ) {
          Text(
            text = strings.deleteBtn,
            color = messColors.dueRed,
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(
          enabled = uiState.deletingNoticeId == null,
          onClick = { noticeToDelete = null },
        ) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }
}

@Composable
fun CreateNoticeScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onCreateNotice: (title: String, body: String, onSuccess: () -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  var titleInput by remember { mutableStateOf("") }
  var bodyInput by remember { mutableStateOf("") }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("create_notice_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.createNoticeTitle,
      subtitle = messName,
      onBackClick = onBackClick,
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
      MessCard(contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          MessTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = strings.noticeTitleLabel,
            placeholder = strings.noticeTitleLabel,
            enabled = !uiState.isSavingNotice,
            testTag = "notice_title_input",
          )
          MessTextField(
            value = bodyInput,
            onValueChange = { bodyInput = it },
            label = strings.noticeBodyLabel,
            placeholder = strings.noticeBodyLabel,
            singleLine = false,
            enabled = !uiState.isSavingNotice,
            testTag = "notice_body_input",
          )
        }
      }

      MessPrimaryButton(
        text = strings.publishNoticeBtn,
        isLoading = uiState.isSavingNotice,
        enabled = !uiState.isSavingNotice,
        onClick = { onCreateNotice(titleInput, bodyInput, onBackClick) },
        testTag = "publish_notice_confirm_btn",
      )
    }
  }
}
