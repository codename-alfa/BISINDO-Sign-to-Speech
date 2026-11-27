package com.signtospeech.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import androidx.core.content.ContextCompat
import com.signtospeech.R
import com.signtospeech.databinding.DialogGestureGuideBinding

enum class GestureGuideTab {
    HURUF,
    KATA
}

class GestureGuideState {
    var activeTab: GestureGuideTab = GestureGuideTab.HURUF
        private set

    fun open(initialTab: GestureGuideTab = GestureGuideTab.HURUF) {
        activeTab = initialTab
    }

    fun selectTab(tab: GestureGuideTab) {
        activeTab = tab
    }
}

class GestureGuideDialog(
    private val context: Context,
    private val onDismissed: () -> Unit = {}
) {
    private val state = GestureGuideState()
    private var dialog: Dialog? = null
    private var dialogBinding: DialogGestureGuideBinding? = null

    val isShowing: Boolean
        get() = dialog?.isShowing == true

    val currentTab: GestureGuideTab
        get() = state.activeTab

    fun show(initialTab: GestureGuideTab = GestureGuideTab.HURUF) {
        state.open(initialTab)

        val dlg = dialog ?: Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            val binding = DialogGestureGuideBinding.inflate(LayoutInflater.from(context))
            dialogBinding = binding
            setContentView(binding.root)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setCancelable(true)
            setCanceledOnTouchOutside(true)

            binding.btnGuideTabHuruf.setOnClickListener {
                state.selectTab(GestureGuideTab.HURUF)
                renderTab()
            }
            binding.btnGuideTabKata.setOnClickListener {
                state.selectTab(GestureGuideTab.KATA)
                renderTab()
            }
            binding.btnCloseGestureGuide.setOnClickListener {
                dismiss()
            }
            setOnDismissListener {
                onDismissed()
            }
        }.also { dialog = it }

        renderTab()
        if (!dlg.isShowing) {
            dlg.show()
            val dm = context.resources.displayMetrics
            val targetWidth = (dm.widthPixels * 0.88f).toInt()
            val targetHeight = (dm.heightPixels * 0.72f).toInt()
            dlg.window?.setLayout(targetWidth, targetHeight)
        }
    }

    fun dismiss() {
        dialog?.let {
            if (it.isShowing) {
                it.dismiss()
            }
        }
    }

    private fun renderTab() {
        val binding = dialogBinding ?: return
        val isHuruf = state.activeTab == GestureGuideTab.HURUF

        binding.guideHurufContainer.visibility = if (isHuruf) View.VISIBLE else View.GONE
        binding.guideKataContainer.visibility = if (isHuruf) View.GONE else View.VISIBLE

        binding.btnGuideTabHuruf.setBackgroundResource(
            if (isHuruf) R.drawable.bg_guide_toggle_active else 0
        )
        binding.btnGuideTabHuruf.setTextColor(
            ContextCompat.getColor(
                context,
                if (isHuruf) R.color.white else R.color.guide_toggle_inactive_text
            )
        )

        binding.btnGuideTabKata.setBackgroundResource(
            if (!isHuruf) R.drawable.bg_guide_toggle_active else 0
        )
        binding.btnGuideTabKata.setTextColor(
            ContextCompat.getColor(
                context,
                if (!isHuruf) R.color.white else R.color.guide_toggle_inactive_text
            )
        )

        binding.scrollGestureGuide.post {
            binding.scrollGestureGuide.scrollTo(0, 0)
        }
    }
}
