package com.example.features.notifications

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.NotificationTypes
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliDateTime
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun NotificationsScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onMarkAllRead: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn

  val visibleNotifications = uiState.visibleNotifications

  LaunchedEffect(uiState.activeMessId, visibleNotifications.size) {
    onMarkAllRead()
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("notifications_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.notificationsScreenTitle,
      subtitle = messName,
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (visibleNotifications.isEmpty()) {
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
                  imageVector = Icons.Outlined.NotificationsNone,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(24.dp),
                )
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = strings.noNotificationsMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
              )
            }
          }
        }
      } else {
        items(visibleNotifications, key = { it.id }) { item ->
          val icon = notificationIconForType(item.type)
          MessCard(
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.testTag("notification_card_${item.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(messColors.advanceGreenSoft),
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (item.body.isNotBlank()) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = messColors.secondaryText,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = formatBengaliDateTime(item.createdAtMillis),
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun notificationIconForType(type: String): ImageVector =
  when (type.trim()) {
    NotificationTypes.BAZAR -> Icons.Outlined.ShoppingBag
    NotificationTypes.MEAL -> Icons.Outlined.Restaurant
    NotificationTypes.MEAL_OFF -> Icons.Outlined.EventBusy
    NotificationTypes.DEPOSIT, NotificationTypes.DEDUCTION -> Icons.Outlined.AccountBalanceWallet
    NotificationTypes.SETTLEMENT, NotificationTypes.MONTH_CLOSED -> Icons.Outlined.Receipt
    NotificationTypes.NOTICE -> Icons.Outlined.NotificationsActive
    NotificationTypes.MEMBER -> Icons.Outlined.Group
    NotificationTypes.EXPENSE -> Icons.Outlined.Payments
    else -> Icons.Outlined.Settings
  }
