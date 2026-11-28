package choliem.paba.wodet

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import choliem.paba.wodet.databinding.ItemKategoriBinding

class KategoriAdapter(private val listKategori: ArrayList<Kategori>) :
    RecyclerView.Adapter<KategoriAdapter.ListViewHolder>() {

    private lateinit var onAksiCallback: OnAksiCallback

    interface OnAksiCallback {
        fun onEdit(pos: Int)
        fun onHapus(pos: Int)
    }

    fun setOnAksiCallback(onAksiCallback: OnAksiCallback) {
        this.onAksiCallback = onAksiCallback
    }

    class ListViewHolder(val binding: ItemKategoriBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListViewHolder {
        val binding = ItemKategoriBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ListViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ListViewHolder, position: Int) {
        val kategori = listKategori[position]
        holder.binding.tvNamaKategori.text = kategori.nama

        if (kategori.jenis == Jenis.INCOME) {
            holder.binding.tvJenisKategori.text = "Pemasukan"
            holder.binding.tvJenisKategori.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            holder.binding.tvJenisKategori.text = "Pengeluaran"
            holder.binding.tvJenisKategori.setTextColor(Color.parseColor("#C62828"))
        }

        holder.binding.btnEditKategori.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION && ::onAksiCallback.isInitialized) {
                onAksiCallback.onEdit(pos)
            }
        }

        holder.binding.btnHapusKategori.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION && ::onAksiCallback.isInitialized) {
                onAksiCallback.onHapus(pos)
            }
        }
    }

    override fun getItemCount(): Int {
        return listKategori.size
    }
}