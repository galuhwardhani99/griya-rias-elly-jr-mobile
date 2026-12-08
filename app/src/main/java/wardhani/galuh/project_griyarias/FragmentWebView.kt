package wardhani.galuh.project_griyarias

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.fragment.app.Fragment
import wardhani.galuh.project_griyarias.databinding.FragmentWebviewBinding

class FragmentWebView : Fragment() {

    lateinit var b: FragmentWebviewBinding

    companion object {
        var url: String = ""
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        b = FragmentWebviewBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onStart() {
        super.onStart()
        setupWebSettings()
        if (url.isNotEmpty()) {
            b.webV.loadUrl(url)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebSettings() {
        val wbSet: WebSettings = b.webV.settings
        wbSet.javaScriptEnabled = true
        wbSet.domStorageEnabled = true
        wbSet.useWideViewPort = true
        wbSet.loadWithOverviewMode = true
        wbSet.displayZoomControls = false
        wbSet.cacheMode = WebSettings.LOAD_DEFAULT
        wbSet.loadsImagesAutomatically = true

        b.webV.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val targetUrl = request?.url?.toString() ?: return false
                return !(targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))
            }
        }
    }
}