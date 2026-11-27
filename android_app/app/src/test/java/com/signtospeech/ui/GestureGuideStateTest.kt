package com.signtospeech.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class GestureGuideStateTest {

    @Test
    fun testDefaultsToHurufTab() {
        val state = GestureGuideState()
        assertEquals(GestureGuideTab.HURUF, state.activeTab)
    }

    @Test
    fun testSelectTabSwitchesBetweenHurufAndKata() {
        val state = GestureGuideState()
        state.selectTab(GestureGuideTab.KATA)
        assertEquals(GestureGuideTab.KATA, state.activeTab)

        state.selectTab(GestureGuideTab.HURUF)
        assertEquals(GestureGuideTab.HURUF, state.activeTab)
    }

    @Test
    fun testOpenResetsToHurufByDefaultOrUsesExplicitTab() {
        val state = GestureGuideState()
        state.selectTab(GestureGuideTab.KATA)

        state.open()
        assertEquals(GestureGuideTab.HURUF, state.activeTab)

        state.open(GestureGuideTab.KATA)
        assertEquals(GestureGuideTab.KATA, state.activeTab)
    }
}
