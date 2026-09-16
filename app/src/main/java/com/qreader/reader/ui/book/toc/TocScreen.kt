package com.qreader.reader.ui.book.toc

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.appcompat.app.AppCompatActivity
import com.qreader.reader.R
import com.qreader.reader.data.appDb
import com.qreader.reader.data.entities.Book
import com.qreader.reader.data.entities.BookChapter
import com.qreader.reader.data.entities.Bookmark
import com.qreader.reader.help.book.BookHelp
import com.qreader.reader.help.book.ContentProcessor
import com.qreader.reader.help.book.isLocal
import com.qreader.reader.help.book.isVideo
import com.qreader.reader.help.book.simulatedTotalChapterNum
import com.qreader.reader.help.config.AppConfig
import com.qreader.reader.lib.theme.accentColor
import com.qreader.reader.lib.theme.backgroundColor
import com.qreader.reader.lib.theme.getPrimaryTextColor
import com.qreader.reader.lib.theme.getSecondaryTextColor
import com.qreader.reader.ui.book.bookmark.BookmarkDialog
import com.qreader.reader.ui.book.toc.rule.TxtTocRuleDialog
import com.qreader.reader.utils.ColorUtils
import com.qreader.reader.utils.showDialogFragment
import com.qreader.reader.utils.startActivityForBook
import com.qreader.reader.utils.toastOnUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 独立目录页（书籍详情 / 漫画 / 听书入口）。
 *
 * 与阅读页 [TocGlassSheet] 同一套列表语义，但不依赖 ReadBook 会话：
 * 由 [TocViewModel] 按 bookUrl 加载；点章节后 setResult 回传，Activity finish。
 * 视觉走主题色（非玻璃），适合无 backdrop 采样源的独立 Activity。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TocScreen(
    book: Book?,
    onBack: () -> Unit,
    onOpenChapter: (index: Int, chapterPos: Int, chapterChanged: Boolean, durVolumeIndex: Int, chapterInVolumeIndex: Int) -> Unit,
    onReverseToc: () -> Unit,
    onReloadToc: (Book) -> Unit,
    onExportBookmark: () -> Unit,
    onExportBookmarkMd: () -> Unit,
) {
    val ctx = LocalContext.current
    if (book == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BasicText(stringResource(R.string.loading), style = TextStyle(Color.Gray, 14.sp))
        }
        return
    }

    val pageBg = Color(ctx.backgroundColor)
    val isLight = ColorUtils.isColorLight(ctx.backgroundColor)
    val primaryText = Color(ctx.getPrimaryTextColor(isLight))
    val secondaryText = Color(ctx.getSecondaryTextColor(isLight))
    val accent = Color(ctx.accentColor)
    val volumeBg = primaryText.copy(alpha = 0.06f)

    val bookUrl = book.bookUrl
    val durIndex = book.durChapterIndex
    val total = book.simulatedTotalChapterNum()
    val durTitle = book.durChapterTitle ?: ""
    val isLocal = book.isLocal
    val isVideo = book.isVideo

    var tab by remember { mutableIntStateOf(0) }
    var searchActive by remember { mutableStateOf(false) }
    var searchKey by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var useReplace by remember { mutableStateOf(AppConfig.tocUiUseReplace) }
    var showWordCount by remember { mutableStateOf(AppConfig.tocCountWords) }

    val chapterListState = rememberLazyListState()
    val bookmarkListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    data class TocData(
        val chapters: List<BookChapter>,
        val titles: Map<String, String>,
        val cache: Set<String>,
    )

    val tocData by produceState(TocData(emptyList(), emptyMap(), emptySet()), bookUrl, searchKey, useReplace) {
        val end = (book.simulatedTotalChapterNum() - 1).coerceAtLeast(0)
        val chineseConvert = AppConfig.chineseConverterType != 0
        val (chs, titles) = withContext(Dispatchers.IO) {
            val list = if (searchKey.isBlank()) {
                appDb.bookChapterDao.getChapterList(bookUrl, 0, end)
            } else {
                appDb.bookChapterDao.search(bookUrl, searchKey, 0, end)
            }
            val rules = if (useReplace) {
                ContentProcessor.get(book.name, book.origin).getTitleReplaceRules()
            } else {
                null
            }
            val replaceBook = book.toReplaceBook()
            val map = list.associate { ch ->
                ch.url to ch.getDisplayTitle(
                    replaceRules = rules,
                    useReplace = useReplace && book.getUseReplaceRule(),
                    chineseConvert = chineseConvert,
                    replaceBook = replaceBook,
                )
            }
            list to map
        }
        val cached = withContext(Dispatchers.IO) { BookHelp.getChapterFiles(book).toHashSet() }
        value = TocData(chs, titles, cached)
    }

    val bookmarks by produceState<List<Bookmark>>(emptyList(), book.name, book.author, searchKey) {
        value = withContext(Dispatchers.IO) {
            if (searchKey.isBlank()) {
                appDb.bookmarkDao.getByBook(book.name, book.author)
            } else {
                appDb.bookmarkDao.search(book.name, book.author, searchKey)
            }
        }
    }

    LaunchedEffect(tocData.chapters, durIndex, searchKey) {
        if (searchKey.isNotBlank()) return@LaunchedEffect
        val pos = tocData.chapters.indexOfFirst { it.index >= durIndex }
        if (pos >= 0) chapterListState.scrollToItem(pos)
    }

    fun openChapter(index: Int, chapterPos: Int) {
        val chapterChanged = index != durIndex
        if (isVideo) {
            val volumes = tocData.chapters.filter { it.isVolume }
            var chapterInVolumeIndex = 0
            var durVolumeIndex = 0
            if (volumes.isNotEmpty()) {
                for ((vi, volume) in volumes.reversed().withIndex()) {
                    if (volume.index < index) {
                        chapterInVolumeIndex = index - volume.index - 1
                        durVolumeIndex = volumes.size - vi - 1
                        break
                    } else if (volume.index == index) {
                        chapterInVolumeIndex = 0
                        durVolumeIndex = volumes.size - vi - 1
                        break
                    }
                }
            } else {
                chapterInVolumeIndex = index
            }
            onOpenChapter(index, chapterPos, chapterChanged, durVolumeIndex, chapterInVolumeIndex)
        } else {
            onOpenChapter(index, chapterPos, chapterChanged, 0, 0)
        }
    }

    Column(Modifier.fillMaxSize().background(pageBg)) {
        // ── 顶栏 ──
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                    tint = primaryText,
                )
            }
            if (searchActive) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
                BasicTextField(
                    value = searchKey,
                    onValueChange = { searchKey = it },
                    singleLine = true,
                    textStyle = TextStyle(primaryText, 16.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (searchKey.isEmpty()) {
                                BasicText(
                                    stringResource(R.string.search),
                                    style = TextStyle(secondaryText, 16.sp),
                                )
                            }
                            inner()
                        }
                    },
                )
                if (searchKey.isNotEmpty()) {
                    IconButton(onClick = { searchKey = "" }) {
                        Icon(Icons.Default.Close, stringResource(R.string.clear), tint = secondaryText)
                    }
                }
            } else {
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TocTab(stringResource(R.string.chapter_list), tab == 0, primaryText, accent) {
                        if (tab != 0) { tab = 0; searchKey = "" }
                    }
                    Spacer(Modifier.width(24.dp))
                    TocTab(stringResource(R.string.bookmark), tab == 1, primaryText, accent) {
                        if (tab != 1) { tab = 1; searchKey = "" }
                    }
                }
            }
            IconButton(onClick = { searchActive = !searchActive; if (!searchActive) searchKey = "" }) {
                Icon(painterResource(R.drawable.ic_search), stringResource(R.string.search), tint = primaryText)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(painterResource(R.drawable.ic_more_vert), "more", tint = primaryText)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (tab == 0) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.use_replace)) },
                            trailingIcon = { if (useReplace) Icon(painterResource(R.drawable.ic_check), null) },
                            onClick = { useReplace = !useReplace; AppConfig.tocUiUseReplace = useReplace },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.load_word_count)) },
                            trailingIcon = { if (showWordCount) Icon(painterResource(R.drawable.ic_check), null) },
                            onClick = { showWordCount = !showWordCount; AppConfig.tocCountWords = showWordCount },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.reverse_toc)) },
                            onClick = { menuOpen = false; onReverseToc() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.txt_toc_rule)) },
                            onClick = {
                                menuOpen = false
                                (ctx as? AppCompatActivity)
                                    ?.showDialogFragment(TxtTocRuleDialog(book.tocUrl))
                            },
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export)) },
                            onClick = { menuOpen = false; onExportBookmark() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_md)) },
                            onClick = { menuOpen = false; onExportBookmarkMd() },
                        )
                    }
                }
            }
        }

        // ── 列表 ──
        Box(Modifier.weight(1f)) {
            if (tab == 0) {
                LazyColumn(state = chapterListState, modifier = Modifier.fillMaxSize()) {
                    items(tocData.chapters, key = { it.url + it.index }) { ch ->
                        val isDur = ch.index == durIndex
                        val cached = isLocal || ch.isVolume || tocData.cache.contains(ch.getFileName())
                        val bg = if (ch.isVolume) volumeBg else Color.Transparent
                        val titleColor = if (isDur) accent else primaryText
                        val tag = ch.tag
                        val wc = ch.wordCount
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(bg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { openChapter(ch.index, 0) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (ch.isVip && !ch.isPay) {
                                Icon(
                                    painterResource(R.drawable.ic_lock_outline),
                                    null,
                                    tint = secondaryText,
                                    modifier = Modifier.size(24.dp).padding(end = 8.dp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                BasicText(
                                    tocData.titles[ch.url] ?: ch.title,
                                    style = TextStyle(
                                        titleColor, 15.sp,
                                        fontWeight = if (isDur) FontWeight.Medium else FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!tag.isNullOrEmpty() || (showWordCount && !wc.isNullOrEmpty() && !ch.isVolume)) {
                                    Spacer(Modifier.height(4.dp))
                                    Row {
                                        if (!tag.isNullOrEmpty()) {
                                            BasicText(tag, style = TextStyle(secondaryText, 12.sp), maxLines = 1)
                                        }
                                        if (showWordCount && !wc.isNullOrEmpty() && !ch.isVolume) {
                                            if (!tag.isNullOrEmpty()) Spacer(Modifier.width(8.dp))
                                            BasicText(wc, style = TextStyle(secondaryText, 12.sp), maxLines = 1)
                                        }
                                    }
                                }
                            }
                            if (isDur) {
                                Icon(
                                    painterResource(R.drawable.ic_check), null, tint = accent,
                                    modifier = Modifier.size(24.dp).padding(4.dp),
                                )
                            } else if (!cached) {
                                Icon(
                                    painterResource(R.drawable.ic_outline_cloud_24), null, tint = secondaryText,
                                    modifier = Modifier.size(24.dp).padding(4.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(state = bookmarkListState, modifier = Modifier.fillMaxSize()) {
                    items(bookmarks, key = { it.time }) { bm ->
                        val pos = bookmarks.indexOf(bm)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { openChapter(bm.chapterIndex, bm.chapterPos) },
                                    onLongClick = {
                                        (ctx as? AppCompatActivity)
                                            ?.showDialogFragment(BookmarkDialog(bm, pos))
                                    },
                                )
                                .padding(12.dp),
                        ) {
                            BasicText(bm.chapterName, style = TextStyle(primaryText, 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (bm.bookText.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                BasicText(bm.bookText, style = TextStyle(secondaryText, 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (bm.content.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                BasicText(bm.content, style = TextStyle(accent, 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // ── 底栏 ──
        Row(
            Modifier
                .fillMaxWidth()
                .background(primaryText.copy(alpha = 0.04f))
                .navigationBarsPadding()
                .padding(horizontal = 10.dp)
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                "$durTitle(${durIndex + 1}/$total)",
                style = TextStyle(primaryText, 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (tab == 0) {
                            val pos = tocData.chapters.indexOfFirst { it.index >= durIndex }
                            if (pos >= 0) scope.launch { chapterListState.scrollToItem(pos) }
                        }
                    }
                    .padding(horizontal = 10.dp),
            )
            IconButton(onClick = {
                scope.launch {
                    if (tab == 0) chapterListState.scrollToItem(0)
                    else bookmarkListState.scrollToItem(0)
                }
            }, modifier = Modifier.size(36.dp)) {
                Icon(painterResource(R.drawable.ic_arrow_drop_up), stringResource(R.string.go_to_top), tint = primaryText)
            }
            IconButton(onClick = {
                scope.launch {
                    if (tab == 0) {
                        val last = tocData.chapters.lastIndex
                        if (last >= 0) chapterListState.scrollToItem(last)
                    } else {
                        val last = bookmarks.lastIndex
                        if (last >= 0) bookmarkListState.scrollToItem(last)
                    }
                }
            }, modifier = Modifier.size(36.dp)) {
                Icon(painterResource(R.drawable.ic_arrow_drop_down), stringResource(R.string.go_to_bottom), tint = primaryText)
            }
        }
    }
}

@Composable
private fun TocTab(text: String, selected: Boolean, contentColor: Color, accent: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        BasicText(
            text,
            style = TextStyle(if (selected) accent else contentColor, 15.sp, fontWeight = FontWeight.Medium),
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .width(20.dp)
                .height(2.dp)
                .background(if (selected) accent else Color.Transparent)
        )
    }
}
