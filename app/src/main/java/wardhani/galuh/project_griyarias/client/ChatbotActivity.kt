package wardhani.galuh.project_griyarias.client

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.noties.markwon.Markwon
import kotlinx.coroutines.launch
import wardhani.galuh.project_griyarias.data.ChatRole
import wardhani.galuh.project_griyarias.databinding.ActivityChatbotBinding

class ChatbotActivity : AppCompatActivity() {

    private var _b: ActivityChatbotBinding? = null
    private val b get() = _b!!
    private lateinit var md: Markwon

    private val viewModel: ChatViewModel by viewModels {
        viewModelFactory {
            initializer { ChatViewModel() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _b = ActivityChatbotBinding.inflate(layoutInflater)
        setContentView(b.root)

        ViewCompat.setOnApplyWindowInsetsListener(b.mainChatbot) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomPadding = maxOf(systemBars.bottom, ime.bottom)

            view.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomPadding)
            insets
        }
        ViewCompat.requestApplyInsets(b.mainChatbot)

        setSupportActionBar(b.toolbarChatbot)
        b.toolbarChatbot.setNavigationOnClickListener { finish() }

        md = Markwon.create(this)

        b.edPertanyaan.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                b.scView.postDelayed({ b.scView.fullScroll(View.FOCUS_DOWN) }, 200)
            }
        }

        b.btnKirimPertanyaan.setOnClickListener {
            val pertanyaan = b.edPertanyaan.text.toString().trim()
            if (pertanyaan.isEmpty()) {
                Toast.makeText(this, "Masukkan pertanyaan terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            kirimDanTutupKeyboard(pertanyaan)
        }

        b.chipTanyaPaket.setOnClickListener {
            kirimDanTutupKeyboard("Paket rias dan layanan apa saja yang tersedia di Griya Rias Elly Jr?")
        }
        b.chipTanyaReservasi.setOnClickListener {
            kirimDanTutupKeyboard("Bagaimana cara melakukan reservasi paket rias di aplikasi ini?")
        }
        b.chipTanyaLokasi.setOnClickListener {
            kirimDanTutupKeyboard("Di mana lokasi studio Griya Rias Elly Jr dan bagaimana cara cek rutenya?")
        }

        lifecycleScope.launch {
            viewModel.message.collect { chatList ->
                val fullConversation = StringBuilder()
                chatList.forEach { chat ->
                    val sender = if (chat.role == ChatRole.USER) {
                        "**Anda:**"
                    } else {
                        "**Asisten Griya Rias:**"
                    }
                    fullConversation.append("$sender\n${chat.message}\n\n---\n\n")
                }
                md.setMarkdown(b.txResponse, fullConversation.toString())
                b.scView.post { b.scView.fullScroll(View.FOCUS_DOWN) }
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collect { loading ->
                b.pbChatLoading.visibility = if (loading) View.VISIBLE else View.GONE
                b.btnKirimPertanyaan.isEnabled = !loading
            }
        }
    }

    private fun kirimDanTutupKeyboard(teksPertanyaan: String) {
        viewModel.sendMessage(teksPertanyaan)
        b.edPertanyaan.setText("")
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val view = currentFocus ?: View(this)
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    override fun onDestroy() {
        super.onDestroy()
        _b = null
    }
}