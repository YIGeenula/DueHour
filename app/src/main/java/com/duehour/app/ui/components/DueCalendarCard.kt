package com.duehour.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duehour.app.data.model.DueInstallmentItem
import com.duehour.app.data.model.InstallmentStatus
import com.duehour.app.data.model.PurchasePlan
import com.duehour.app.ui.theme.tabularNumbers
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun DueCalendarCard(
    plans: List<PurchasePlan>,
    onPayInstallmentClick: (DueInstallmentItem) -> Unit
) {
    var selectedYearMonth by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                DateUtils.startOfDayMillis(timeInMillis)
            }
        )
    }

    val year = selectedYearMonth.get(Calendar.YEAR)
    val month = selectedYearMonth.get(Calendar.MONTH)

    // Map day start millis to list of DueInstallmentItem
    val itemsByDayMillis = remember(plans, year, month) {
        val map = mutableMapOf<Long, MutableList<DueInstallmentItem>>()
        plans.forEach { plan ->
            plan.installments.forEach { inst ->
                val dayStart = DateUtils.startOfDayMillis(inst.dueDateMillis)
                val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
                if (cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month) {
                    map.getOrPut(dayStart) { mutableListOf() }.add(
                        DueInstallmentItem(
                            plan = plan,
                            installment = inst,
                            status = inst.status()
                        )
                    )
                }
            }
        }
        map
    }

    var selectedDayMillis by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(itemsByDayMillis, year, month) {
        if (selectedDayMillis == null || !itemsByDayMillis.containsKey(selectedDayMillis)) {
            val firstUnpaidDay = itemsByDayMillis.entries
                .firstOrNull { entry -> entry.value.any { !it.installment.isPaid } }
                ?.key
            selectedDayMillis = firstUnpaidDay ?: itemsByDayMillis.keys.firstOrNull() ?: DateUtils.startOfDayMillis(
                (selectedYearMonth.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
            )
        }
    }

    val monthTotalDue = remember(itemsByDayMillis) {
        itemsByDayMillis.values.flatten()
            .filter { it.installment.status() != InstallmentStatus.PAID }
            .sumOf { it.installment.remainingAmount }
    }

    val monthFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.US) }
    val dayFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    SwissCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = monthFormatter.format(selectedYearMonth.time),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "Due this month: ${CurrencyFormatter.formatLkr(monthTotalDue)}",
                            style = MaterialTheme.typography.labelSmall.tabularNumbers().copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            selectedYearMonth = (selectedYearMonth.clone() as Calendar).apply {
                                add(Calendar.MONTH, -1)
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            selectedYearMonth = (selectedYearMonth.clone() as Calendar).apply {
                                add(Calendar.MONTH, 1)
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Days of Week Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Calendar Grid
            val daysList = remember(year, month) {
                val cal = (selectedYearMonth.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                var firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY
                if (firstDayOfWeek < 0) firstDayOfWeek += 7

                val list = mutableListOf<Long?>()
                repeat(firstDayOfWeek) { list.add(null) }
                for (d in 1..maxDays) {
                    val dayCal = (cal.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, d)
                    }
                    val dayStart = DateUtils.startOfDayMillis(dayCal.timeInMillis)
                    list.add(dayStart)
                }
                while (list.size % 7 != 0) {
                    list.add(null)
                }
                list
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                daysList.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        week.forEach { dayMillis ->
                            if (dayMillis == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val dayCal = Calendar.getInstance().apply { timeInMillis = dayMillis }
                                val dayNum = dayCal.get(Calendar.DAY_OF_MONTH)
                                val duesForDay = itemsByDayMillis[dayMillis] ?: emptyList()
                                val unpaidDues = duesForDay.filter { !it.installment.isPaid }
                                val hasUnpaid = unpaidDues.isNotEmpty()
                                val hasUrgent = unpaidDues.any { 
                                    val st = it.installment.status()
                                    st == InstallmentStatus.OVERDUE || st == InstallmentStatus.DUE_TODAY || st == InstallmentStatus.DUE_SOON
                                }
                                val hasAny = duesForDay.isNotEmpty()
                                val isSelected = selectedDayMillis == dayMillis
                                val isToday = dayMillis == DateUtils.todayStartMillis()

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedDayMillis = dayMillis },
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        hasUrgent -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f)
                                        hasUnpaid -> MaterialTheme.colorScheme.tertiaryContainer
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        hasAny -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = when {
                                        isToday && !isSelected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                        hasUrgent && !isSelected -> BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                                        hasUnpaid && !isSelected -> BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
                                        else -> null
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = when {
                                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                                        hasUrgent -> MaterialTheme.colorScheme.onErrorContainer
                                                        hasUnpaid -> MaterialTheme.colorScheme.onTertiaryContainer
                                                        isToday -> MaterialTheme.colorScheme.primary
                                                        hasAny -> MaterialTheme.colorScheme.onSurface
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    fontWeight = if (hasUnpaid || isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            )
                                            if (hasAny) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                                hasUrgent -> MaterialTheme.colorScheme.error
                                                                hasUnpaid -> MaterialTheme.colorScheme.tertiary
                                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                            }
                                                        )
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

            // Selected Day Details
            AnimatedVisibility(
                visible = selectedDayMillis != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val dayMillis = selectedDayMillis
                val dayItems = if (dayMillis != null) itemsByDayMillis[dayMillis] ?: emptyList() else emptyList()

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (dayMillis != null) dayFormatter.format(dayMillis) else "",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "${dayItems.size} installments",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }

                        if (dayItems.isEmpty()) {
                            Text(
                                text = "No payments due on this date.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                dayItems.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.plan.itemName,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${item.plan.providerName} • Inst #${item.installment.index} (${CurrencyFormatter.formatLkr(item.installment.remainingAmount)})",
                                                    style = MaterialTheme.typography.bodySmall.tabularNumbers().copy(
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                InstallmentStatusBadge(status = item.installment.status())
                                                if (!item.installment.isPaid) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onPayInstallmentClick(item) },
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "Pay",
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                color = MaterialTheme.colorScheme.primary,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
            }
        }
    }
}
