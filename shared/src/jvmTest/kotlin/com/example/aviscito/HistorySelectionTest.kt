package com.example.aviscito

import androidx.lifecycle.ViewModelStore
import com.example.aviscito.data.PillDao
import com.example.aviscito.data.PillHistoryEntry
import com.example.aviscito.data.PillRepository
import com.example.aviscito.features.history.HistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HistorySelectionTest {
    @Test
    fun monthAndDayNavigationCancelObsoleteCollectors() = withDatabase { database ->
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val store = ViewModelStore()
            try {
                val months = mutableMapOf<Long, MutableSharedFlow<List<Long>>>()
                val days = mutableMapOf<Long, MutableSharedFlow<List<PillHistoryEntry>>>()
                val dao = object : PillDao by database.pillDao() {
                    override fun getTakenDaysInRange(startEpochDay: Long, endEpochDay: Long) =
                        months.getOrPut(startEpochDay) { MutableSharedFlow(replay = 1) }

                    override fun getHistoryForDay(epochDay: Long) =
                        days.getOrPut(epochDay) { MutableSharedFlow(replay = 1) }
                }
                val viewModel = HistoryViewModel(PillRepository(dao))
                store.put("history", viewModel)
                val initial = viewModel.state.value
                val firstDay = LocalDate(initial.currentYear, initial.currentMonth, 1).toEpochDays()
                runCurrent()
                val firstMonth = months.getValue(firstDay)
                firstMonth.emit(listOf(firstDay))
                runCurrent()
                assertEquals(setOf(firstDay), viewModel.state.value.takenEpochDays)

                viewModel.selectDay(firstDay)
                runCurrent()
                val oldDay = days.getValue(firstDay)
                val firstEntry = PillHistoryEntry(1, 1, "First", 0, firstDay, 480, firstDay)
                oldDay.emit(listOf(firstEntry))
                runCurrent()
                assertEquals(listOf(firstEntry), viewModel.state.value.historyForSelectedDay)

                viewModel.selectDay(firstDay + 1)
                assertTrue(viewModel.state.value.historyForSelectedDay.isEmpty())
                runCurrent()
                val newDay = days.getValue(firstDay + 1)
                val newEntry = firstEntry.copy(id = 2, takenAtEpochDay = firstDay + 1)
                newDay.emit(listOf(newEntry))
                oldDay.emit(listOf(firstEntry))
                runCurrent()
                assertEquals(0, oldDay.subscriptionCount.value)
                assertEquals(listOf(newEntry), viewModel.state.value.historyForSelectedDay)

                viewModel.nextMonth()
                runCurrent()
                assertNull(viewModel.state.value.selectedEpochDay)
                assertEquals(0, newDay.subscriptionCount.value)
                assertEquals(0, firstMonth.subscriptionCount.value)
                val newMonth = months.entries.single { it.key != firstDay }
                newMonth.value.emit(listOf(newMonth.key))
                firstMonth.emit(listOf(firstDay + 2))
                runCurrent()
                assertEquals(setOf(newMonth.key), viewModel.state.value.takenEpochDays)

                viewModel.prevMonth()
                viewModel.nextMonth()
                viewModel.prevMonth()
                runCurrent()
                assertEquals(1, firstMonth.subscriptionCount.value)
                assertEquals(0, newMonth.value.subscriptionCount.value)
                assertEquals(setOf(firstDay + 2), viewModel.state.value.takenEpochDays)

                viewModel.selectDay(firstDay)
                runCurrent()
                viewModel.selectDay(null)
                runCurrent()
                assertEquals(0, oldDay.subscriptionCount.value)
                assertTrue(viewModel.state.value.historyForSelectedDay.isEmpty())
            } finally {
                store.clear()
                runCurrent()
                Dispatchers.resetMain()
            }
        }
    }
}
