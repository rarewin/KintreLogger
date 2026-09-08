package org.tirasweel.kintrelogger

import org.junit.Assert.assertEquals
import org.junit.Test
import org.tirasweel.kintrelogger.ui.components.toIsoString
import org.tirasweel.kintrelogger.ui.components.toJapaneseDisplayString
import java.time.LocalDate

class DateFormattingTest {

    @Test
    fun testToIsoString() {
        val date = LocalDate.of(2026, 9, 7)
        assertEquals("2026-09-07", date.toIsoString())
    }

    @Test
    fun testToJapaneseDisplayString() {
        // 2026-09-07 is Monday (月)
        val date = LocalDate.of(2026, 9, 7)
        assertEquals("2026年9月7日 (月)", date.toJapaneseDisplayString())
    }
}
