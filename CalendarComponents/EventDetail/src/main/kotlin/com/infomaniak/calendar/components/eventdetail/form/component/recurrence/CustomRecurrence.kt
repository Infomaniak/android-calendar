/*
 * Infomaniak Calendar - Android
 * Copyright (C) 2026 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.infomaniak.calendar.components.eventdetail.form.component.recurrence

import android.annotation.SuppressLint
import android.os.Parcelable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateSet
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.CollectionPreviewParameterProvider
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.infomaniak.calendar.components.calendar.component.datepicker.CalendarDatePicker
import com.infomaniak.calendar.components.calendar.component.datepicker.CalendarDatePickerState
import com.infomaniak.scrollpicker.datePicker.SelectableDates
import com.infomaniak.calendar.components.eventdetail.form.component.PickerCard
import com.infomaniak.calendar.components.eventdetail.form.component.PickerSectionTitle
import com.infomaniak.calendar.components.eventdetail.models.DayRecurrenceType
import com.infomaniak.calendar.components.eventdetail.theme.CustomColors
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatDayAndFullMonth
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatDayAndFullMonthWithYear
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatFullDayName
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatFullMonthName
import com.infomaniak.calendar.components.foundation.utils.timeFormatter.formatNarrowDayName
import com.infomaniak.calendar.components.resources.R
import com.infomaniak.designsystem.core.theme.EsdsTheme
import com.infomaniak.designsystem.icons.EsdsIcons
import com.infomaniak.designsystem.icons.symbols.Check
import com.infomaniak.scrollpicker.ScrollPicker
import com.infomaniak.scrollpicker.ScrollPickerDefaults
import com.infomaniak.scrollpicker.ScrollPickerState
import com.infomaniak.scrollpicker.allPluralForms
import com.infomaniak.scrollpicker.durationPicker.BigDurationScrollPickerUnit
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPicker
import com.infomaniak.scrollpicker.durationPicker.DurationScrollPickerState
import com.infomaniak.scrollpicker.rememberWidestTextWidth
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.parcelize.Parcelize
import kotlin.enums.EnumEntries
import com.infomaniak.scrollpicker.R as RPicker

@Composable
fun CustomRecurrence(
    recurrenceState: RecurrenceState,
    firstDayOfWeek: () -> DayOfWeek?,
    recurrenceText: @Composable () -> String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        RecurrenceText(recurrenceText)
        RecurrenceSection(recurrenceState, firstDayOfWeek)
        RecurrenceEndSection(recurrenceState)
    }
}

@Composable
private fun RecurrenceText(recurrenceText: @Composable () -> String) {
    Text(
        text = recurrenceText(),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    )
}

@Composable
private fun RecurrenceSection(
    recurrenceState: RecurrenceState,
    firstDayOfWeek: () -> DayOfWeek?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        PickerSectionTitle(stringResource(R.string.recurrenceEvery))
        PickerCard { DurationScrollPicker(recurrenceState.durationState, modifier = Modifier.fillMaxWidth()) }

        AnimatedContent(
            targetState = recurrenceState.durationState.unit,
            contentAlignment = Alignment.TopCenter,
        ) { unit ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(EsdsTheme.spacing.md))

                when (unit) {
                    BigDurationScrollPickerUnit.Day -> Unit
                    BigDurationScrollPickerUnit.Week -> DayOfWeekPicker(
                        firstDayOfWeek = firstDayOfWeek,
                        selectedDays = recurrenceState.selectedDays,
                    )
                    BigDurationScrollPickerUnit.Month -> DayOfMonthPicker(
                        date = recurrenceState.eventStartDate,
                        selectedMonthDay = recurrenceState.selectedMonthDay,
                    )
                    BigDurationScrollPickerUnit.Year -> DayOfYearPicker(
                        date = recurrenceState.eventStartDate,
                        selectedYearDay = recurrenceState.selectedYearDay,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayOfWeekPicker(
    firstDayOfWeek: () -> DayOfWeek?,
    selectedDays: SnapshotStateSet<DayOfWeek>,
    modifier: Modifier = Modifier,
) {
    val firstDay = firstDayOfWeek() ?: return
    val locale = LocalLocale.current.platformLocale
    val interactionSources = remember { List(7) { MutableInteractionSource() }.toMutableStateList() }

    ButtonGroup(
        modifier = modifier.fillMaxWidth(),
        overflowIndicator = {}, // Never triggered since weights force all 7 items to fit
    ) {
        DayOfWeek.entries.startingOn(firstDay).forEach { day ->
            customItem(
                buttonGroupContent = {
                    FilledTonalToggleButton(
                        checked = day in selectedDays,
                        onCheckedChange = { checked ->
                            // Keeps the last selected day checked, because a weekly recurrence repeats on at least one day.
                            if (checked) selectedDays.add(day) else if (selectedDays.size > 1) selectedDays.remove(day)
                        },
                        interactionSource = interactionSources[day.ordinal],
                        buttonSize = ToggleButtonSize.ExtraSmall,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSources[day.ordinal]),
                    ) {
                        val fullDayName = day.formatFullDayName()
                        Text(
                            text = day.formatNarrowDayName(locale),
                            modifier = Modifier.clearAndSetSemantics { contentDescription = fullDayName },
                        )
                    }
                },
                menuContent = {}, // Required by API, unused here
            )
        }
    }
}

private fun EnumEntries<DayOfWeek>.startingOn(day: DayOfWeek): List<DayOfWeek> {
    val days = this.toList()
    val index = days.indexOf(day)
    return days.drop(index) + days.take(index)
}

@SuppressLint("ComposeMutableParameters")
@Composable
private fun DayOfMonthPicker(
    date: LocalDate,
    selectedMonthDay: MutableState<DayRecurrenceType>,
    modifier: Modifier = Modifier,
) {
    val dayOfMonth = date.day
    val dayOfWeek = date.dayOfWeek

    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), modifier = modifier) {
        Item(
            checked = { selectedMonthDay.value == DayRecurrenceType.OnTheDay },
            onCheckedChange = { selectedMonthDay.value = DayRecurrenceType.OnTheDay },
            shapes = ListItemDefaults.segmentedShapes(0, 3),
            text = stringResource(R.string.recurrencePatternDayOfMonth, dayOfMonth),
        )
        Item(
            checked = { selectedMonthDay.value == DayRecurrenceType.FirstOccurrence },
            onCheckedChange = { selectedMonthDay.value = DayRecurrenceType.FirstOccurrence },
            shapes = ListItemDefaults.segmentedShapes(1, 3),
            text = stringResource(R.string.recurrencePatternFirstWeekday, dayOfWeek.formatFullDayName()),
        )
        Item(
            checked = { selectedMonthDay.value == DayRecurrenceType.LastOccurrence },
            onCheckedChange = { selectedMonthDay.value = DayRecurrenceType.LastOccurrence },
            shapes = ListItemDefaults.segmentedShapes(2, 3),
            text = stringResource(R.string.recurrencePatternLastWeekday, dayOfWeek.formatFullDayName()),
        )
    }
}

@SuppressLint("ComposeMutableParameters")
@Composable
private fun DayOfYearPicker(
    date: LocalDate,
    selectedYearDay: MutableState<DayRecurrenceType>,
    modifier: Modifier = Modifier,
) {
    val monthOfYear = date.month.formatFullMonthName()
    val dayOfWeek = date.dayOfWeek.formatFullDayName()

    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), modifier = modifier) {
        Item(
            checked = { selectedYearDay.value == DayRecurrenceType.OnTheDay },
            onCheckedChange = { selectedYearDay.value = DayRecurrenceType.OnTheDay },
            shapes = ListItemDefaults.segmentedShapes(0, 3),
            text = stringResource(R.string.recurrencePatternDate, date.formatDayAndFullMonth()),
        )
        Item(
            checked = { selectedYearDay.value == DayRecurrenceType.FirstOccurrence },
            onCheckedChange = { selectedYearDay.value = DayRecurrenceType.FirstOccurrence },
            shapes = ListItemDefaults.segmentedShapes(1, 3),
            text = inMonth(monthOfYear, stringResource(R.string.recurrencePatternFirstWeekday, dayOfWeek)),
        )
        Item(
            checked = { selectedYearDay.value == DayRecurrenceType.LastOccurrence },
            onCheckedChange = { selectedYearDay.value = DayRecurrenceType.LastOccurrence },
            shapes = ListItemDefaults.segmentedShapes(2, 3),
            text = inMonth(monthOfYear, stringResource(R.string.recurrencePatternLastWeekday, dayOfWeek)),
        )
    }
}

@Composable
private fun inMonth(month: String, pattern: String): String {
    val locale = LocalLocale.current.platformLocale
    return stringResource(R.string.recurrencePatternInMonth, month, pattern.replaceFirstChar { it.lowercase(locale) })
}

@Composable
private fun RecurrenceEndSection(recurrenceState: RecurrenceState, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        PickerSectionTitle(stringResource(R.string.recurrenceEnd))
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            Item(
                text = stringResource(R.string.recurrenceEndNever),
                checked = { recurrenceState.selectedEnd == RecurrenceEnd.Never },
                onCheckedChange = { recurrenceState.selectedEnd = RecurrenceEnd.Never },
                shapes = SegmentedItemShapes.First,
            )

            Item(
                text = stringResource(R.string.recurrenceEndAfter),
                checked = { recurrenceState.selectedEnd == RecurrenceEnd.AfterNumberOfTime },
                onCheckedChange = { recurrenceState.selectedEnd = RecurrenceEnd.AfterNumberOfTime },
                shapes = SegmentedItemShapes.Middle,
            )

            AnimatedVisibility(recurrenceState.selectedEnd == RecurrenceEnd.AfterNumberOfTime) {
                SegmentedListItem(
                    modifier = Modifier.bringIntoViewWhileEntering(),
                    shapes = SegmentedItemShapes.Middle,
                    colors = CustomColors.EventFormItemColors,
                    content = { OccurrenceLimitPicker(recurrenceState, modifier = Modifier.fillMaxWidth()) },
                )
            }

            val untilDate = recurrenceState.selectedEnd as? RecurrenceEnd.UntilDate
            val date = untilDate?.date?.formatDayAndFullMonthWithYear()
            val untilDateLabel = date
                ?.let { stringResource(R.string.recurrenceEndUntilTemplate, it) }
                ?: stringResource(R.string.recurrenceEndUntil)
            Item(
                text = untilDateLabel,
                checked = { untilDate != null },
                onCheckedChange = {
                    if (recurrenceState.selectedEnd !is RecurrenceEnd.UntilDate) {
                        recurrenceState.selectedEnd = RecurrenceEnd.UntilDate(
                            initialDate = recurrenceState.durationState.unit.initialDate(recurrenceState.eventStartDate),
                            eventStartDate = recurrenceState.eventStartDate,
                        )
                    }
                },
                shapes = SegmentedItemShapes.Last,
            )

            AnimatedVisibility(untilDate != null) {
                // Animates on the UntilDate itself, even while it leaves. Otherwise, the leaving picker has no state to show once another end is picked.
                val shownUntilDate = remember { untilDate }
                if (shownUntilDate != null) {
                    SegmentedListItem(
                        modifier = Modifier.bringIntoViewWhileEntering(),
                        shapes = SegmentedItemShapes.Last,
                        colors = CustomColors.EventFormItemColors,
                        // TODO: Do first day of week
                        content = { CalendarDatePicker(state = shownUntilDate.pickerState, firstDayOfWeek = DayOfWeek.MONDAY) },
                    )
                }
            }
        }
    }
}

/**
 * Scrolls along as the content expands, so it ends up entirely in view, above the system bars and the keyboard.
 *
 * A single request would stop at the end of the scrollable content, which is still growing with the expansion, so one is
 * made on every frame until the content is fully shown.
 */
