package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.resolvePhotoSource
import com.example.data.toCoilImageModel
import com.example.ui.strings.AppStrings
import com.example.ui.theme.FLAT_2D_UI
import com.example.ui.theme.LocalMessColors

@Composable
fun HouseBowlLogo(
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.primary,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val strokeWidth = w * 0.075f

    // Minimalist house outline
    val housePath = Path().apply {
      moveTo(w * 0.14f, h * 0.44f)
      lineTo(w * 0.50f, h * 0.14f)
      lineTo(w * 0.86f, h * 0.44f)
      moveTo(w * 0.24f, h * 0.37f)
      lineTo(w * 0.24f, h * 0.84f)
      lineTo(w * 0.76f, h * 0.84f)
      lineTo(w * 0.76f, h * 0.37f)
    }
    drawPath(
      path = housePath,
      color = color,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Minimalist bowl inside house
    val bowlLeft = w * 0.34f
    val bowlRight = w * 0.66f
    val bowlTop = h * 0.55f
    val bowlBottom = h * 0.75f
    drawLine(
      color = color,
      start = Offset(bowlLeft, bowlTop),
      end = Offset(bowlRight, bowlTop),
      strokeWidth = strokeWidth * 0.85f,
      cap = StrokeCap.Round,
    )
    drawArc(
      color = color,
      startAngle = 0f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(bowlLeft, bowlTop - (bowlBottom - bowlTop) * 0.35f),
      size = Size(bowlRight - bowlLeft, (bowlBottom - bowlTop) * 1.45f),
      style = Stroke(width = strokeWidth * 0.85f, cap = StrokeCap.Round),
    )
  }
}

@Composable
fun DeepGreenHeaderBand(
  title: String,
  subtitle: String? = null,
  badgeText: String? = null,
  onBackClick: (() -> Unit)? = null,
  leadingAvatar: (@Composable () -> Unit)? = null,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val messColors = LocalMessColors.current
  Surface(
    color = messColors.headerGreen,
    shape = if (FLAT_2D_UI) {
      RoundedCornerShape(0.dp)
    } else {
      RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            if (onBackClick != null) {
              IconButton(
                onClick = onBackClick,
                modifier = Modifier
                  .size(48.dp)
                  .padding(end = 4.dp)
                  .testTag("header_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = if (com.example.ui.strings.ActiveAppLanguage.current == com.example.model.AppLanguage.BN) "ফিরে যান" else "Back",
                  tint = MaterialTheme.colorScheme.onPrimary,
                )
              }
            }
            if (leadingAvatar != null) {
              leadingAvatar()
              Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.95f),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          if (trailingContent != null || badgeText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (trailingContent != null) {
                trailingContent()
              }
              if (badgeText != null) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(messColors.headerChipBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = badgeText,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
            }
          }
        }
      }
      if (FLAT_2D_UI) {
        HorizontalDivider(
          color = messColors.textAccentGreen.copy(alpha = 0.25f),
          thickness = 1.dp,
        )
      }
    }
  }
}

@Composable
fun NotificationBellButton(
  unreadCount: Int,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  IconButton(
    onClick = onClick,
    modifier = modifier
      .size(48.dp)
      .testTag("dashboard_notifications_bell"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = Icons.Outlined.Notifications,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.size(24.dp),
      )
      if (unreadCount > 0) {
        val badgeLabel = if (unreadCount > 99) "99+" else unreadCount.toString()
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .clip(CircleShape)
            .background(messColors.dueRed)
            .padding(horizontal = 5.dp, vertical = 1.dp)
            .testTag("dashboard_notifications_badge"),
        ) {
          Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onError,
          )
        }
      }
    }
  }
}

@Composable
fun MessCard(
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val messColors = LocalMessColors.current
  val cardShape = RoundedCornerShape(if (FLAT_2D_UI) 10.dp else 16.dp)
  val cardElevation = if (FLAT_2D_UI) 0.dp else 1.dp
  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier.fillMaxWidth(),
      shape = cardShape,
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = cardElevation,
      border = BorderStroke(1.dp, messColors.border),
    ) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  } else {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = cardShape,
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = cardElevation,
      border = BorderStroke(1.dp, messColors.border),
    ) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  }
}

