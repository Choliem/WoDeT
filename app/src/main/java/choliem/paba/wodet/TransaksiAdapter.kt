package choliem.paba.wodet

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import choliem.paba.wodet.databinding.ItemTransaksiBinding

class TransaksiAdapter(private val listTransaksi: ArrayList<Transaksi>) :
    RecyclerView.Adapter<TransaksiAdapter.ListViewHolder>() {

    private lateinit var onAksiCallback: OnAksiCallback

    interface OnAksiCallback {
        fun onEdit(data: Transaksi)
        fun onHapus(data: Transaksi)
    }

    fun setOnAksiCallback(onAksiCallback: OnAksiCallback) {
        this.onAksiCallback = onAksiCallback
    }

    @SuppressLint("NotifyDataSetChanged")
    fun gantiData(dataBaru: List<Transaksi>) {
        listTransaksi.clear()
        listTransaksi.addAll(dataBaru)
        notifyDataSetChanged()
    }

    class ListViewHolder(val binding: ItemTransaksiBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListViewHolder {
        val binding = ItemTransaksiBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ListViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ListViewHolder, position: Int) {
        val transaksi = listTransaksi[position]
        holder.binding.tvKategori.text = transaksi.kategori
        holder.binding.tvTanggal.text = tanggalTampil(transaksi.tanggal)
        holder.binding.tvCatatan.text = transaksi.catatan.ifEmpty { "-" }

        if (transaksi.jenis == Jenis.INCOME) {
            holder.binding.tvJumlah.text = "+ ${rupiah(transaksi.jumlah)}"
            holder.binding.tvJumlah.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            holder.binding.tvJumlah.text = "- ${rupiah(transaksi.jumlah)}"
            holder.binding.tvJumlah.setTextColor(Color.parseColor("#C62828"))
        }

        holder.binding.btnEditTransaksi.setOnClickListener {
            if (::onAksiCallback.isInitialized) onAksiCallback.onEdit(transaksi)
        }

        holder.binding.btnHapusTransaksi.setOnClickListener {
            if (::onAksiCallback.isInitialized) onAksiCallback.onHapus(transaksi)
        }
    }

    override fun getItemCount(): Int {
        return listTransaksi.size
    }
}