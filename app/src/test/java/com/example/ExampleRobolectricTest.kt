package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeadlineDateUtils
import com.example.data.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Krono", appName)
  }

  @Test
  fun `priority ordering and date shifting work as expected`() {
    assertTrue(TaskPriority.A.rankOrder < TaskPriority.E.rankOrder)
    assertEquals(TaskPriority.C, TaskPriority.fromCode("unknown"))
    val base = DeadlineDateUtils.utcMidnightMillis(2026, 12, 25)
    val shifted = DeadlineDateUtils.shiftDays(base, 4)
    assertEquals("29 Dis", DeadlineDateUtils.formatShortDate(shifted))
  }
}
