package com.unicorn.player.activity

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import com.unicorn.player.R
import com.unicorn.player.adapter.AiProviderAdapter
import com.unicorn.player.util.ScreenCornerUtil
import com.unicorn.player.util.ai.AiProvider
import com.unicorn.player.util.ai.AiProviderRegistry
import com.unicorn.player.databinding.DialogAiProviderListBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.unicorn.player.activity.AiIntegrationActivity

/**
 * AI 提供商选择弹窗帮助类。
 * 用 BottomSheetDialog + R.style.BottomSheetDialogTheme，列出 13 个提供商显示名。
 */
class AiProviderListDialog(
    private val activity: AiIntegrationActivity,
    private val currentProviderId: String,
    private val onSelected: (AiProvider) -> Unit
) {

    fun show() {
        val dialog = BottomSheetDialog(activity, R.style.BottomSheetDialogTheme)
        val binding = DialogAiProviderListBinding.inflate(LayoutInflater.from(activity))
        dialog.setContentView(binding.root)

        binding.rvProviders.layoutManager =
            androidx.recyclerview.widget.LinearLayoutManager(activity)
        binding.rvProviders.adapter = AiProviderAdapter(
            providers = AiProviderRegistry.providers,
            currentProviderId = currentProviderId,
            onSelected = { provider ->
                dialog.dismiss()
                onSelected(provider)
            },
            highlightColor = ThemeSettingActivity.resolveHighlightColor(activity)
        )

        dialog.show()

        val window: android.view.Window? = dialog.window
        window?.let {
            val layoutParams = it.attributes
            layoutParams.windowAnimations = R.style.BottomSheetDialogTheme
            it.attributes = layoutParams
        }

        // 用 GradientDrawable 替代 MaterialShapeDrawable，防止拖拽时圆角被动画化为 0
        val designBottomSheet = dialog.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet
        )
        designBottomSheet?.post {
            val behavior = BottomSheetBehavior.from(designBottomSheet)
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
            behavior.isHideable = true
            behavior.skipCollapsed = true

            val cornerRadius = ScreenCornerUtil.getCornerRadiusPx(
                designBottomSheet.context,
                ScreenCornerUtil.SHEET_FALLBACK_CORNER_DP
            )
            val drawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(ThemeSettingActivity.resolveDialogPanelColor(activity))
                cornerRadii = floatArrayOf(
                    cornerRadius, cornerRadius, cornerRadius, cornerRadius,
                    0f, 0f, 0f, 0f
                )
            }
            designBottomSheet.background = drawable
            designBottomSheet.clipToOutline = true
            designBottomSheet.outlineProvider = ViewOutlineProvider.BACKGROUND
        }
    }
}
