package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BirthdayDateUtils
import com.example.data.BirthdayUiModel
import com.example.ui.MiladiUiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSecondaryButton
import com.example.ui.theme.LocalLiquidGlassPalette

@Composable
fun CalendarScreen(
    uiState: MiladiUiState,
    bottomPadding: PaddingValues,
    onMonthSelect: (Int) -> Unit,
    onBirthdayClick: (BirthdayUiModel) -> Unit,
    onAddInMonth: (Int) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val groupedByMonth = remember(uiState.allBirthdays) {
        uiState.allBirthdays.groupBy { it.birthMonth }
    }
    val selectedMonthBirthdays = remember(groupedByMonth, uiState.selectedMonth) {
        groupedByMonth[uiState.selectedMonth].orEmpty().sortedBy { it.birthDay }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = bottomPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "months_header") {
                Column {
                    Text(
                        text = stringResource(R.string.months_title),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = stringResource(R.string.months_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.textMuted
                        )
                    )
                }
            }

            item(key = "months_grid") {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 520.dp) 4 else 3
                    val rows = (1..12).chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { monthRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                monthRow.forEach { month ->
                                    val count = groupedByMonth[month]?.size ?: 0
                                    val isSelected = month == uiState.selectedMonth
                                    MonthGlassTile(
                                        monthNumber = month,
                                        monthName = BirthdayDateUtils.monthName(month),
                                        count = count,
                                        selected = isSelected,
                                        onClick = { onMonthSelect(month) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "selected_month_heading") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = BirthdayDateUtils.monthName(uiState.selectedMonth),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = when (selectedMonthBirthdays.size) {
                            0 -> stringResource(R.string.months_count_zero)
                            1 -> stringResource(R.string.months_count_one)
                            else -> stringResource(R.string.months_count_many, selectedMonthBirthdays.size)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = palette.accentPrimary
                        )
                    )
                }
            }

            if (selectedMonthBirthdays.isEmpty()) {
                item(key = "empty_month") {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.months_empty_selected,
                                    BirthdayDateUtils.monthName(uiState.selectedMonth)
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = palette.textSecondary
                                ),
                                textAlign = TextAlign.Center
                            )
                            LiquidGlassSecondaryButton(
                                text = stringResource(R.string.home_add_first),
                                icon = Icons.Rounded.Add,
                                onClick = { onAddInMonth(uiState.selectedMonth) },
                                modifier = Modifier.testTag("add_in_selected_month_button")
                            )
                        }
                    }
                }
            } else {
                items(selectedMonthBirthdays, key = { "month_item_${it.id}" }) { item ->
                    BirthdayGlassRowCard(
                        birthday = item,
                        onClick = { onBirthdayClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGlassTile(
    monthNumber: Int,
    monthName: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(20.dp)
    val hasBirthdays = count > 0

    val bgBrush = when {
        selected -> Brush.linearGradient(
            colors = listOf(
                palette.accentPrimary.copy(alpha = 0.40f),
                palette.orbPrimary.copy(alpha = 0.28f)
            )
        )
        hasBirthdays -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                palette.accentSecondary.copy(alpha = 0.10f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.03f)
            )
        )
    }

    val borderColor = when {
        selected -> palette.accentPrimary
        hasBirthdays -> Color.White.copy(alpha = 0.36f)
        else -> Color.White.copy(alpha = 0.14f)
    }

    Column(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor), shape)
            .clickable(onClick = onClick)
            .testTag("month_tile_$monthNumber")
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = monthName,
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (selected || hasBirthdays) Color.White else palette.textMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    when {
                        selected -> Color.White.copy(alpha = 0.28f)
                        hasBirthdays -> palette.accentPrimary.copy(alpha = 0.25f)
                        else -> Color.White.copy(alpha = 0.06f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (hasBirthdays || selected) Color.White else palette.textMuted,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}