@Composable
context(animatedVisibilityScope: AnimatedVisibilityScope)
private fun Modifier.bringIntoViewWhileEntering(insets: WindowInsets = WindowInsets.safeDrawing): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    var size by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(Unit) {
        if (animatedVisibilityScope.transition.currentState == EnterExitState.Visible) return@LaunchedEffect // Shown from the start, nothing opened.
        while (animatedVisibilityScope.transition.targetState == EnterExitState.Visible) {
            // The scrolling container goes under the system bars, so the area below the content they cover is requested too.
            val area = Rect(0f, 0f, size.width.toFloat(), size.height.toFloat() + insets.getBottom(density))
            launch { requester.bringIntoView(area) }
            if (animatedVisibilityScope.transition.currentState == EnterExitState.Visible) break
            withFrameNanos {}
        }
    }

    return onSizeChanged { size = it }
        .bringIntoViewRequester(requester)
}

@Composable
private fun OccurrenceLimitPicker(
    recurrenceState: RecurrenceState,
    modifier: Modifier = Modifier,
) {
    val range = recurrenceState.currentOccurrenceLimitRange

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier,
    ) {
        ScrollPicker(
            items = remember(range) { range.toList() },
            contentDescription = stringResource(RPicker.string.contentDescriptionAmount),
            state = recurrenceState.occurrenceLimitPickerState,
            modifier = Modifier.width(ScrollPickerDefaults.MinWheelWidth),
            loop = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            onInput = String::toIntOrNull,
        )

        OccurrenceLimitUnit(range = range, selectedOccurrenceCount = { recurrenceState.selectedCoercedOccurrenceCount })
    }
}

