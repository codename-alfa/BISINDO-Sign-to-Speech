package com.signtospeech.ui

import android.content.SharedPreferences

enum class TutorialStep {
    GESTURE_GUIDE,
    SWITCH_CAMERA,
    RECOGNITION_MODE,
    DELEGATE_MODE,
    TRANSCRIPT_CONTROLS
}

enum class TutorialPhase {
    IDLE,
    SHOWING_STEPS,
    SHOWING_COMPLETION_DIALOG,
    FINISHED_THIS_SESSION
}

interface TutorialPreferencesStore {
    fun getBoolean(key: String, def: Boolean): Boolean
    fun commit(key: String, value: Boolean)
}

class SharedPreferencesTutorialStore(
    private val prefs: SharedPreferences
) : TutorialPreferencesStore {

    override fun getBoolean(key: String, def: Boolean): Boolean =
        prefs.getBoolean(key, def)

    @Suppress("ApplySharedPref")
    override fun commit(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).commit()
    }
}

class TutorialStateController(
    private val store: TutorialPreferencesStore
) {
    private val steps = TutorialStep.values()

    var phase: TutorialPhase = TutorialPhase.IDLE
        private set

    var currentStepIndex: Int = 0
        private set

    val currentStep: TutorialStep?
        get() = if (phase == TutorialPhase.SHOWING_STEPS) {
            steps.getOrNull(currentStepIndex)
        } else {
            null
        }

    fun shouldAutoStart(hasDebugDemoOverride: Boolean): Boolean {
        if (hasDebugDemoOverride) return false
        if (phase != TutorialPhase.IDLE) return false
        return !store.getBoolean(KEY_DONT_SHOW_AGAIN, false)
    }

    fun start(): TutorialStep {
        phase = TutorialPhase.SHOWING_STEPS
        currentStepIndex = 0
        return steps[0]
    }

    fun advance(): TutorialStep? {
        if (phase != TutorialPhase.SHOWING_STEPS) return null
        val nextIndex = currentStepIndex + 1
        return if (nextIndex < steps.size) {
            currentStepIndex = nextIndex
            steps[nextIndex]
        } else {
            phase = TutorialPhase.SHOWING_COMPLETION_DIALOG
            null
        }
    }

    fun onCompletionConfirmed(dontShowAgain: Boolean) {
        store.commit(KEY_DONT_SHOW_AGAIN, dontShowAgain)
        phase = TutorialPhase.FINISHED_THIS_SESSION
    }

    fun onDismissedForSession() {
        phase = TutorialPhase.FINISHED_THIS_SESSION
    }

    fun restore(phase: TutorialPhase, stepIndex: Int) {
        this.phase = phase
        this.currentStepIndex = stepIndex.coerceIn(0, steps.lastIndex)
    }

    companion object {
        const val PREFS_NAME = "signtospeech_tutorial_prefs"
        const val KEY_DONT_SHOW_AGAIN = "tutorial_dont_show_again"
    }
}
