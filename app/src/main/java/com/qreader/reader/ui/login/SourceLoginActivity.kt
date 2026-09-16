package com.qreader.reader.ui.login

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.FrameLayout
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.qreader.reader.R
import com.qreader.reader.base.ComposeVMBaseActivity
import com.qreader.reader.data.entities.BaseSource
import com.qreader.reader.utils.showDialogFragment

class SourceLoginActivity : ComposeVMBaseActivity<SourceLoginViewModel>() {

    override val viewModel by viewModels<SourceLoginViewModel>()

    private val fragmentHost by lazy {
        FrameLayout(this).apply { id = R.id.sourceLoginFragmentHost }
    }

    @Composable
    override fun Content() {
        AndroidView(
            factory = { fragmentHost },
            modifier = Modifier.fillMaxSize(),
        )
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        viewModel.initData(intent, success = { source ->
            initView(source)
        }, error = {
            finish()
        })
    }

    private fun initView(source: BaseSource) {
        if (source.loginUi.isNullOrEmpty()) {
            // Fragment 事务必须等 AndroidView 把宿主挂进视图树之后再提交
            Handler(Looper.getMainLooper()).post {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.sourceLoginFragmentHost, WebViewLoginFragment(), "webViewLogin")
                    .commit()
            }
        } else {
            showDialogFragment<SourceLoginDialog>()
        }
    }

}
