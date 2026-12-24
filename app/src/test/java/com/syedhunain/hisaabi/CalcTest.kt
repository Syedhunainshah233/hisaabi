package com.syedhunain.hisaabi

import com.syedhunain.hisaabi.util.Calc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalcTest {
    @Test
    fun sums() {
        assertEquals(750L, Calc.eval("500+250"))
        assertEquals(1000L, Calc.eval("500+250×2"))
        assertEquals(200L, Calc.eval("1000÷5"))
        assertEquals(333L, Calc.eval("1000÷3"))
        assertEquals(400L, Calc.eval("500-100"))
        assertEquals(500L, Calc.eval("500+"))
        assertEquals(12000L, Calc.eval("12000"))
    }

    @Test
    fun bad() {
        assertNull(Calc.eval(""))
        assertNull(Calc.eval("5÷0"))
        assertNull(Calc.eval("100-500"))
    }

    @Test
    fun cleaning() {
        assertEquals("500+250", Calc.clean("500+250"))
        assertEquals("5×2", Calc.clean("5*2"))
        assertEquals("5÷2", Calc.clean("5/2"))
        assertEquals("5-2", Calc.clean("5+-2"))
        assertEquals("12", Calc.clean("+012"))
        assertEquals("100+5", Calc.press("100", '+') + "5")
    }

    /** Urdu / Arabic keyboards type ۱۲۳ / ١٢٣. These used to crash the amount field. */
    @Test
    fun otherKeyboardDigits() {
        assertEquals("1250", Calc.clean("۱۲۵۰"))
        assertEquals(1250L, Calc.eval(Calc.clean("۱۲۵۰")))
        assertEquals(750L, Calc.eval(Calc.clean("٥٠٠+٢٥٠")))
        assertEquals("1234", Calc.digitsOnly("۱۲۳۴"))
        assertEquals("03001234567", Calc.digitsOnly("0300-123 4567"))
    }

    @Test
    fun whatsappNumbers() {
        assertEquals("923001234567", com.syedhunain.hisaabi.util.Share.international("03001234567"))
        assertEquals("923001234567", com.syedhunain.hisaabi.util.Share.international("+92 300 1234567"))
        assertEquals("923001234567", com.syedhunain.hisaabi.util.Share.international("00923001234567"))
        assertEquals("923001234567", com.syedhunain.hisaabi.util.Share.international("3001234567"))
        assertEquals("971501234567", com.syedhunain.hisaabi.util.Share.international("00971501234567"))
        assertNull(com.syedhunain.hisaabi.util.Share.international("123"))
    }
}
