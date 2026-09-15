package com.qreader.reader.ui.book.read

import android.widget.ImageView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.qreader.reader.ui.book.read.config.AutoReadGlassSheet
import com.qreader.reader.ui.book.read.config.BgTextConfigGlassSheet
import com.qreader.reader.ui.book.read.config.BookmarkGlassSheet
import com.qreader.reader.ui.book.read.config.ClickActionGlassSheet
import com.qreader.reader.ui.book.read.config.MoreConfigGlassSheet
import com.qreader.reader.ui.book.read.config.PaddingGlassSheet
import com.qreader.reader.ui.book.read.config.ReadAloudConfigGlassSheet
import com.qreader.reader.ui.book.read.config.ReadAloudGlassSheet
import com.qreader.reader.ui.book.read.config.ReadStyleGlassSheet
import com.qreader.reader.ui.book.changesource.ChangeBookSourceGlassSheet
import com.qreader.reader.ui.book.toc.TocGlassSheet
import com.qreader.reader.ui.book.read.config.TipConfigGlassSheet
import com.qreader.reader.ui.book.read.page.ReadView

/**
 * 阅读页 Compose 根布局。
 */
@Composable
fun ReadBookScreen(
    state: ReadPageOverlayState,
    readView: ReadView,
    cursorLeft: ImageView,
    cursorRight: ImageView,
    onBack: () -> Unit = {},
    onPrevChapter: () -> Unit = {},
    onNextChapter: () -> Unit = {},
    onSeekTo: (Int) -> Unit = {},
    onSearch: () -> Unit = {},
    onAutoPage: () -> Unit = {},
    onReplaceRule: () -> Unit = {},
    onToggleNightTheme: () -> Unit = {},
    onToggleBrightnessAuto: () -> Unit = {},
    onToggleBrightnessPos: () -> Unit = {},
    onBrightnessChange: (Float) -> Unit = {},
    onBrightnessChangeFinished: (Float) -> Unit = {},
    onCatalog: () -> Unit = {},
    onReadAloud: () -> Unit = {},
    onFont: () -> Unit = {},
    onSetting: () -> Unit = {},
    onDismissMenu: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val readBackdrop = rememberLayerBackdrop()
    val hostActivity = LocalContext.current as? ReadBookActivity

    Box(modifier = modifier.fillMaxSize()) {
        // ── 捕获层：ReadView（正文渲染）──
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(readBackdrop)
        ) {
            AndroidView(
                factory = { readView },
                modifier = Modifier.fillMaxSize(),
            )

            // 光标（Phase 6 改为 Compose）
            AndroidView(factory = { cursorLeft })
            AndroidView(factory = { cursorRight })
        }

        // ── ReadMenu 覆盖层 ──
        ReadMenuOverlay(
            state = state,
            backdrop = readBackdrop,
            onBack = onBack,
            onPrevChapter = onPrevChapter,
            onNextChapter = onNextChapter,
            onSeekTo = onSeekTo,
            onSearch = onSearch,
            onAutoPage = onAutoPage,
            onReplaceRule = onReplaceRule,
            onToggleNightTheme = onToggleNightTheme,
            onToggleBrightnessAuto = onToggleBrightnessAuto,
            onToggleBrightnessPos = onToggleBrightnessPos,
            onBrightnessChange = onBrightnessChange,
            onBrightnessChangeFinished = onBrightnessChangeFinished,
            onCatalog = onCatalog,
            onReadAloud = onReadAloud,
            onFont = onFont,
            onSetting = onSetting,
            onDismiss = onDismissMenu,
        )

        // ── 设置玻璃底部面板（采样 ReadView，必须在捕获层之外）──
        // 打开点击区域设置时隐藏，避免两层浮层叠在一起糊成一团
        if (state.showMoreConfigDialog && !state.showClickActionDialog) {
            MoreConfigGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showMoreConfigDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 界面玻璃底部面板 ──
        if (state.showReadStyleDialog) {
            ReadStyleGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showReadStyleDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 自动翻页玻璃面板 ──
        if (state.showAutoReadDialog) {
            AutoReadGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showAutoReadDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                    // 恢复自动翻页节奏（对齐原 Dialog onDismiss → onMenuHide）
                    hostActivity?.onMenuHide()
                },
            )
        }

        // ── 点击区域设置 ──
        if (state.showClickActionDialog) {
            ClickActionGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showClickActionDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 边距玻璃面板 ──
        if (state.showPaddingConfigDialog) {
            PaddingGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showPaddingConfigDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 书签编辑 ──
        state.pendingBookmark?.let { bm ->
            BookmarkGlassSheet(
                backdrop = readBackdrop,
                bookmark = bm,
                editPos = state.pendingBookmarkEditPos,
                onDismiss = {
                    state.pendingBookmark = null
                    state.pendingBookmarkEditPos = -1
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 信息栏玻璃面板 ──
        if (state.showTipConfigDialog) {
            TipConfigGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showTipConfigDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 文字/背景样式 ──
        if (state.showBgTextConfigDialog) {
            BgTextConfigGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showBgTextConfigDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 朗读设置 ──
        if (state.showReadAloudConfigDialog) {
            ReadAloudConfigGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showReadAloudConfigDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 朗读主面板 ──
        if (state.showReadAloudDialog) {
            ReadAloudGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showReadAloudDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
            )
        }

        // ── 书内搜索浮层 ──
        if (state.searchMenuVisible) {
            val activity = hostActivity
            SearchMenuGlassSheet(
                backdrop = readBackdrop,
                state = state,
                onPrevResult = {
                    val idx = (state.searchResultIndex - 1).coerceAtLeast(0)
                    state.searchResultIndex = idx
                    state.searchResults.getOrNull(idx)?.let { activity?.navigateToSearch(it, idx) }
                },
                onNextResult = {
                    val idx = (state.searchResultIndex + 1)
                        .coerceAtMost(state.searchResults.lastIndex.coerceAtLeast(0))
                    state.searchResultIndex = idx
                    state.searchResults.getOrNull(idx)?.let { activity?.navigateToSearch(it, idx) }
                },
                onOpenSearch = {
                    state.searchMenuVisible = false
                    activity?.openSearchActivity(state.searchQuery)
                },
                onMainMenu = {
                    state.searchMenuVisible = false
                    activity?.cancelSelect()
                    activity?.showMenuBar()
                },
                onExit = {
                    activity?.exitSearchMenu()
                },
                onDismiss = {
                    activity?.exitSearchMenu()
                },
            )
        }

        // ── 换源玻璃面板 ──
        if (state.showChangeSourceDialog) {
            val oldBook = com.qreader.reader.model.ReadBook.book
            ChangeBookSourceGlassSheet(
                backdrop = readBackdrop,
                oldBook = oldBook,
                onDismiss = {
                    state.showChangeSourceDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
                onChangeTo = { source, book, toc ->
                    hostActivity?.changeTo(source, book, toc)
                },
            )
        }

        // ── 目录玻璃页（全屏）──
        if (state.showTocDialog) {
            TocGlassSheet(
                backdrop = readBackdrop,
                onDismiss = {
                    state.showTocDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                },
                onOpenChapter = { index, chapterPos ->
                    state.showTocDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                    // viewModel 是 protected，用 ReadBook 的公开 openChapter 直接调用
                    com.qreader.reader.model.ReadBook.openChapter(index, chapterPos)
                },
                onDismissToMainMenu = {
                    state.showTocDialog = false
                    if (state.bottomDialogCount > 0) {
                        state.bottomDialogCount--
                    }
                    // 回退到阅读菜单（对齐原版 TocActivity 返回后菜单仍展开）
                    state.menuVisible = true
                },
            )
        }
    }
}
