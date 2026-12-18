package com.example.elsa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandHandlerTest {

    @Test
    fun parseAlarmTime_numericFormats() {
        assertEquals(Pair(7, 30), CommandHandler.parseAlarmTime("set alarm for 7 30 am"))
        assertEquals(Pair(7, 30), CommandHandler.parseAlarmTime("set alarm for 7:30 a.m."))
        assertEquals(Pair(19, 30), CommandHandler.parseAlarmTime("set alarm for 7:30 pm"))
        assertEquals(Pair(19, 0), CommandHandler.parseAlarmTime("set alarm for 7 pm"))
        assertEquals(Pair(0, 0), CommandHandler.parseAlarmTime("set alarm for 12 am"))
        assertEquals(Pair(12, 0), CommandHandler.parseAlarmTime("set alarm for 12 pm"))
        assertEquals(Pair(21, 15), CommandHandler.parseAlarmTime("set alarm for 21:15"))
    }

    @Test
    fun parseAlarmTime_spokenEnglishWords() {
        assertEquals(Pair(7, 30), CommandHandler.parseAlarmTime("set alarm for seven thirty a m"))
        assertEquals(Pair(18, 15), CommandHandler.parseAlarmTime("set an alarm for six fifteen p m"))
        assertEquals(Pair(8, 0), CommandHandler.parseAlarmTime("set alarm for eight o clock"))
        assertEquals(Pair(7, 5), CommandHandler.parseAlarmTime("set alarm for seven oh five am"))
        assertEquals(Pair(14, 45), CommandHandler.parseAlarmTime("set alarm for two forty five pm"))
        assertEquals(Pair(0, 30), CommandHandler.parseAlarmTime("set alarm for twelve thirty a m"))
    }

    @Test
    fun parseAlarmTime_urduWords() {
        assertEquals(Pair(7, 0), CommandHandler.parseAlarmTime("الارم سات بجے لگاؤ"))
        assertEquals(Pair(19, 0), CommandHandler.parseAlarmTime("شام سات بجے کا الارم"))
    }

    @Test
    fun parseAlarmTime_invalidInputsReturnNull() {
        assertNull(CommandHandler.parseAlarmTime("set an alarm"))
        assertNull(CommandHandler.parseAlarmTime("set alarm for 25:00"))
        assertNull(CommandHandler.parseAlarmTime("set alarm for 7:75"))
    }
}
