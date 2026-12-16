package wardhani.galuh.project_griyarias.admin

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import wardhani.galuh.project_griyarias.data.GaleriModel
import wardhani.galuh.project_griyarias.databinding.ItemGaleriAdminBinding

class AdminGaleriAdapter(
    private var items: List<GaleriModel>,
    private val onEditClick: (GaleriModel) -> Unit,
    private val onHapusClick: (GaleriModel) -> Unit
) : RecyclerView.Adapter<AdminGaleriAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemGaleriAdminBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemGaleriAdminBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        Glide.with(holder.itemView.context)
            .load(item.imageUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .centerCrop()
            .into(holder.binding.ivFotoItem)

        holder.binding.btnEditFoto.setOnClickListener { onEditClick(item) }
        holder.binding.btnHapusFoto.setOnClickListener { onHapusClick(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<GaleriModel>) {
        items = newItems
        notifyDataSetChanged()
    }
}