@Composable
private fun OccurrenceLimitUnit(range: IntRange, selectedOccurrenceCount: () -> Int) {
    val resources = LocalResources.current
    val locale = resources.configuration.locales[0]
    val allLabels = remember(resources, locale, range) {
        resources.allPluralForms(R.plurals.recurrenceEndOccurrences, range)
    }

    Text(
        text = pluralStringResource(R.plurals.recurrenceEndOccurrences, selectedOccurrenceCount()),
        style = ScrollPickerDefaults.textStyle,
        textAlign = TextAlign.Center,
        // Keeps the widest label's width. Otherwise, the row recenters the wheel when the label changes with the count.
        modifier = Modifier.width(rememberWidestTextWidth(allLabels, ScrollPickerDefaults.textStyle)),
    )
}

@Composable
private fun Item(
    shapes: ListItemShapes,
    text: String,
    checked: () -> Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: () -> Boolean = { true },
) {
    val isChecked = checked()

    SegmentedListItem(
        checked = isChecked,
        onCheckedChange = onCheckedChange,
        shapes = shapes,
        modifier = modifier,
        enabled = enabled(),
        trailingContent = if (isChecked) ({ Icon(EsdsIcons.Check.Small, null) }) else null,
        content = { Text(text) },
        colors = CustomColors.EventFormItemColors,
    )
}

