package com.qreader.reader.base

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import com.qreader.reader.constant.Theme
import com.qreader.reader.help.config.AppConfig
import com.qreader.reader.lib.theme.ThemeStore
import com.qreader.reader.lib.theme.backgroundColor
import com.qreader.reader.lib.theme.primaryColor
import com.qreader.reader.utils.ColorUtils
import com.qreader.reader.utils.applyBackgroundTint
import com.qreader.reader.utils.disableAutoFill
import com.qreader.reader.utils.fullScreen
import com.qreader.reader.utils.hideSoftInput
import com.qreader.reader.utils.setLightStatusBar
import com.qreader.reader.utils.setNavigationBarColorAuto
import com.qreader.reader.utils.setStatusBarColorAuto

/**
 * 纯 Compose 页面的 Activity 基类。
 *
 * 与 [BaseActivity] 的差异：不要求 ViewBinding，根内容直接 [setContent]。
 * 仍复用主题 / 系统栏 / 语言 Context / 返回键 / 软键盘收起等公共逻辑。
 *
 * 不含 OptionsMenu 着色与 TitleBar 联动——Compose 页自己画顶栏。
 */
abstract class ComposeBaseActivity(
    val fullScreen: Boolean = true,
    private val theme: Theme = Theme.Auto,
    private val toolBarTheme: Theme = Theme.Auto,
) : AppCompatActivity() {

    val isInMultiWindow: Boolean
        @SuppressLint("ObsoleteSdkInt")
        get() {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                isInMultiWindowMode
            } else {
                false
            }
        }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppContextWrapper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        window.decorView.disableAutoFill()
        initTheme()
        super.onCreate(savedInstanceState)
        setupSystemBar()
        onBackPressedDispatcher.addCallback(this) {
            finish()
        }
        observeLiveBus()
        setContent { Content() }
        onActivityCreated(savedInstanceState)
    }

    /** 根 Compose 内容。子类实现；在 [onActivityCreated] 之前组合。 */
    @Composable
    protected abstract fun Content()

    /** setContent 之后的初始化（读 Pref、注册回调等）。 */
    protected abstract fun onActivityCreated(savedInstanceState: Bundle?)

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        setupSystemBar()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        setupSystemBar()
    }

    open fun initTheme() {
        when (theme) {
            Theme.Transparent -> setTheme(com.qreader.reader.R.style.AppTheme_Transparent)
            Theme.Dark -> {
                setTheme(com.qreader.reader.R.style.AppTheme_Dark)
                window.decorView.applyBackgroundTint(backgroundColor)
            }

            Theme.Light -> {
                setTheme(com.qreader.reader.R.style.AppTheme_Light)
                window.decorView.applyBackgroundTint(backgroundColor)
            }

            else -> {
                if (ColorUtils.isColorLight(primaryColor)) {
                    setTheme(com.qreader.reader.R.style.AppTheme_Light)
                } else {
                    setTheme(com.qreader.reader.R.style.AppTheme_Dark)
                }
                window.decorView.applyBackgroundTint(backgroundColor)
            }
        }
    }

    open fun setupSystemBar() {
        if (fullScreen && !isInMultiWindow) {
            fullScreen()
        }
        val isTransparentStatusBar = AppConfig.isTransparentStatusBar
        val statusBarColor = ThemeStore.statusBarColor(this, isTransparentStatusBar)
        setStatusBarColorAuto(statusBarColor, isTransparentStatusBar, fullScreen)
        if (toolBarTheme == Theme.Dark) {
            setLightStatusBar(false)
        } else if (toolBarTheme == Theme.Light) {
            setLightStatusBar(true)
        }
        upNavigationBarColor()
    }

    open fun upNavigationBarColor() {
        val navBarBg = ThemeStore.navigationBarColor(this)
        setNavigationBarColorAuto(navBarBg)
        // API 35+ 废弃 window.navigationBarColor；edge-to-edge 下本就应透明
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
    }

    open fun observeLiveBus() {}

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        return try {
            super.dispatchTouchEvent(ev)
        } catch (e: IllegalArgumentException) {
            e.printStackTrace()
            false
        }
    }

    override fun finish() {
        currentFocus?.hideSoftInput()
        super.finish()
    }
}
