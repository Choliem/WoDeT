package choliem.paba.wodet

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import choliem.paba.wodet.databinding.ActivityKategoriBinding

class KategoriActivity : AppCompatActivity() {
    private lateinit var binding: ActivityKategoriBinding
    private lateinit var penyimpanan: Penyimpanan
    private lateinit var adapterKategori: KategoriAdapter
    private var _arKategori = ArrayList<Kategori>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityKategoriBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        penyimpanan = Penyimpanan(this)
        _arKategori = penyimpanan.ambilKategori()
        tampilkanData()

        binding.btnTambahKategori.setOnClickListener {
            formKategori(-1)
        }
    }

    private fun tampilkanData() {
        binding.rvKategori.layoutManager = LinearLayoutManager(this)
        adapterKategori = KategoriAdapter(_arKategori)
        adapterKategori.setOnAksiCallback(object : KategoriAdapter.OnAksiCallback {
            override fun onEdit(pos: Int) {
                formKategori(pos)
            }

            override fun onHapus(pos: Int) {
                hapusKategori(pos)
            }
        })
        binding.rvKategori.adapter = adapterKategori
    }

    private fun formKategori(pos: Int) {
        val lama = if (pos >= 0) _arKategori[pos] else null

        val etNama = EditText(this).apply {
            hint = "Nama kategori"
            setText(lama?.nama ?: "")
        }
        val rbIncome = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Pemasukan"
        }
        val rbExpense = RadioButton(this).apply {
            id = View.generateViewId()
            text = "Pengeluaran"
        }
        val rgJenis = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            addView(rbIncome)
            addView(rbExpense)
        }
        if (lama?.jenis == Jenis.EXPENSE) rbExpense.isChecked = true else rbIncome.isChecked = true

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 20, 50, 0)
            addView(etNama)
            addView(rgJenis)
        }

        AlertDialog.Builder(this)
            .setTitle(if (lama == null) "Tambah Kategori" else "Ubah Kategori")
            .setView(layout)
            .setPositiveButton("Simpan") { _, _ ->
                val nama = etNama.text.toString().trim()
                val jenis = if (rbIncome.isChecked) Jenis.INCOME else Jenis.EXPENSE

                if (nama.isEmpty()) {
                    Toast.makeText(this, "Nama kategori wajib diisi", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val kembar = _arKategori.any {
                    it.nama.equals(nama, ignoreCase = true) && it.jenis == jenis && it !== lama
                }
                if (kembar) {
                    Toast.makeText(this, "Kategori $nama sudah ada", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (lama == null) {
                    val kategoriBaru = Kategori(System.currentTimeMillis(), nama, jenis)
                    _arKategori.add(kategoriBaru)
                    adapterKategori.notifyItemInserted(_arKategori.size - 1)
                    CloudSync.simpanKategori(kategoriBaru)
                } else {
                    val semuaTransaksi = penyimpanan.ambilTransaksi()
                    val dipakai = semuaTransaksi.any { it.kategori == lama.nama && it.jenis == lama.jenis }
                    if (dipakai && jenis != lama.jenis) {
                        Toast.makeText(
                            this,
                            "Kategori sudah dipakai transaksi, jenisnya tidak bisa diubah",
                            Toast.LENGTH_LONG
                        ).show()
                        return@setPositiveButton
                    }
                    val berubah = ArrayList<Transaksi>()
                    for (t in semuaTransaksi) {
                        if (t.kategori == lama.nama && t.jenis == lama.jenis) {
                            t.kategori = nama
                            t.synced = false
                            berubah.add(t)
                        }
                    }
                    penyimpanan.simpanTransaksi(semuaTransaksi)
                    for (t in berubah) CloudSync.uploadTransaksi(this, t)

                    lama.nama = nama
                    lama.jenis = jenis
                    adapterKategori.notifyItemChanged(pos)
                    CloudSync.simpanKategori(lama)
                }
                penyimpanan.simpanKategori(_arKategori)
                Toast.makeText(this, "Kategori tersimpan", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun hapusKategori(pos: Int) {
        val item = _arKategori[pos]
        val dipakai = penyimpanan.ambilTransaksi().any {
            it.kategori == item.nama && it.jenis == item.jenis
        }
        if (dipakai) {
            Toast.makeText(
                this,
                "${item.nama} masih dipakai transaksi, tidak bisa dihapus",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Hapus Kategori")
            .setMessage("Yakin hapus kategori ${item.nama}?")
            .setPositiveButton("Hapus") { _, _ ->
                _arKategori.removeAt(pos)
                adapterKategori.notifyItemRemoved(pos)
                adapterKategori.notifyItemRangeChanged(pos, _arKategori.size - pos)
                penyimpanan.simpanKategori(_arKategori)
                CloudSync.hapusKategori(item.id)
                Toast.makeText(this, "${item.nama} dihapus", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}