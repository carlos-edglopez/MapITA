package com.roblex.mapita.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import java.time.DayOfWeek
import java.time.LocalDate

private val HourHeight = 64.dp
private val TimeColumnWidth = 48.dp
private val MinDayWidth = 56.dp
private val HeaderHeight = 48.dp

/** Empty space under the grid so the floating action button does not cover the last hour. */
private val BottomSpace = 88.dp

/** Hours shown when the classes fit inside them: 7:00 to 15:00. */
private const val DEFAULT_FIRST_HOUR = 7
private const val DEFAULT_END_HOUR = 15

/**
 * Weekly timetable from Sunday to Saturday: one column per day, one row per hour.
 * Each class is a block placed by its start and end time; overlapping classes share the width.
 *
 * In landscape the 7 columns fill the screen. In portrait each column keeps a minimum width
 * and the grid scrolls sideways. Today's column is highlighted.
 */
@Composable
fun WeekScheduleGrid(
    items: List<ScheduleItem>,
    onClassClick: (classId: String) -> Unit,
    modifier: Modifier = Modifier,
    today: DayOfWeek = LocalDate.now().dayOfWeek,
) {
    val hours = remember(items) { visibleHours(items) }
    val blocksByDay = remember(items) {
        weekDays.associateWith { day -> placeBlocks(items.filter { day in it.scheduleClass.days }) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val dayWidth = max(MinDayWidth, (maxWidth - TimeColumnWidth) / weekDays.size)
        val gridWidth = TimeColumnWidth + dayWidth * weekDays.size

        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState()),
        ) {
            // Day names stay on top while the hours scroll.
            Row(modifier = Modifier.height(HeaderHeight)) {
                Spacer(Modifier.width(TimeColumnWidth))
                weekDays.forEach { day ->
                    DayHeader(
                        day = day,
                        isToday = day == today,
                        modifier = Modifier
                            .width(dayWidth)
                            .fillMaxHeight(),
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.width(gridWidth))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = BottomSpace),
            ) {
                TimeColumn(hours = hours)
                weekDays.forEach { day ->
                    DayColumn(
                        blocks = blocksByDay[day].orEmpty(),
                        hours = hours,
                        width = dayWidth,
                        isToday = day == today,
                        onClassClick = onClassClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHeader(
    day: DayOfWeek,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val shortLabel = dayShortLabel(day)
    val longLabel = dayLongLabel(day)
    Box(
        modifier = modifier.clearAndSetSemantics { contentDescription = longLabel },
        contentAlignment = Alignment.Center,
    ) {
        if (isToday) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        } else {
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TimeColumn(hours: IntRange) {
    Column(modifier = Modifier.width(TimeColumnWidth)) {
        hours.forEach { hour ->
            Box(
                modifier = Modifier
                    .height(HourHeight)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = formatTime(hour * 60),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun DayColumn(
    blocks: List<PlacedBlock>,
    hours: IntRange,
    width: Dp,
    isToday: Boolean,
    onClassClick: (classId: String) -> Unit,
) {
    val hourCount = hours.last - hours.first + 1
    val firstMinute = hours.first * 60
    val lineColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .width(width)
            .height(HourHeight * hourCount)
            .background(
                if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.06f) else Color.Transparent,
            ),
    ) {
        repeat(hourCount) { index ->
            HorizontalDivider(
                modifier = Modifier.offset(y = HourHeight * index),
                color = lineColor,
            )
        }
        VerticalDivider(modifier = Modifier.fillMaxHeight(), color = lineColor)

        blocks.forEach { block ->
            val scheduleClass = block.item.scheduleClass
            val laneWidth = width / block.laneCount
            val top = HourHeight * ((scheduleClass.startMinutes - firstMinute) / 60f)
            val height = HourHeight * ((scheduleClass.endMinutes - scheduleClass.startMinutes) / 60f)
            ClassBlock(
                item = block.item,
                onClick = { onClassClick(scheduleClass.id) },
                modifier = Modifier
                    .offset(x = laneWidth * block.lane, y = top)
                    .width(laneWidth)
                    .height(height)
                    .padding(2.dp),
            )
        }
    }
}

@Composable
private fun ClassBlock(
    item: ScheduleItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = subjectColors(item.subject.colorIndex)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Column(modifier = Modifier.padding(4.dp)) {
            Text(
                text = item.subject.name,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            val room = item.scheduleClass.room
            if (room.isNotBlank()) {
                Text(
                    text = room,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A class block inside its day column: it uses lane [lane] out of [laneCount]. */
private data class PlacedBlock(
    val item: ScheduleItem,
    val lane: Int,
    val laneCount: Int,
)

/**
 * Places the classes of one day side by side when they overlap.
 * Overlapping classes form a group; each class takes the first free lane, and every class
 * in the group shares the number of lanes the group needed.
 */
private fun placeBlocks(items: List<ScheduleItem>): List<PlacedBlock> {
    val sorted = items.sortedWith(
        compareBy({ it.scheduleClass.startMinutes }, { it.scheduleClass.endMinutes }),
    )
    val placed = mutableListOf<PlacedBlock>()
    val group = mutableListOf<Pair<ScheduleItem, Int>>()
    val laneEnds = mutableListOf<Int>() // end minute of the last class in each lane
    var groupEnd = Int.MIN_VALUE

    fun closeGroup() {
        group.forEach { (item, lane) -> placed += PlacedBlock(item, lane, laneEnds.size) }
        group.clear()
        laneEnds.clear()
    }

    sorted.forEach { item ->
        val start = item.scheduleClass.startMinutes
        val end = item.scheduleClass.endMinutes
        if (start >= groupEnd) closeGroup()

        var lane = laneEnds.indexOfFirst { it <= start }
        if (lane == -1) {
            lane = laneEnds.size
            laneEnds += end
        } else {
            laneEnds[lane] = end
        }
        group += item to lane
        groupEnd = if (group.size == 1) end else maxOf(groupEnd, end)
    }
    closeGroup()
    return placed
}

/** Rows of the grid: 7:00 to 15:00, extended when a class starts earlier or ends later. */
private fun visibleHours(items: List<ScheduleItem>): IntRange {
    if (items.isEmpty()) return DEFAULT_FIRST_HOUR until DEFAULT_END_HOUR
    val firstHour = minOf(DEFAULT_FIRST_HOUR, items.minOf { it.scheduleClass.startMinutes } / 60)
    val endHour = maxOf(DEFAULT_END_HOUR, (items.maxOf { it.scheduleClass.endMinutes } + 59) / 60)
    return firstHour until endHour.coerceAtMost(24)
}
