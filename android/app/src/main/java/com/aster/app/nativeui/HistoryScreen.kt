package com.aster.app.nativeui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    state: NativeUiState,
    onDelete: (String) -> Unit = {},
    onClear: () -> Unit = {},
) {
    val colors = AsterTheme.colors
    var filter by rememberSaveable { mutableIntStateOf(0) }

    val history = state.server?.history.orEmpty()
        .filter {
            when (filter) {
                1 -> it.isOutgoing
                2 -> !it.isOutgoing
                else -> true
            }
        }
        .sortedByDescending { it.finishedAt.takeIf { time -> time > 0 } ?: it.startedAt }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 130.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) {
                    ScreenHeader(
                        eyebrow = "历史",
                        title = "来往记录",
                        subtitle = "发送与接收的完整记录，只保存在这台电脑上。",
                    )
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClear) { Text("清空") }
                }
            }
            Spacer(Modifier.height(16.dp))
            FilterBar(current = filter, onSelect = { filter = it })
            Spacer(Modifier.height(8.dp))
        }

        if (history.isEmpty()) {
            item {
                Spacer(Modifier.height(26.dp))
                EmptyState(
                    title = if (filter == 0) "还没有传输记录" else "这里还是空的",
                    subtitle = "发出或收下第一个文件后，记录会出现在这里。",
                    icon = {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = colors.textFaint,
                        )
                    },
                )
            }
        } else {
            itemsIndexed(history, key = { _, entry -> entry.id }) { index, entry ->
                val millis = entry.finishedAt.takeIf { it > 0 } ?: entry.startedAt
                val day = dayLabel(millis)
                val previousDay = history.getOrNull(index - 1)?.let { previous ->
                    dayLabel(previous.finishedAt.takeIf { it > 0 } ?: previous.startedAt)
                }
                if (index == 0 || day != previousDay) {
                    Text(
                        day,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textFaint,
                        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp, start = 4.dp),
                    )
                }
                HistoryRow(entry, onDelete = { onDelete(entry.id) })
                Spacer(Modifier.height(9.dp))
            }
        }
    }
}

@Composable
private fun FilterBar(current: Int, onSelect: (Int) -> Unit) {
    val colors = AsterTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.card)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf("全部" to 0, "发送" to 1, "接收" to 2).forEach { (label, value) ->
            val selected = current == value
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (selected) colors.ink else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colors.onInk else colors.textSecondary,
                )
            }
        }
    }
}

private fun dayLabel(millis: Long): String {
    if (millis <= 0) return "更早"
    val now = System.currentTimeMillis()
    val cal = java.util.Calendar.getInstance()
    val today = java.util.Calendar.getInstance()
    cal.timeInMillis = millis
    val sameYear = cal.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR)
    val todayKey = "${today.get(java.util.Calendar.YEAR)}-${today.get(java.util.Calendar.DAY_OF_YEAR)}"
    val key = "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.DAY_OF_YEAR)}"
    return when {
        key == todayKey -> "今天"
        cal.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR) - 1 &&
            sameYear -> "昨天"
        sameYear -> SimpleDateFormat("M月d日", Locale.getDefault()).format(Date(millis))
        else -> SimpleDateFormat("yyyy年M月d日", Locale.getDefault()).format(Date(millis))
    }
}
