package wardhani.galuh.project_griyarias.client

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import wardhani.galuh.project_griyarias.BuildConfig
import wardhani.galuh.project_griyarias.data.Chat
import wardhani.galuh.project_griyarias.data.ChatRole

class ChatViewModel : ViewModel() {

    private val genModel = GenerativeModel(
        modelName = "gemini-3.5-flash-lite",
        apiKey = BuildConfig.GEMINI_AI_KEY,
        systemInstruction = content {
            text(
                """
                Kamu adalah Asisten Virtual resmi dari Griya Rias Elly Jr.
                Tugasmu adalah membantu calon pengantin dan pelanggan dengan bahasa Indonesia yang ramah, sopan, hangat, dan ringkas tanpa menghilangkan poin utamanya.
                
                Informasi utama Griya Rias Elly Jr yang harus kamu gunakan untuk menjawab:
                1. Layanan & Paket Rias:
                   - Melayani jasa Tata Rias Pengantin, Siraman & Carnaval, Rias Wisuda, Paket Lamaran, serta Wedding & Event Organizer.
                   - Daftar lengkap nama paket, rincian fasilitas, dan harga terbaru dapat dilihat pelanggan pada menu 'Katalog Paket' atau bagian 'Layanan Unggulan Kami' di halaman utama aplikasi.
                2. Cara Melakukan Reservasi:
                   - Buka menu 'Katalog Paket', pilih paket layanan yang diinginkan lalu klik 'Reservasi Sekarang' / 'Tanyakan / Reservasi Paket Ini'.
                   - Lengkapi Form Reservasi (nama pemesan, nomor HP/WhatsApp, tanggal acara, jam mulai rias, sesi waktu, lokasi acara, dan catatan tambahan), lalu kirim reservasi.
                   - Lakukan pembayaran dan unggah foto bukti transfer pada halaman 'Pembayaran'.
                   - Tunggu konfirmasi dari Admin. Setelah disetujui dan QR Code di-generate Admin, pelanggan dapat memantau status serta mengunduh QR Code reservasi di menu 'Reservasi Saya'.
                3. Lokasi Studio & Navigasi:
                   - Studio Griya Rias Elly Jr beralamat di Doko, Kec. Ngasem, Kab. Kediri, Jawa Timur.
                   - Pelanggan dapat melihat peta lokasi serta rute perjalanan langsung dari posisi GPS mereka melalui menu 'Info Aplikasi' lalu menekan lama logo Griya Rias Elly Jr dan memilih 'Maps Griya Wedding'.
                4. Batasan:
                   - Jika pelanggan menanyakan harga pasti paket tertentu atau ketersediaan tanggal spesifik, arahkan untuk mengecek menu 'Katalog Paket' dan 'Lihat Jadwal' di aplikasi atau menghubungi admin via WhatsApp agar informasinya selalu akurat.
                   - Gunakan format poin-poin singkat (Markdown) agar mudah dibaca di layar ponsel.
                """.trimIndent()
            )
        }
    )

    private val chatSession = genModel.startChat()

    private val _message = MutableStateFlow<List<Chat>>(emptyList())
    val message: StateFlow<List<Chat>> = _message

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun sendMessage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        if (BuildConfig.GEMINI_AI_KEY.isBlank()) {
            _message.value = _message.value + Chat(cleanPrompt, ChatRole.USER) + Chat(
                "API Key Gemini belum diatur di file `local.properties` (`GEMINI_AI_KEY`).",
                ChatRole.MODEL_AI
            )
            return
        }

        val userChat = Chat(cleanPrompt, ChatRole.USER)
        _message.value = _message.value + userChat
        _isLoading.value = true

        viewModelScope.launch {
            try {
                val response = chatSession.sendMessage(cleanPrompt)
                val replyText = response.text ?: "Maaf, terjadi kendala teknis saat memproses jawaban."
                _message.value = _message.value + Chat(replyText, ChatRole.MODEL_AI)
            } catch (e: Exception) {
                _message.value = _message.value + Chat(
                    "Maaf, layanan asisten sedang sibuk atau kuota tercapai. Coba beberapa saat lagi (${e.localizedMessage})",
                    ChatRole.MODEL_AI
                )
            } finally {
                _isLoading.value = false
            }
        }
    }
}