@Composable
fun MessStatCard(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val messColors = LocalMessColors.current
  MessCard(modifier = modifier, contentPadding = PaddingValues(16.dp), onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = messColors.secondaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      color = MaterialTheme.colorScheme.primary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun MemberAvatar(
  initials: String,
  photoUrl: String = "",
  photoData: String = "",
  size: Dp = 42.dp,
  modifier: Modifier = Modifier,
) {
  val resolvedSource = resolvePhotoSource(photoData = photoData, photoUrl = photoUrl)
  val imageModel = remember(resolvedSource) { toCoilImageModel(resolvedSource) }
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(MaterialTheme.colorScheme.primary),
  ) {
    Text(
      text = initials.ifBlank { "?" },
      style = when {
        size >= 84.dp -> MaterialTheme.typography.headlineMedium
        size >= 48.dp -> MaterialTheme.typography.titleMedium
        else -> MaterialTheme.typography.titleSmall
      },
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onPrimary,
    )
    if (imageModel != null) {
      AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
          .data(imageModel)
          .crossfade(true)
          .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun StatusPillChip(
  text: String,
  isDue: Boolean,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val bg = if (isDue) messColors.dueRedSoft else messColors.advanceGreenSoft
  val fg = if (isDue) messColors.dueRed else MaterialTheme.colorScheme.primary
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(bg)
      .padding(horizontal = 10.dp, vertical = 5.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = fg,
    )
  }
}

@Composable
fun RolePillChip(
  text: String,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(messColors.advanceGreenSoft)
      .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(50))
      .padding(horizontal = 8.dp, vertical = 3.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = messColors.textAccentGreen,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun MessPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  isLoading: Boolean = false,
  testTag: String = "",
) {
  Button(
    onClick = onClick,
    enabled = enabled && !isLoading,
    shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
    elevation = if (FLAT_2D_UI) {
      ButtonDefaults.buttonElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        disabledElevation = 0.dp,
      )
    } else {
      ButtonDefaults.buttonElevation()
    },
    colors = ButtonDefaults.buttonColors(
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    ),
    modifier = modifier
      .fillMaxWidth()
      .height(50.dp)
      .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(20.dp),
        strokeWidth = 2.dp,
        color = MaterialTheme.colorScheme.onPrimary,
      )
    } else {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun MessOutlinedButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "",
) {
  val messColors = LocalMessColors.current
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    colors = ButtonDefaults.outlinedButtonColors(
      contentColor = messColors.textAccentGreen,
    ),
    modifier = modifier
      .fillMaxWidth()
      .height(50.dp)
      .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun MessTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  leadingIcon: ImageVector? = null,
  trailingIcon: @Composable (() -> Unit)? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  singleLine: Boolean = true,
  enabled: Boolean = true,
  testTag: String = "",
) {
  val messColors = LocalMessColors.current
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    enabled = enabled,
    label = { Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium) },
    placeholder = if (placeholder.isNotEmpty()) {
      { Text(placeholder, color = messColors.secondaryText) }
    } else null,
    leadingIcon = if (leadingIcon != null) {
      {
        Icon(
          imageVector = leadingIcon,
          contentDescription = label,
          tint = messColors.secondaryText,
        )
      }
    } else null,
    trailingIcon = trailingIcon,
    visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions,
    singleLine = singleLine,
    shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = messColors.border,
      focusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedContainerColor = MaterialTheme.colorScheme.surface,
      focusedLabelColor = MaterialTheme.colorScheme.primary,
      unfocusedLabelColor = messColors.secondaryText,
    ),
    modifier = modifier
      .fillMaxWidth()
      .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
  )
}

@Composable
fun SectionTitle(
  title: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.onBackground,
    modifier = modifier,
  )
}

enum class MainNavTab(val route: String) {
  HOME("main/home"),
  MEMBERS("main/members"),
  BAZAR("main/bazar"),
  HISAB("main/hisab"),
  PROFILE("main/profile"),
}

@Composable
fun MessBottomNavBar(
  currentRoute: String?,
  strings: AppStrings,
  onNavigate: (MainNavTab) -> Unit,
) {
  val messColors = LocalMessColors.current
  val items = listOf(
    Triple(MainNavTab.HOME, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
    Triple(MainNavTab.MEMBERS, strings.navMembers, Icons.Filled.Group to Icons.Outlined.Group),
    Triple(MainNavTab.BAZAR, strings.navBazar, Icons.Filled.ShoppingBag to Icons.Outlined.ShoppingBag),
    Triple(MainNavTab.HISAB, strings.navHisab, Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet),
    Triple(MainNavTab.PROFILE, strings.navProfile, Icons.Filled.Person to Icons.Outlined.Person),
  )

  if (FLAT_2D_UI) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface),
    ) {
      HorizontalDivider(color = messColors.border, thickness = 1.dp)
      NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars,
      ) {
        items.forEach { (tab, label, icons) ->
          val selected = currentRoute == tab.route
          NavigationBarItem(
            selected = selected,
            onClick = { onNavigate(tab) },
            icon = {
              Icon(
                imageVector = if (selected) icons.first else icons.second,
                contentDescription = label,
              )
            },
            label = {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = messColors.advanceGreenSoft,
              unselectedIconColor = messColors.navInactiveGray,
              unselectedTextColor = messColors.navInactiveGray,
            ),
            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
          )
        }
      }
    }
  } else {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, messColors.border),
    ) {
      NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars,
      ) {
        items.forEach { (tab, label, icons) ->
          val selected = currentRoute == tab.route
          NavigationBarItem(
            selected = selected,
            onClick = { onNavigate(tab) },
            icon = {
              Icon(
                imageVector = if (selected) icons.first else icons.second,
                contentDescription = label,
              )
            },
            label = {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = messColors.advanceGreenSoft,
              unselectedIconColor = messColors.navInactiveGray,
              unselectedTextColor = messColors.navInactiveGray,
            ),
            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
          )
        }
      }
    }
  }
}