private fun BigDurationScrollPickerUnit.initialDate(startDay: LocalDate): LocalDate {
    val offset = when (this) {
        BigDurationScrollPickerUnit.Day -> DatePeriod(days = 7)
        BigDurationScrollPickerUnit.Week -> DatePeriod(months = 1)
        BigDurationScrollPickerUnit.Month -> DatePeriod(years = 1)
        BigDurationScrollPickerUnit.Year -> DatePeriod(years = 5)
    }
    return startDay + offset
}

private object SegmentedItemShapes {
    val First @Composable get() = ListItemDefaults.segmentedShapes(0, 3)
    val Middle @Composable get() = ListItemDefaults.segmentedShapes(1, 3)
    val Last @Composable get() = ListItemDefaults.segmentedShapes(2, 3)
}

@Stable
class RecurrenceState(
    internal val eventStartDate: LocalDate,
    initialDurationQuantity: Int,
    initialDurationUnit: BigDurationScrollPickerUnit,
    initialEnd: RecurrenceEnd,
    initialOccurrenceLimit: Int,
    initialSelectedDays: Set<DayOfWeek>,
    initialSelectedMonthDay: DayRecurrenceType,
    initialSelectedYearDay: DayRecurrenceType,
) {
    val durationState = DurationScrollPickerState(
        units = BigDurationScrollPickerUnit.entries,
        initialQuantity = initialDurationQuantity,
        initialUnit = initialDurationUnit,
    )

    var selectedEnd by mutableStateOf(initialEnd)

    internal val currentOccurrenceLimitRange: IntRange
        get() = when (durationState.unit) {
            BigDurationScrollPickerUnit.Day,
            BigDurationScrollPickerUnit.Week,
            BigDurationScrollPickerUnit.Month -> OccurrenceLimitRange
            BigDurationScrollPickerUnit.Year -> YearOccurrenceLimitRange
        }
    internal val occurrenceLimitPickerState = ScrollPickerState(
        initialIndex = initialOccurrenceLimit - currentOccurrenceLimitRange.first,
    )

    /**
     * Caps the picked limit to the unit's range, even when the unit changed while the picker was hidden.
     * Otherwise, a limit picked for days, weeks or months goes past the yearly maximum.
     */
    val selectedCoercedOccurrenceCount: Int
        get() = (currentOccurrenceLimitRange.first + occurrenceLimitPickerState.selectedIndex)
            .coerceIn(currentOccurrenceLimitRange)

    // Per unit states
    // Week unit
    val selectedDays = mutableStateSetOf<DayOfWeek>().apply { addAll(initialSelectedDays) }

    // Month
    val selectedMonthDay = mutableStateOf(initialSelectedMonthDay)

    // Year
    val selectedYearDay = mutableStateOf(initialSelectedYearDay)

    companion object {
        // The calendar backend expands occurrences up to 500 times. If by then an occurrence lands further than the year 9999, it will
        // fail at saving the event. To make sure it never happens in the next 100 years, limit each unit so it can never happen.
        // 99*99 will always work for the next 100 years except if you choose to repeat years in which case the limit is 80
        // repetitions except if you choose the 29th of February in which case the repetition limit is 20.
        private val OccurrenceLimitRange = 1..99
        private val YearOccurrenceLimitRange = 1..20

        const val DefaultOccurrenceLimit = 1
        val DefaultDayRecurrenceType = DayRecurrenceType.OnTheDay
        fun defaultSelectedDays(eventStartDate: LocalDate): Set<DayOfWeek> = setOf(eventStartDate.dayOfWeek)

        val Saver = listSaver<RecurrenceState, Any?>(
            save = {
                listOf(
                    it.eventStartDate,
                    it.durationState.quantity,
                    it.durationState.unit,
                    when (val end = it.selectedEnd) {
                        is RecurrenceEnd.UntilDate -> with(RecurrenceEnd.UntilDate.pickerStateSaver(it.eventStartDate)) {
                            save(end.pickerState)
                        }
                        else -> end
                    },
                    it.selectedCoercedOccurrenceCount,
                    // TODO: Use autoSaver once on Compose 1.13+, SnapshotStateSet only parcels its first element before (b/537461421)
                    ArrayList(it.selectedDays),
                    it.selectedMonthDay.value,
                    it.selectedYearDay.value,
                )
            },
            restore = {
                val eventStartDate = it[0] as LocalDate
                @Suppress("UNCHECKED_CAST")
                RecurrenceState(
                    eventStartDate = eventStartDate,
                    initialDurationQuantity = it[1] as Int,
                    initialDurationUnit = it[2] as BigDurationScrollPickerUnit,
                    initialEnd = it[3] as? RecurrenceEnd
                        ?: RecurrenceEnd.UntilDate(RecurrenceEnd.UntilDate.pickerStateSaver(eventStartDate).restore(it[3]!!)!!),
                    initialOccurrenceLimit = it[4] as Int,
                    initialSelectedDays = (it[5] as ArrayList<DayOfWeek>).toSet(),
                    initialSelectedMonthDay = it[6] as DayRecurrenceType,
                    initialSelectedYearDay = it[7] as DayRecurrenceType,
                )
            },
        )
    }
}

