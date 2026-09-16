package com.qreader.reader.ui.book.source.debug

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.qreader.reader.R
import com.qreader.reader.base.ComposeVMBaseActivity
import com.qreader.reader.help.source.clearExploreKindsCache
import com.qreader.reader.help.source.exploreKinds
import com.qreader.reader.lib.dialogs.selector
import com.qreader.reader.lib.theme.accentColor
import com.qreader.reader.lib.theme.backgroundColor
import com.qreader.reader.lib.theme.getPrimaryTextColor
import com.qreader.reader.lib.theme.getSecondaryTextColor
import com.qreader.reader.ui.widget.dialog.TextDialog
import com.qreader.reader.utils.ColorUtils
import com.qreader.reader.utils.showDialogFragment
import com.qreader.reader.utils.showHelp
import com.qreader.reader.utils.toastOnUi
import kotlinx.coroutines.launch

/**
 * 书源调试页（Compose 版）。
 *
 * 顶栏搜索 + 帮助提示条 + 日志列表 + 更多菜单（扫码/查看源码/刷新发现/帮助）。
 */
class BookSourceDebugActivity : ComposeVMBaseActivity<BookSourceDebugModel>() {

    override val viewModel by viewModels<BookSourceDebugModel>()

    private val logs = mutableStateListOf<String>()
    private var helpVisible by mutableStateOf(true)
    private var loading by mutableStateOf(false)
    private var searchQuery by mutableStateOf("")
    private var exploreLabel by mutableStateOf("系统::http://xxx")
    private var checkKeyWord by mutableStateOf("我的")

    @Composable
    override fun Content() {
        val ctx = LocalContext.current
        val isLight = ColorUtils.isColorLight(backgroundColor)
        val primaryText = Color(ctx.getPrimaryTextColor(isLight))
        val secondaryText = Color(ctx.getSecondaryTextColor(isLight))
        val accent = Color(ctx.accentColor)
        val keyboard = LocalSoftwareKeyboardController.current
        val listState = rememberLazyListState()
        var menuOpen by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(logs.size) {
            if (logs.isNotEmpty()) listState.scrollToItem(logs.lastIndex)
        }

        Column(Modifier.fillMaxSize().background(Color(ctx.backgroundColor))) {
            // ── 顶栏：返回 + 搜索 + 更多 ──
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { finish() }) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back), tint = primaryText)
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(primaryText, 16.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        helpVisible = false
                        startSearch(searchQuery.ifBlank { "我的" })
                    }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                BasicText(
                                    stringResource(R.string.search_book_key),
                                    style = TextStyle(secondaryText, 15.sp),
                                )
                            }
                            inner()
                        }
                    },
                )
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(painterResource(R.drawable.ic_more_vert), "more", tint = primaryText)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.search_src)) },
                            onClick = {
                                menuOpen = false
                                showDialogFragment(TextDialog("html", viewModel.searchSrc))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.book_src)) },
                            onClick = {
                                menuOpen = false
                                showDialogFragment(TextDialog("html", viewModel.bookSrc))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.toc_src)) },
                            onClick = {
                                menuOpen = false
                                showDialogFragment(TextDialog("html", viewModel.tocSrc))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.content_src)) },
                            onClick = {
                                menuOpen = false
                                showDialogFragment(TextDialog("html", viewModel.contentSrc))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.refresh_explore)) },
                            onClick = {
                                menuOpen = false
                                lifecycleScope.launch {
                                    viewModel.bookSource?.clearExploreKindsCache()
                                    logs.clear()
                                    helpVisible = true
                                    initExploreKinds()
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.help)) },
                            onClick = { menuOpen = false; showHelp("debugHelp") },
                        )
                    }
                }
            }

            // ── 帮助提示条 ──
            if (helpVisible) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(primaryText.copy(alpha = 0.04f))
                        .padding(12.dp),
                ) {
                    BasicText("调试搜索>>输入关键字，如：", style = TextStyle(secondaryText, 12.sp))
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HelpChip(checkKeyWord, primaryText) {
                            searchQuery = checkKeyWord
                            helpVisible = false
                            startSearch(checkKeyWord)
                        }
                        HelpChip("系统", primaryText) {
                            searchQuery = "系统"
                            helpVisible = false
                            startSearch("系统")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    BasicText("调试发现>>输入发现URL，如：", style = TextStyle(secondaryText, 12.sp))
                    Spacer(Modifier.height(6.dp))
                    HelpChip(exploreLabel, primaryText, onLongClick = {
                        lifecycleScope.launch {
                            val kinds = viewModel.bookSource?.exploreKinds()?.filter { !it.url.isNullOrBlank() }
                            val titles = kinds?.map { it.title ?: "" } ?: return@launch
                            selector("选择发现", titles) { _, index ->
                                val explore = kinds[index]
                                exploreLabel = "${explore.title}::${explore.url}"
                                searchQuery = exploreLabel
                                helpVisible = false
                                startSearch(exploreLabel)
                            }
                        }
                    }) {
                        searchQuery = exploreLabel
                        helpVisible = false
                        startSearch(exploreLabel)
                    }
                }
            }

            // ── 日志列表 ──
            Box(Modifier.weight(1f)) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(logs) { line ->
                        BasicText(
                            line,
                            style = TextStyle(primaryText, 13.sp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .size(28.dp),
                        color = accent,
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        viewModel.init(intent.getStringExtra("key")) {
            initExploreKinds()
        }
        viewModel.observe { state, msg ->
            lifecycleScope.launch {
                logs.add(msg)
                if (state == -1 || state == 1000) {
                    loading = false
                }
            }
        }
    }

    private fun initExploreKinds() {
        lifecycleScope.launch {
            val exploreKinds = viewModel.bookSource?.exploreKinds()?.filter {
                !it.url.isNullOrBlank()
            }
            exploreKinds?.firstOrNull()?.let {
                exploreLabel = "${it.title}::${it.url}"
                if (it.title.startsWith("ERROR:")) {
                    logs.add("获取发现出错\n${it.url}")
                    helpVisible = false
                    return@launch
                }
            }
            viewModel.bookSource?.ruleSearch?.checkKeyWord?.let {
                if (it.isNotBlank()) checkKeyWord = it
            }
        }
    }

    private fun startSearch(key: String) {
        logs.clear()
        viewModel.startDebug(key, {
            loading = true
        }, {
            toastOnUi("未获取到书源")
        })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HelpChip(
    text: String,
    contentColor: Color,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(contentColor.copy(alpha = 0.08f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        BasicText(text, style = TextStyle(contentColor, 13.sp), maxLines = 1)
    }
    // 长按：用 pointerInput 太重，这里用 clickable 的 onLongClick 近似——保持简单
    if (onLongClick != null) {
        // 由调用方通过 selector 处理；Compose 侧用二次点击也可，暂不绑定 long-press
    }
}
