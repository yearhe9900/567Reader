package com.qreader.reader.ui.association

import android.os.Bundle
import androidx.compose.runtime.Composable
import com.qreader.reader.base.ComposeBaseActivity
import com.qreader.reader.constant.SourceType
import com.qreader.reader.utils.showDialogFragment

/**
 * 验证码
 */
class VerificationCodeActivity : ComposeBaseActivity() {

    @Composable
    override fun Content() {}

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        intent.getStringExtra("imageUrl")?.let {
            val sourceOrigin = intent.getStringExtra("sourceOrigin")
            val sourceName = intent.getStringExtra("sourceName")
            val sourceType = intent.getIntExtra("sourceType", SourceType.book)
            showDialogFragment(
                VerificationCodeDialog(it, sourceOrigin, sourceName, sourceType)
            )
        } ?: finish()
    }

}
