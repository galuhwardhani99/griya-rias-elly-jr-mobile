package wardhani.galuh.project_griyarias.client

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import wardhani.galuh.project_griyarias.FragmentWebView
import wardhani.galuh.project_griyarias.R
import wardhani.galuh.project_griyarias.databinding.ActivityTentangBinding

class TentangActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var b: ActivityTentangBinding
    private val fragmentWebView = FragmentWebView()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTentangBinding.inflate(layoutInflater)
        setContentView(b.root)

        setSupportActionBar(b.toolbarTentang)
        b.toolbarTentang.setNavigationOnClickListener {
            if (b.frameLayoutWebView.isVisible) {
                b.frameLayoutWebView.visibility = View.GONE
            } else {
                finish()
            }
        }

        b.btnInstagram.setOnClickListener(this)
        b.btnTiktok.setOnClickListener(this)
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.btnInstagram -> openWebView("https://www.instagram.com/elly_rudiana")
            R.id.btnTiktok -> openWebView("https://www.tiktok.com/@elly_rudiana")
        }
    }

    private fun openWebView(url: String) {
        FragmentWebView.url = url
        b.frameLayoutWebView.visibility = View.GONE

        val ft = supportFragmentManager.beginTransaction()
        if (fragmentWebView.isAdded) {
            ft.remove(fragmentWebView).commitNow()
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.frameLayoutWebView, fragmentWebView)
            .commit()

        b.frameLayoutWebView.visibility = View.VISIBLE
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (b.frameLayoutWebView.isVisible) {
            if (fragmentWebView.b.webV.canGoBack()) {
                fragmentWebView.b.webV.goBack()
            } else {
                b.frameLayoutWebView.visibility = View.GONE
            }
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}