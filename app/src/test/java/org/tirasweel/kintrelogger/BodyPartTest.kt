package org.tirasweel.kintrelogger

import org.junit.Assert.assertEquals
import org.junit.Test
import org.tirasweel.kintrelogger.data.model.BodyPart

class BodyPartTest {

    @Test
    fun testDisplayName() {
        assertEquals("胸", BodyPart.CHEST.displayName)
        assertEquals("背中", BodyPart.BACK.displayName)
        assertEquals("脚", BodyPart.LEGS.displayName)
        assertEquals("肩", BodyPart.SHOULDERS.displayName)
        assertEquals("腕", BodyPart.ARMS.displayName)
        assertEquals("腹筋", BodyPart.ABS.displayName)
        assertEquals("その他", BodyPart.OTHER.displayName)
    }

    @Test
    fun testFromString() {
        assertEquals(BodyPart.CHEST, BodyPart.fromString("CHEST"))
        assertEquals(BodyPart.CHEST, BodyPart.fromString("chest"))
        assertEquals(BodyPart.OTHER, BodyPart.fromString("unknown"))
        assertEquals(BodyPart.OTHER, BodyPart.fromString(null))
    }
}
