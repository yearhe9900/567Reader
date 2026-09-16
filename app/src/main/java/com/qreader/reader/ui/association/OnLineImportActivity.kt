package com.qreader.reader.ui.association

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import com.qreader.reader.R
import com.qreader.reader.base.ComposeVMBaseActivity
import com.qreader.reader.lib.dialogs.alert
import com.qreader.reader.utils.showDialogFragment

/**
 * 网络一键导入
 * 格式: legado://import/{path}?src={url}
 */
class OnLineImportActivity : ComposeVMBaseActivity<OnLineImportViewModel>() {

    override val viewModel by viewModels<OnLineImportViewModel>()

    @Composable
    override fun Content() {}

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        viewModel.successLive.observe(this) {
            when (it.first) {
                "bookSource" -> showDialogFragment(
                    ImportBookSourceDialog(it.second, true)
                )
                "replaceRule" -> showDialogFragment(
                    ImportReplaceRuleDialog(it.second, true)
                )
                "httpTts" -> showDialogFragment(
                    ImportHttpTtsDialog(it.second, true)
                )
                "theme" -> showDialogFragment(
                    ImportThemeDialog(it.second, true)
                )
                "txtRule" -> showDialogFragment(
                    ImportTxtTocRuleDialog(it.second, true)
                )
                "dictRule" -> showDialogFragment(
                    ImportDictRuleDialog(it.second, true)
                )
            }
        }
        viewModel.errorLive.observe(this) {
            finallyDialog(getString(R.string.error), it)
        }
        intent.data?.let {
            val url = it.getQueryParameter("src")
            if (url.isNullOrEmpty()) {
                finish()
                return
            }
            when (it.path) {
                "/bookSource" -> showDialogFragment(
                    ImportBookSourceDialog(url, true)
                )

                "/replaceRule" -> showDialogFragment(
                    ImportReplaceRuleDialog(url, true)
                )

                "/textTocRule" -> showDialogFragment(
                    ImportTxtTocRuleDialog(url, true)
                )

                "/httpTTS" -> showDialogFragment(
                    ImportHttpTtsDialog(url, true)
                )

                "/dictRule" -> showDialogFragment(
                    ImportDictRuleDialog(url, true)
                )

                "/theme" -> showDialogFragment(
                    ImportThemeDialog(url, true)
                )

                "/readConfig" -> viewModel.getBytes(url) { bytes ->
                    viewModel.importReadConfig(bytes, this::finallyDialog)
                }

                "/addToBookshelf" -> showDialogFragment(
                    AddToBookshelfDialog(url, true)
                )

                "/importonline" -> when (it.host) {
                    "booksource" -> showDialogFragment(
                        ImportBookSourceDialog(url, true)
                    )
                    "replace" -> showDialogFragment(
                        ImportReplaceRuleDialog(url, true)
                    )
                    else -> {
                        viewModel.determineType(url, this::finallyDialog)
                    }
                }
                else -> viewModel.determineType(url, this::finallyDialog)
            }
        }
    }

    private fun finallyDialog(title: String, msg: String) {
        alert(title, msg) {
            okButton()
            onDismiss {
                finish()
            }
        }
    }

}
