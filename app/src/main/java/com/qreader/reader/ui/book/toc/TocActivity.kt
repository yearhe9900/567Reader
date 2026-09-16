package com.qreader.reader.ui.book.toc

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import com.qreader.reader.base.ComposeVMBaseActivity
import com.qreader.reader.data.entities.Book
import com.qreader.reader.model.ReadBook
import com.qreader.reader.ui.file.HandleFileContract
import com.qreader.reader.ui.widget.dialog.WaitDialog

/**
 * 独立目录页（书籍详情 / 漫画 / 听书入口）。
 *
 * UI 见 [TocScreen]；点章节 / 书签后 setResult 回传，由 [TocActivityResult] 解析。
 */
class TocActivity : ComposeVMBaseActivity<TocViewModel>(),
    com.qreader.reader.ui.book.toc.rule.TxtTocRuleDialog.CallBack {

    override val viewModel by viewModels<TocViewModel>()
    private val waitDialog by lazy { WaitDialog(this) }

    private val exportDir = registerForActivityResult(HandleFileContract()) {
        it.uri?.let { uri ->
            when (it.requestCode) {
                1 -> viewModel.saveBookmark(uri)
                2 -> viewModel.saveBookmarkMd(uri)
            }
        }
    }

    @Composable
    override fun Content() {
        val book by viewModel.bookData.observeAsState()
        TocScreen(
            book = book,
            onBack = { finish() },
            onOpenChapter = { index, chapterPos, chapterChanged, durVolumeIndex, chapterInVolumeIndex ->
                setResult(Activity.RESULT_OK, Intent().apply {
                    putExtra("index", index)
                    putExtra("chapterPos", chapterPos)
                    putExtra("chapterChanged", chapterChanged)
                    putExtra("durVolumeIndex", durVolumeIndex)
                    putExtra("chapterInVolumeIndex", chapterInVolumeIndex)
                })
                finish()
            },
            onReverseToc = {
                viewModel.reverseToc {
                    setResult(Activity.RESULT_OK, Intent().apply {
                        putExtra("index", it.durChapterIndex)
                        putExtra("chapterPos", 0)
                    })
                    // 列表由 produceState 在 bookUrl/key 不变时不会自动刷新；
                    // 反转后章节 index 变了，这里直接重进更稳
                    recreate()
                }
            },
            onReloadToc = { book -> upBookAndToc(book) },
            onExportBookmark = { exportDir.launch { requestCode = 1 } },
            onExportBookmarkMd = { exportDir.launch { requestCode = 2 } },
        )
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        intent.getStringExtra("bookUrl")?.let {
            viewModel.initBook(it)
        }
    }

    private fun upBookAndToc(book: Book) {
        waitDialog.show()
        viewModel.upBookTocRule(book) {
            waitDialog.dismiss()
            if (ReadBook.book == book) {
                if (it == null) {
                    ReadBook.upMsg(null)
                } else {
                    ReadBook.upMsg("LoadTocError:${it.localizedMessage}")
                }
            }
        }
    }

    override fun onTocRegexDialogResult(tocRegex: String) {
        viewModel.bookData.value?.let { book ->
            book.tocUrl = tocRegex
            upBookAndToc(book)
        }
    }
}
