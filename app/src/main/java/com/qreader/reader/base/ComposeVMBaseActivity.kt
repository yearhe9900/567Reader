package com.qreader.reader.base

import androidx.lifecycle.ViewModel
import com.qreader.reader.constant.Theme

/**
 * 纯 Compose + ViewModel 的 Activity 基类。
 * 对应 View 体系的 [VMBaseActivity]，但不要求 ViewBinding。
 */
abstract class ComposeVMBaseActivity<VM : ViewModel>(
    fullScreen: Boolean = true,
    theme: Theme = Theme.Auto,
    toolBarTheme: Theme = Theme.Auto,
) : ComposeBaseActivity(fullScreen, theme, toolBarTheme) {

    protected abstract val viewModel: VM
}
