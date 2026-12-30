package com.example.features.bazar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.toCoilImageModel
import com.example.model.AppLanguage
import com.example.model.BazarEntry
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatTaka
import com.example.ui.strings.localizedDigits
import com.example.ui.strings.shiftMonthId
import com.example.ui.theme.FLAT_2D_UI
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun BazarScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onOpenAddBazar: () -> Unit = {},
  onOpenEditBazar: (String) -> Unit = {},
  onDeleteBazar: (entry: BazarEntry, onSuccess: () -> Unit) -> Unit,
  onOpenBazarDuty: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val membersById = remember(uiState.members) { uiState.members.associateBy { it.id } }

  var selectedMonthId by rememberSaveable(uiState.currentMonthId) {
    mutableStateOf(uiState.currentMonthId)
  }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var entryToDelete by remember { mutableStateOf<BazarEntry?>(null) }
  var fullScreenPhotoUrl by rememberSaveable { mutableStateOf<String?>(null) }

  val monthEntries = remember(uiState.bazarEntries, selectedMonthId) {
    uiState.bazarEntries.filter { entry ->
      val dateKey = entry.date.ifBlank { entry.dateTextEn }
      dateKey.startsWith(selectedMonthId)
    }
  }
  val monthTotalAmount = remember(monthEntries) { monthEntries.sumOf { it.amount } }
  val todayDuty = remember(uiState.bazarDuties, uiState.todayDateIso) {
    uiState.bazarDuties.firstOrNull { it.date == uiState.todayDateIso }
  }
  val todayDutyNames = remember(todayDuty, membersById, isBn) {
    todayDuty?.assignedUserIds.orEmpty()
      .mapNotNull { uid -> membersById[uid]?.let { if (isBn) it.nameBn else it.nameEn } }
      .joinToString(", ")
  }

  val groupedEntries = remember(monthEntries, searchQuery, membersById, isBn) {
    val q = searchQuery.trim().lowercase()
    val filtered = if (q.isEmpty()) {
      monthEntries
    } else {
      monthEntries.filter { entry ->
        val buyers = entry.resolvedBuyerNames(membersById, isBn = isBn).joinToString(" ").lowercase()
        val itemsText = "${entry.itemsBn} ${entry.itemsEn}".lowercase()
        val noteText = entry.note.lowercase()
        buyers.contains(q) || itemsText.contains(q) || noteText.contains(q) || entry.date.contains(q)
      }
    }
    filtered
      .sortedWith(
        compareByDescending<BazarEntry> { it.date.ifBlank { it.dateTextEn } }
          .thenByDescending { it.createdAtMillis ?: 0L },
      )
      .groupBy { it.date.ifBlank { it.dateTextEn } }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (isManager) {
        FloatingActionButton(
          onClick = onOpenAddBazar,
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          shape = RoundedCornerShape(if (FLAT_2D_UI) 10.dp else 16.dp),
          elevation = if (FLAT_2D_UI) {
            FloatingActionButtonDefaults.elevation(
              defaultElevation = 0.dp,
              pressedElevation = 0.dp,
              focusedElevation = 0.dp,
              hoveredElevation = 0.dp,
            )
          } else {
            FloatingActionButtonDefaults.elevation()
          },
          modifier = Modifier.testTag("add_bazar_fab"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = strings.addBazarTitle,
          )
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = innerPadding.calculateBottomPadding())
        .testTag("bazar_screen"),
      contentPadding = PaddingValues(bottom = 96.dp),
    ) {
      item {
        DeepGreenHeaderBand(
          title = strings.bazarScreenTitle,
          subtitle = if (isBn) uiState.messNameBn else uiState.messNameEn,
        )
      }

      // Month Selector, Summary Total, Bazar Duty Banner & Search Bar
      item {
        Column(
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MessCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = { selectedMonthId = shiftMonthId(selectedMonthId, -1) },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("bazar_prev_month_btn"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  contentDescription = if (isBn) "পূর্বের মাস" else "Previous month",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Outlined.CalendarToday,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = formatBengaliMonthYear(selectedMonthId),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.testTag("bazar_selected_month_label"),
                )
              }
              IconButton(
                onClick = {
                  if (selectedMonthId < uiState.currentMonthId) {
                    selectedMonthId = shiftMonthId(selectedMonthId, 1)
                  }
                },
                enabled = selectedMonthId < uiState.currentMonthId,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("bazar_next_month_btn"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = if (isBn) "পরের মাস" else "Next month",
                  tint = if (selectedMonthId < uiState.currentMonthId) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    messColors.secondaryText.copy(alpha = 0.35f)
                  },
                )
              }
            }
          }

          MessCard(contentPadding = PaddingValues(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "${strings.monthlyTotalBazar} (${formatBengaliMonthYear(selectedMonthId)})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = messColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = formatTaka(monthTotalAmount),
                  style = MaterialTheme.typography.headlineMedium,
                  fontSize = 26.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("bazar_monthly_total"),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = strings.totalEntriesLabel,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = localizedDigits(monthEntries.size.toString()),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          // Bazar Duty Schedule Banner
          MessCard(
            onClick = onOpenBazarDuty,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier.testTag("bazar_duty_banner_card"),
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
                Icon(
                  imageVector = Icons.Outlined.EventAvailable,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = if (isBn) "বাজারের পালা" else "Bazar Duty Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = if (todayDutyNames.isNotBlank()) {
                      if (isBn) "আজ: $todayDutyNames" else "Today: $todayDutyNames"
                    } else {
                      if (isBn) "তালিকা দেখতে বা দায়িত্ব দিতে ট্যাপ করুন" else "Tap to view or assign duty"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (isBn) "বাজারের পালা" else "Bazar Duty Schedule",
                tint = messColors.secondaryText,
              )
            }
          }

          MessTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = if (isBn) "খুঁজুন" else "Search",
            placeholder = if (isBn) "বাজারদার বা পণ্যের নাম লিখুন..." else "Search buyer or item...",
            leadingIcon = Icons.Outlined.Search,
            trailingIcon = if (searchQuery.isNotEmpty()) {
              {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = if (isBn) "মুছুন" else "Clear",
                    tint = messColors.secondaryText,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            } else {
              null
            },
            testTag = "bazar_search_input",
          )
        }
      }

      if (uiState.isCurrentMonthClosed) {
        item {
          Surface(
            color = messColors.dueRedSoft,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
              .testTag("bazar_month_closed_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = strings.monthClosedBannerTitle,
                tint = messColors.dueRed,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.monthClosedBannerDesc,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.dueRed,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      if (groupedEntries.isEmpty()) {
        item {
          Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            MessCard(contentPadding = PaddingValues(24.dp)) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(
                  imageVector = Icons.Outlined.ShoppingBag,
                  contentDescription = null,
                  tint = messColors.secondaryText,
                  modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = strings.noBazarEntriesMsg,
                  style = MaterialTheme.typography.bodyMedium,
                  color = messColors.secondaryText,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
      } else {
        groupedEntries.forEach { (dateIso, dayEntries) ->
          val dateDisplay = if (dateIso.contains("-")) {
            formatBengaliHandoverDate(dateIso)
          } else {
            dayEntries.firstOrNull()?.let { if (isBn) it.dateTextBn else it.dateTextEn.ifBlank { it.dateTextBn } }.orEmpty()
          }
          val dayTotal = dayEntries.sumOf { it.amount }

          item(key = "header_$dateIso") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = dateDisplay,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (dateIso == uiState.todayDateIso) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(50))
                      .background(messColors.advanceGreenSoft)
                      .padding(horizontal = 8.dp, vertical = 2.dp),
                  ) {
                    Text(
                      text = strings.todayTag,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = messColors.textAccentGreen,
                    )
                  }
                }
              }
              Text(
                text = formatTaka(dayTotal),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = messColors.textAccentGreen,
              )
            }
          }

          items(dayEntries, key = { it.id }) { entry ->
            val buyerIds = entry.resolvedBuyerIds()
            val buyerNames = entry.resolvedBuyerNames(membersById, isBn = isBn)
            val buyerDisplayName = buyerNames.joinToString(", ")
            val visibleAvatarCount = buyerIds.size.coerceAtLeast(1).coerceAtMost(3)
            val extraAvatarCount = (buyerIds.size - 3).coerceAtLeast(0)
            val avatarStackWidth = when {
              buyerIds.size <= 1 -> 36.dp
              else -> (32 + (visibleAvatarCount - 1) * 18 + if (extraAvatarCount > 0) 18 else 0).dp
            }

            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
              MessCard(
                modifier = Modifier.testTag("bazar_entry_card_${entry.id}"),
                contentPadding = PaddingValues(16.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                  ) {
                    if (buyerIds.size >= 2) {
                      Box(modifier = Modifier.width(avatarStackWidth).height(34.dp)) {
                        for (idx in 0 until visibleAvatarCount) {
                          val bId = buyerIds[idx]
                          val member = membersById[bId]
                          val photoUrl = uiState.memberPhotoUrls[bId]?.takeIf { it.isNotBlank() }
                            ?: member?.resolvedPhoto().orEmpty()
                          val initials = member?.initials
                            ?: buyerNames.getOrNull(idx)?.trim()?.take(1)?.ifBlank { if (isBn) "ব" else "B" }
                            ?: if (isBn) "ব" else "B"
                          MemberAvatar(
                            initials = initials,
                            photoUrl = photoUrl,
                            photoData = member?.photoData.orEmpty(),
                            size = 32.dp,
                            modifier = Modifier
                              .align(Alignment.CenterStart)
                              .offset(x = (idx * 18).dp),
                          )
                        }
                        if (extraAvatarCount > 0) {
                          Surface(
                            shape = RoundedCornerShape(50),
                            color = messColors.advanceGreenSoft,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                              .align(Alignment.CenterStart)
                              .offset(x = (visibleAvatarCount * 18).dp)
                              .size(26.dp),
                          ) {
                            Box(contentAlignment = Alignment.Center) {
                              Text(
                                text = "+${localizedDigits(extraAvatarCount.toString())}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = messColors.textAccentGreen,
                              )
                            }
                          }
                        }
                      }
                    } else {
                      val firstBuyerId = buyerIds.firstOrNull().orEmpty()
                      val firstBuyer = membersById[firstBuyerId]
                      val firstBuyerPhotoUrl = uiState.memberPhotoUrls[firstBuyerId]?.takeIf { it.isNotBlank() }
                        ?: firstBuyer?.resolvedPhoto().orEmpty()
                      val firstBuyerInitials = firstBuyer?.initials
                        ?: buyerNames.firstOrNull()?.trim()?.take(1)?.ifBlank { if (isBn) "ব" else "B" }
                        ?: if (isBn) "ব" else "B"
                      MemberAvatar(
                        initials = firstBuyerInitials,
                        photoUrl = firstBuyerPhotoUrl,
                        photoData = firstBuyer?.photoData.orEmpty(),
                        size = 36.dp,
                      )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                      Text(
                        text = buyerDisplayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("bazar_entry_buyers_${entry.id}"),
                      )
                      Text(
                        text = if (isBn) entry.dateTextBn.ifBlank { dateDisplay } else dateDisplay.ifBlank { entry.dateTextEn },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = messColors.secondaryText,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = formatTaka(entry.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = if (isBn) entry.itemsBn else entry.itemsEn,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface,
                )

                if (entry.note.isNotBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }

                val receiptPhotoSource = entry.resolvedReceiptPhoto()
                val receiptThumbModel = remember(receiptPhotoSource) { toCoilImageModel(receiptPhotoSource) }
                if (receiptPhotoSource.isNotBlank() && receiptThumbModel != null) {
                  Spacer(modifier = Modifier.height(10.dp))
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, messColors.border),
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { fullScreenPhotoUrl = receiptPhotoSource }
                      .testTag("bazar_receipt_thumb_${entry.id}"),
                  ) {
                    Row(
                      modifier = Modifier.padding(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                          .data(receiptThumbModel)
                          .crossfade(true)
                          .build(),
                        contentDescription = strings.bazarReceiptTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                          .size(56.dp)
                          .clip(RoundedCornerShape(8.dp)),
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Icon(
                        imageVector = Icons.Outlined.Receipt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = strings.bazarReceiptTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = messColors.textAccentGreen,
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                    }
                  }
                }

                if (isManager) {
                  Spacer(modifier = Modifier.height(10.dp))
                  HorizontalDivider(color = messColors.border, thickness = 1.dp)
                  Spacer(modifier = Modifier.height(4.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    TextButton(
                      onClick = { onOpenEditBazar(entry.id) },
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bazar_edit_btn_${entry.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = strings.editBazarTitle,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = if (isBn) "সম্পাদনা" else "Edit",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(
                      onClick = { entryToDelete = entry },
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bazar_delete_btn_${entry.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = strings.deleteBtn,
                        tint = messColors.dueRed,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = strings.deleteBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = messColors.dueRed,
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
  }

  val deleteTarget = entryToDelete
  if (isManager && deleteTarget != null) {
    val isDeleting = uiState.deletingBazarId == deleteTarget.id
    AlertDialog(
      onDismissRequest = { if (!isDeleting) entryToDelete = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.deleteBazarConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.deleteBazarConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = messColors.secondaryText,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteBazar(deleteTarget) {
              entryToDelete = null
            }
          },
          enabled = !isDeleting,
          shape = flatCornerShape(8, 12),
          elevation = flatButtonElevation(),
          colors = ButtonDefaults.buttonColors(
            containerColor = messColors.dueRed,
            contentColor = Color.White,
          ),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("bazar_delete_confirm_btn"),
        ) {
          if (isDeleting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = Color.White,
            )
          } else {
            Text(strings.deleteBtn, fontWeight = FontWeight.SemiBold)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = { entryToDelete = null },
          enabled = !isDeleting,
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }

  val viewerUrl = fullScreenPhotoUrl
  val viewerModel = remember(viewerUrl) { viewerUrl?.let { toCoilImageModel(it) } }
  if (!viewerUrl.isNullOrBlank() && viewerModel != null) {
    Dialog(
      onDismissRequest = { fullScreenPhotoUrl = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.94f))
          .testTag("bazar_receipt_fullscreen_dialog"),
      ) {
        AsyncImage(
          model = ImageRequest.Builder(LocalContext.current)
            .data(viewerModel)
            .crossfade(true)
            .build(),
          contentDescription = strings.bazarReceiptTitle,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        )
        IconButton(
          onClick = { fullScreenPhotoUrl = null },
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(16.dp)
            .size(48.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.6f))
            .testTag("bazar_receipt_fullscreen_close"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = strings.closeBtn,
            tint = Color.White,
          )
        }
      }
    }
  }
}
