package com.signtospeech.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorialStateControllerTest {

    private class FakeTutorialPreferencesStore : TutorialPreferencesStore {
        private val booleans = mutableMapOf<String, Boolean>()

        override fun getBoolean(key: String, def: Boolean): Boolean = booleans[key] ?: def

        override fun commit(key: String, value: Boolean) {
            booleans[key] = value
        }
    }

    @Test
    fun testFreshInstallAutoStartsAndWalksAllFiveSteps() {
        val store = FakeTutorialPreferencesStore()
        val controller = TutorialStateController(store)

        assertTrue(controller.shouldAutoStart(hasDebugDemoOverride = false))
        assertEquals(TutorialPhase.IDLE, controller.phase)
        assertNull(controller.currentStep)

        assertEquals(TutorialStep.GESTURE_GUIDE, controller.start())
        assertEquals(TutorialPhase.SHOWING_STEPS, controller.phase)
        assertEquals(0, controller.currentStepIndex)

        assertEquals(TutorialStep.SWITCH_CAMERA, controller.advance())
        assertEquals(TutorialStep.RECOGNITION_MODE, controller.advance())
        assertEquals(TutorialStep.DELEGATE_MODE, controller.advance())
        assertEquals(TutorialStep.TRANSCRIPT_CONTROLS, controller.advance())

        assertNull(controller.advance())
        assertEquals(TutorialPhase.SHOWING_COMPLETION_DIALOG, controller.phase)
    }

    @Test
    fun testUncheckedCompletionReplaysOnColdReopenButNotOnRecreation() {
        val store = FakeTutorialPreferencesStore()
        val session1 = TutorialStateController(store)

        session1.start()
        repeat(5) { session1.advance() }
        session1.onCompletionConfirmed(dontShowAgain = false)

        assertEquals(TutorialPhase.FINISHED_THIS_SESSION, session1.phase)
        assertFalse(store.getBoolean(TutorialStateController.KEY_DONT_SHOW_AGAIN, false))
        assertFalse(session1.shouldAutoStart(hasDebugDemoOverride = false))

        // Simulated Activity recreation (e.g., Dark Mode toggle)
        val recreated = TutorialStateController(store)
        recreated.restore(TutorialPhase.FINISHED_THIS_SESSION, 4)
        assertFalse(recreated.shouldAutoStart(hasDebugDemoOverride = false))

        // Simulated cold app reopen
        val coldReopen = TutorialStateController(store)
        assertTrue(coldReopen.shouldAutoStart(hasDebugDemoOverride = false))
    }

    @Test
    fun testCheckedCompletionPersistsDontShowAgainAcrossColdReopen() {
        val store = FakeTutorialPreferencesStore()
        val session1 = TutorialStateController(store)

        session1.start()
        repeat(5) { session1.advance() }
        session1.onCompletionConfirmed(dontShowAgain = true)

        assertEquals(TutorialPhase.FINISHED_THIS_SESSION, session1.phase)
        assertTrue(store.getBoolean(TutorialStateController.KEY_DONT_SHOW_AGAIN, false))

        val coldReopen = TutorialStateController(store)
        assertFalse(coldReopen.shouldAutoStart(hasDebugDemoOverride = false))
    }

    @Test
    fun testDebugDemoOverrideSuppressesAutoStart() {
        val store = FakeTutorialPreferencesStore()
        val controller = TutorialStateController(store)

        assertFalse(controller.shouldAutoStart(hasDebugDemoOverride = true))
    }

    @Test
    fun testDismissedForSessionLeavesDontShowAgainFalse() {
        val store = FakeTutorialPreferencesStore()
        val session1 = TutorialStateController(store)

        session1.start()
        session1.advance()
        session1.onDismissedForSession()

        assertEquals(TutorialPhase.FINISHED_THIS_SESSION, session1.phase)
        assertFalse(store.getBoolean(TutorialStateController.KEY_DONT_SHOW_AGAIN, false))
        assertFalse(session1.shouldAutoStart(hasDebugDemoOverride = false))

        val coldReopen = TutorialStateController(store)
        assertTrue(coldReopen.shouldAutoStart(hasDebugDemoOverride = false))
    }

    @Test
    fun testRestoreClampsOutOfRangeStepIndex() {
        val store = FakeTutorialPreferencesStore()
        val controller = TutorialStateController(store)

        controller.restore(TutorialPhase.SHOWING_STEPS, 2)
        assertEquals(TutorialPhase.SHOWING_STEPS, controller.phase)
        assertEquals(TutorialStep.RECOGNITION_MODE, controller.currentStep)

        controller.restore(TutorialPhase.SHOWING_STEPS, 99)
        assertEquals(TutorialStep.TRANSCRIPT_CONTROLS, controller.currentStep)

        controller.restore(TutorialPhase.SHOWING_STEPS, -5)
        assertEquals(TutorialStep.GESTURE_GUIDE, controller.currentStep)
    }
}
