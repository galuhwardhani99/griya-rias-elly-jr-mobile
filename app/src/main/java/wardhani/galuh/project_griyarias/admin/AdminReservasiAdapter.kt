package wardhani.galuh.project_griyarias.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import wardhani.galuh.project_griyarias.data.Reservasi
import wardhani.galuh.project_griyarias.databinding.ItemAdminReservasiBinding

class AdminReservasiAdapter(
    private var listReservasi: List<Reservasi>,
    private val onStatusChanged: (String, String) -> Unit,
    private val onGenerateQrClick: (Reservasi) -> Unit
) : RecyclerView.Adapter<AdminReservasiAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAdminReservasiBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminReservasiBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listReservasi[position]

        with(holder.binding) {
            val kodeTampil = item.kodeReservasi?.ifBlank { null }
                ?: "RSV-${item.documentId.take(6).uppercase()}"
            tvKodeReservasi.text = kodeTampil

            tvBadgeQrAdmin.visibility = if (item.qrGenerated) View.VISIBLE else View.GONE

            val jamText = if (!item.jamMulai.isNullOrBlank()) " (${item.jamMulai} WIB)" else ""
            tvTanggalAcara.text = "Tanggal: ${item.tanggalAcara ?: "-"}$jamText"
            tvLokasi.text = "Lokasi: ${item.lokasi ?: "-"}"

            val detailParts = buildList {
                if (!item.paketLayanan.isNullOrBlank()) add("Paket: ${item.paketLayanan}")
                if (!item.namaClient.isNullOrBlank()) add("Pemesan: ${item.namaClient}")
                if (!item.nomorHp.isNullOrBlank()) add("HP: ${item.nomorHp}")
                if (!item.sesiWaktu.isNullOrBlank()) add("Sesi: ${item.sesiWaktu}")
                if (!item.catatan.isNullOrBlank()) add("Catatan: ${item.catatan}")
            }
            tvDetailAcara.text = if (detailParts.isNotEmpty()) detailParts.joinToString("\n") else "-"

            val status = item.statusReservasi ?: "Pending"
            tvStatus.text = "Status: $status"

            if (status.equals("Pending", ignoreCase = true) ||
                status.equals("Menunggu Konfirmasi Admin", ignoreCase = true)
            ) {
                layoutAksiAdmin.visibility = View.VISIBLE
            } else {
                layoutAksiAdmin.visibility = View.GONE
            }

            val urlBukti = item.buktiTransfer
            if (!urlBukti.isNullOrEmpty()) {
                imgBuktiTransferAdmin.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(urlBukti)
                    .into(imgBuktiTransferAdmin)
            } else {
                imgBuktiTransferAdmin.visibility = View.GONE
            }

            btnSetujui.setOnClickListener {
                if (item.documentId.isNotEmpty()) {
                    onStatusChanged(item.documentId, "Diterima")
                }
            }

            btnTolak.setOnClickListener {
                if (item.documentId.isNotEmpty()) {
                    onStatusChanged(item.documentId, "Ditolak")
                }
            }

            btnGenerateQrAdmin.text = if (item.qrGenerated) {
                "Edit & Generate Ulang QR Code"
            } else {
                "Generate QR Code"
            }

            btnGenerateQrAdmin.setOnClickListener {
                onGenerateQrClick(item)
            }
        }
    }

    override fun getItemCount(): Int = listReservasi.size

    fun updateData(newList: List<Reservasi>) {
        listReservasi = newList
        notifyDataSetChanged()
    }
}