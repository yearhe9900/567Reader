package com.qreader.reader.ui.compose.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kyant.backdrop.Backdrop

/**
 * PreferenceFragment 与 Compose 玻璃 Toggle 之间的桥。
 *
 * 阅读页设置等仍是 Preference 列表（View 体系），但 Switch 要用 LiquidToggle；
 * LiquidToggle 需要 Backdrop 采样源，由 [com.qreader.reader.ui.book.read.config.MoreConfigGlassSheet]
 * 在组合时写入 [backdrop] / [isLightTheme]，onBind 时取出使用。
 * 仅服务「玻璃面板内的 Preference」场景，不要挪作全局单例配置。
 *
 * 必须用 Compose State：列表滑动后 Switch 的 setContent 重建组合时读到的是快照值，
 * 若用普通 @Volatile 字段，attach 晚于组合则永远拿到 null 并回退到无动画 FlatToggle。
 */
object GlassToggleHost {
    var backdrop by mutableStateOf<Backdrop?>(null)
        private set

    var isLightTheme by mutableStateOf(false)
        private set

    fun attach(backdrop: Backdrop, isLightTheme: Boolean) {
        this.backdrop = backdrop
        this.isLightTheme = isLightTheme
    }

    fun detach() {
        backdrop = null
    }
}
