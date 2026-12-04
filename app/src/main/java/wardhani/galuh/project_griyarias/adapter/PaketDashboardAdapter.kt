package wardhani.galuh.project_griyarias.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import wardhani.galuh.project_griyarias.data.Paket
import wardhani.galuh.project_griyarias.databinding.ItemPaketDashboardBinding
import java.util.Locale

class PaketDashboardAdapter(
    private var listPaket: List<Paket>,
    private val onReservasiClick: (Paket) -> Unit
) : RecyclerView.Adapter<PaketDashboardAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemPaketDashboardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPaketDashboardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val paket = listPaket[position]
        with(holder.binding) {
            tvKategoriPaketDash.text = paket.kategori.ifBlank { "LAYANAN RIAS" }
            tvNamaPaketDash.text = paket.namaPaket
            tvHargaPaketDash.text = String.format(
                Locale.forLanguageTag("id-ID"),
                "Rp %,d",
                paket.harga
            )
            tvDeskripsiPaketDash.text = if (!paket.deskripsi.isNullOrBlank()) {
                paket.deskripsi
            } else {
                "Paket layanan tata rias profesional dari Griya Rias Elly Jr."
            }

            btnPesanPaketDash.setOnClickListener {
                onReservasiClick(paket)
            }

            root.setOnClickListener {
                onReservasiClick(paket)
            }
        }
    }

    override fun getItemCount(): Int = listPaket.size

    fun updateData(newList: List<Paket>) {
        listPaket = newList
        notifyDataSetChanged()
    }
}