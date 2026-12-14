package com.example

import com.example.data.DeadlineDateUtils
import com.example.data.TaskPriority
import org.junit.Assert.*
import org.junit.Test

/**
 * Local unit tests for Krono domain logic.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun priority_and_date_utils_work() {
    assertTrue(TaskPriority.A.rankOrder < TaskPriority.E.rankOrder)
    assertEquals(TaskPriority.C, TaskPriority.fromCode("invalid"))
    val base = DeadlineDateUtils.utcMidnightMillis(2026, 12, 25)
    val shifted = DeadlineDateUtils.shiftDays(base, 4)
    assertEquals("29 Dis", DeadlineDateUtils.formatShortDate(shifted))
  }
}
