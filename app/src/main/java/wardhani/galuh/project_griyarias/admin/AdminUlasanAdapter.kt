package wardhani.galuh.project_griyarias.admin

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import wardhani.galuh.project_griyarias.data.Ulasan
import wardhani.galuh.project_griyarias.databinding.ItemUlasanAdminBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminUlasanAdapter(
    private var listUlasan: List<Ulasan>,
    private val onDeleteClick: (Ulasan) -> Unit
) : RecyclerView.Adapter<AdminUlasanAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemUlasanAdminBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUlasanAdminBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listUlasan[position]
        with(holder.binding) {
            tvNamaClientUlasan.text = item.namaClient.ifBlank { "Client" }
            tvPaketUlasan.text = item.paketLayanan.ifBlank { "Layanan Rias" }
            ratingBarItemUlasan.rating = item.rating
            tvSkorRatingItem.text = String.format(Locale.US, "%.1f / 5.0", item.rating)
            tvKomentarItemUlasan.text = item.komentar.ifBlank { "-" }

            if (item.createdAt > 0L) {
                val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                tvTanggalUlasan.text = sdf.format(Date(item.createdAt))
            } else {
                tvTanggalUlasan.text = "-"
            }

            // Badge sumber kamera (OpenCV vs Kamera Biasa)
            val modeText = item.metodeKamera.trim()
            if (modeText.isEmpty() || modeText == "-") {
                tvMetodeKameraBadge.visibility = View.GONE
            } else {
                tvMetodeKameraBadge.visibility = View.VISIBLE
                tvMetodeKameraBadge.text = if (modeText.contains("OpenCV", ignoreCase = true)) {
                    "Kamera OpenCV"
                } else {
                    modeText
                }
                tvMetodeKameraBadge.setBackgroundColor(
                    if (modeText.contains("OpenCV", ignoreCase = true)) {
                        Color.parseColor("#00838F")
                    } else {
                        Color.parseColor("#5D4037")
                    }
                )
            }

            // Preview foto ulasan dari Supabase Storage
            if (item.fotoUrl.isNotBlank()) {
                ivFotoItemUlasan.visibility = View.VISIBLE
                tvHintKlikFoto.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(item.fotoUrl)
                    .centerCrop()
                    .into(ivFotoItemUlasan)

                ivFotoItemUlasan.setOnClickListener {
                    tampilkanDialogPreviewFoto(holder.itemView.context, item)
                }
            } else {
                ivFotoItemUlasan.visibility = View.GONE
                tvHintKlikFoto.visibility = View.GONE
            }

            btnHapusUlasanAdmin.setOnClickListener {
                onDeleteClick(item)
            }
        }
    }

    private fun tampilkanDialogPreviewFoto(context: Context, item: Ulasan) {
        val imageView = ImageView(context).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(24, 24, 24, 24)
        }
        Glide.with(context).load(item.fotoUrl).into(imageView)

        AlertDialog.Builder(context)
            .setTitle("Foto Ulasan • ${item.namaClient}")
            .setMessage("Metode: ${item.metodeKamera}")
            .setView(imageView)
            .setPositiveButton("Tutup", null)
            .show()
    }

    override fun getItemCount(): Int = listUlasan.size

    fun updateData(newList: List<Ulasan>) {
        listUlasan = newList
        notifyDataSetChanged()
    }
}