sealed interface RecurrenceEnd {
    @Parcelize
    data object Never : RecurrenceEnd, Parcelable
    @Parcelize
    data object AfterNumberOfTime : RecurrenceEnd, Parcelable

    class UntilDate internal constructor(internal val pickerState: CalendarDatePickerState) : RecurrenceEnd {
        constructor(initialDate: LocalDate, eventStartDate: LocalDate) : this(
            CalendarDatePickerState(initialSelectedDate = initialDate, selectableDates = onlyDatesFrom(eventStartDate)),
        )

        val date: LocalDate get() = pickerState.selectedDate

        internal companion object {
            fun pickerStateSaver(eventStartDate: LocalDate) = CalendarDatePickerState.Saver(onlyDatesFrom(eventStartDate))

            private fun onlyDatesFrom(firstDate: LocalDate) = object : SelectableDates {
                override fun isSelectableDate(date: LocalDate) = date >= firstDate
                override fun isSelectableYear(year: Int) = year >= firstDate.year
            }
        }
    }
}

@Preview(device = "spec:width=1080px,height=3840px,dpi=440")
@Composable
private fun Preview(@PreviewParameter(RecurrenceEndPreviewParameter::class) end: RecurrenceEnd) {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            CustomRecurrence(
                modifier = Modifier.padding(16.dp),
                firstDayOfWeek = { DayOfWeek.MONDAY },
                recurrenceText = { "Every 2 days, forever" },
                recurrenceState = remember {
                    RecurrenceState(
                        eventStartDate = LocalDate(2026, 1, 1),
                        initialDurationQuantity = 2,
                        initialDurationUnit = BigDurationScrollPickerUnit.Year,
                        initialEnd = end,
                        initialOccurrenceLimit = RecurrenceState.DefaultOccurrenceLimit,
                        initialSelectedDays = setOf(DayOfWeek.THURSDAY),
                        initialSelectedMonthDay = RecurrenceState.DefaultDayRecurrenceType,
                        initialSelectedYearDay = DayRecurrenceType.OnTheDay,
                    )
                },
            )
        }
    }
}

private class RecurrenceEndPreviewParameter : CollectionPreviewParameterProvider<RecurrenceEnd>(
    listOf(
        RecurrenceEnd.AfterNumberOfTime,
        RecurrenceEnd.UntilDate(initialDate = LocalDate(2026, 2, 1), eventStartDate = LocalDate(2026, 1, 1)),
    ),
)
