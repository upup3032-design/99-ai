package com.ishaai.app

import com.ishaai.app.core.*
import org.junit.Assert.*
import org.junit.Test

class CommandTest {
    @Test fun unknownActionIsIgnored() = assertNull(parseAction("DELETE_ALL", "x"))
    @Test fun openAppIsAllowed() = assertEquals(Action(Kind.OPEN_APP, "YouTube"), parseAction("OPEN_APP", " YouTube "))
    @Test fun sendIsRisky() = assertTrue(isRisky("Send"))
    @Test fun stopIsDetected() { assertTrue(isStop("99 STOP")); assertFalse(isStop("YouTube kholo")) }
}
