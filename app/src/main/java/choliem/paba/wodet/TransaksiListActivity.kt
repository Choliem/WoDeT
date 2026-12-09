package choliem.paba.wodet

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import choliem.paba.wodet.databinding.ActivityTransaksiListBinding
import kotlin.math.abs

class TransaksiListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTransaksiListBinding
    private lateinit var penyimpanan: Penyimpanan
    private lateinit var adapterTransaksi: TransaksiAdapter

    private var jenis = Jenis.SEMUA
    private val _arTampil = ArrayList<Transaksi>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityTransaksiListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        penyimpanan = Penyimpanan(this)
        jenis = intent.getStringExtra("jenis") ?: Jenis.SEMUA

        binding.tvJudul.text = when (jenis) {
            Jenis.INCOME -> "Pemasukan"
            Jenis.EXPENSE -> "Pengeluaran"
            else -> "Semua Transaksi"
        }

        if (jenis == Jenis.SEMUA) {
            binding.btnTambahTransaksi.visibility = View.GONE
        } else {
            binding.spFilter.visibility = View.GONE
        }

        binding.spFilter.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Semua", "Pemasukan", "Pengeluaran")
        )
        binding.spSort.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Terbaru", "Terlama", "Jumlah terbesar", "Jumlah terkecil")
        )

        val listenerSpinner = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                muatData()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.spFilter.onItemSelectedListener = listenerSpinner
        binding.spSort.onItemSelectedListener = listenerSpinner

        binding.etCari.doAfterTextChanged {
            muatData()
        }

        binding.btnTambahTransaksi.setOnClickListener {
            val intent = Intent(this, FormTransaksiActivity::class.java)
            intent.putExtra("jenis", jenis)
            startActivity(intent)
        }

        tampilkanData()
    }

    override fun onResume() {
        super.onResume()
        muatData()
    }

    private fun tampilkanData() {
        binding.rvTransaksi.layoutManager = LinearLayoutManager(this)
        adapterTransaksi = TransaksiAdapter(_arTampil)
        adapterTransaksi.setOnAksiCallback(object : TransaksiAdapter.OnAksiCallback {
            override fun onEdit(data: Transaksi) {
                val intent = Intent(this@TransaksiListActivity, FormTransaksiActivity::class.java).apply {
                    putExtra("jenis", data.jenis)
                    putExtra("idTransaksi", data.id)
                }
                startActivity(intent)
            }

            override fun onHapus(data: Transaksi) {
                hapusTransaksi(data)
            }

            override fun onSync(data: Transaksi) {
                CloudSync.uploadTransaksi(this@TransaksiListActivity, data) { berhasil ->
                    muatData()
                    val info = if (berhasil) "Tersinkron ke cloud" else "Sync gagal, cek internet / login"
                    Toast.makeText(this@TransaksiListActivity, info, Toast.LENGTH_SHORT).show()
                }
            }
        })
        binding.rvTransaksi.adapter = adapterTransaksi
    }

    private fun muatData() {
        if (!::adapterTransaksi.isInitialized) return

        var data: List<Transaksi> = penyimpanan.ambilTransaksi()

        data = when (jenis) {
            Jenis.INCOME -> data.filter { it.jenis == Jenis.INCOME }
            Jenis.EXPENSE -> data.filter { it.jenis == Jenis.EXPENSE }
            else -> when (binding.spFilter.selectedItemPosition) {
                1 -> data.filter { it.jenis == Jenis.INCOME }
                2 -> data.filter { it.jenis == Jenis.EXPENSE }
                else -> data
            }
        }

        val kataKunci = binding.etCari.text.toString().trim()
        if (kataKunci.isNotEmpty()) {
            data = data.filter {
                it.kategori.contains(kataKunci, ignoreCase = true) ||
                        it.catatan.contains(kataKunci, ignoreCase = true)
            }
        }

        data = when (binding.spSort.selectedItemPosition) {
            1 -> data.sortedWith(compareBy<Transaksi> { it.tanggal }.thenBy { it.id })
            2 -> data.sortedByDescending { it.jumlah }
            3 -> data.sortedBy { it.jumlah }
            else -> data.sortedWith(compareByDescending<Transaksi> { it.tanggal }.thenByDescending { it.id })
        }

        adapterTransaksi.gantiData(data)

        val total = data.sumOf { if (it.jenis == Jenis.INCOME) it.jumlah else -it.jumlah }
        binding.tvTotal.text = if (jenis == Jenis.SEMUA) {
            "Selisih: ${rupiah(total)}"
        } else {
            "Total: ${rupiah(abs(total))}"
        }
        binding.tvKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun hapusTransaksi(data: Transaksi) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Transaksi")
            .setMessage("Yakin hapus ${data.kategori} ${rupiah(data.jumlah)}?")
            .setPositiveButton("Hapus") { _, _ ->
                val semua = penyimpanan.ambilTransaksi()
                semua.removeAll { it.id == data.id }
                penyimpanan.simpanTransaksi(semua)
                CloudSync.hapusTransaksi(data.id)
                muatData()
                Toast.makeText(this, "Transaksi dihapus", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}