package wardhani.galuh.project_griyarias.client

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import wardhani.galuh.project_griyarias.data.Reservasi
import wardhani.galuh.project_griyarias.databinding.ItemRiwayatReservasiBinding
import wardhani.galuh.project_griyarias.util.QrCodeHelper

class RiwayatReservasiAdapter(
    private var listReservasi: List<Reservasi>
) : RecyclerView.Adapter<RiwayatReservasiAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemRiwayatReservasiBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val btnBeriUlasan: Button = Button(binding.root.context).apply {
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 16
            }
        }

        init {
            val parentLayout = binding.btnUnduhQrClient.parent as? ViewGroup
            parentLayout?.addView(btnBeriUlasan)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRiwayatReservasiBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listReservasi[position]
        with(holder.binding) {
            tvPaketLayanan.text = item.paketLayanan?.ifBlank { "Paket Tidak Diketahui" }
                ?: "Paket Tidak Diketahui"
            tvNamaClient.text = "Pemesan: ${item.namaClient ?: "-"}"
            tvNomorHp.text = "No HP: ${item.nomorHp ?: "-"}"

            val jamText = if (!item.jamMulai.isNullOrBlank()) " (${item.jamMulai} WIB)" else ""
            tvTanggalAcara.text = "Tanggal: ${item.tanggalAcara ?: "-"}$jamText"
            tvLokasi.text = "Lokasi: ${item.lokasi ?: "-"}"

            val sesiText = if (!item.sesiWaktu.isNullOrBlank()) "Sesi: ${item.sesiWaktu}\n" else ""
            val catatanText = if (!item.catatan.isNullOrBlank()) item.catatan else "Tidak ada catatan"
            tvCatatan.text = "${sesiText}Catatan: $catatanText"

            val status = item.statusReservasi ?: "Pending"
            tvStatusReservasi.text = status

            when (status.lowercase()) {
                "diterima", "disetujui", "lunas", "selesai", "success" ->
                    tvStatusReservasi.setBackgroundColor(Color.parseColor("#4CAF50"))
                "ditolak", "failed" ->
                    tvStatusReservasi.setBackgroundColor(Color.parseColor("#F44336"))
                else ->
                    tvStatusReservasi.setBackgroundColor(Color.parseColor("#FF9800"))
            }

            if (item.qrGenerated && !item.qrPayload.isNullOrBlank()) {
                tvInfoQrClient.visibility = View.GONE
                btnUnduhQrClient.visibility = View.VISIBLE
                btnUnduhQrClient.setOnClickListener {
                    tampilkanDialogQr(holder.itemView.context, item)
                }
            } else {
                tvInfoQrClient.visibility = View.VISIBLE
                btnUnduhQrClient.visibility = View.GONE
            }

            // Tombol Ulasan muncul setelah klien melakukan pembayaran
            if (item.isSudahBayar()) {
                holder.btnBeriUlasan.visibility = View.VISIBLE
                if (item.sudahDiulas) {
                    holder.btnBeriUlasan.text = "★ Sudah Diulas (${item.ratingUlasan}/5) • Edit Ulasan"
                    holder.btnBeriUlasan.backgroundTintList =
                        ColorStateList.valueOf(Color.parseColor("#2E7D32"))
                } else {
                    holder.btnBeriUlasan.text = "★ Beri Ulasan & Foto (Kamera / OpenCV)"
                    holder.btnBeriUlasan.backgroundTintList =
                        ColorStateList.valueOf(Color.parseColor("#C59B27"))
                }

                holder.btnBeriUlasan.setOnClickListener {
                    val context = holder.itemView.context
                    val intent = Intent(context, UlasanReservasiActivity::class.java).apply {
                        putExtra("EXTRA_DOC_ID", item.documentId)
                        putExtra("EXTRA_PAKET_LAYANAN", item.paketLayanan ?: "Layanan Rias")
                        putExtra("EXTRA_TANGGAL_ACARA", item.tanggalAcara ?: "-")
                        putExtra("EXTRA_NAMA_CLIENT", item.namaClient ?: "Client")
                        putExtra("EXTRA_RATING", item.ratingUlasan)
                        putExtra("EXTRA_KOMENTAR", item.komentarUlasan ?: "")
                        putExtra("EXTRA_FOTO_URL", item.fotoUlasanUrl ?: "")
                    }
                    context.startActivity(intent)
                }
            } else {
                holder.btnBeriUlasan.visibility = View.GONE
            }
        }
    }

    private fun tampilkanDialogQr(context: Context, item: Reservasi) {
        val payload = QrCodeHelper.buildPayloadFromReservasi(item)
        val qrBitmap = QrCodeHelper.generateQrBitmap(payload, 720)
        if (qrBitmap == null) {
            Toast.makeText(context, "Gagal memuat gambar QR Code", Toast.LENGTH_SHORT).show()
            return
        }

        val kode = item.kodeReservasi?.ifBlank { null }
            ?: "RSV-${item.documentId.take(6).uppercase()}"

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 36, 48, 16)
        }

        val tvKode = TextView(context).apply {
            text = "Kode: $kode\n${item.paketLayanan ?: ""}"
            gravity = Gravity.CENTER
            textSize = 15f
            setTextColor(Color.BLACK)
        }

        val imageView = ImageView(context).apply {
            setImageBitmap(qrBitmap)
            layoutParams = LinearLayout.LayoutParams(620, 620).apply {
                topMargin = 24
                bottomMargin = 16
            }
        }

        container.addView(tvKode)
        container.addView(imageView)

        AlertDialog.Builder(context)
            .setTitle("QR Code Reservasi")
            .setView(container)
            .setPositiveButton("Unduh QR Code") { _, _ ->
                val saved = QrCodeHelper.saveBitmapToGallery(context, qrBitmap, "QR_$kode")
                Toast.makeText(
                    context,
                    if (saved) "QR Code berhasil diunduh ke Galeri (Pictures/GriyaRias)"
                    else "Gagal mengunduh QR Code",
                    Toast.LENGTH_LONG
                ).show()
            }
            .setNeutralButton("Scan QR") { _, _ ->
                context.startActivity(Intent(context, ScanQrReservasiActivity::class.java))
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    override fun getItemCount(): Int = listReservasi.size

    fun updateData(newList: List<Reservasi>) {
        listReservasi = newList
        notifyDataSetChanged()
    }
}