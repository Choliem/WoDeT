package choliem.paba.wodet

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import choliem.paba.wodet.databinding.ActivityFormTransaksiBinding
import java.util.Calendar
import java.util.Locale

class FormTransaksiActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFormTransaksiBinding
    private lateinit var penyimpanan: Penyimpanan

    private var jenis = Jenis.INCOME
    private var idEdit = -1L
    private var tanggal = ""
    private var daftarNamaKategori = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFormTransaksiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        penyimpanan = Penyimpanan(this)
        jenis = intent.getStringExtra("jenis") ?: Jenis.INCOME
        idEdit = intent.getLongExtra("idTransaksi", -1L)

        val namaJenis = if (jenis == Jenis.INCOME) "Pemasukan" else "Pengeluaran"
        binding.tvJudulForm.text = (if (idEdit == -1L) "Tambah " else "Ubah ") + namaJenis

        val kategori = penyimpanan.ambilKategori().filter { it.jenis == jenis }
        if (kategori.isEmpty()) {
            Toast.makeText(this, "Buat kategori $namaJenis dulu di menu Kategori", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        daftarNamaKategori = ArrayList(kategori.map { it.nama })
        binding.spKategori.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            daftarNamaKategori
        )

        tanggal = hariIni()
        if (idEdit != -1L) {
            val data = penyimpanan.ambilTransaksi().find { it.id == idEdit }
            if (data != null) {
                val index = daftarNamaKategori.indexOf(data.kategori)
                if (index >= 0) binding.spKategori.setSelection(index)
                binding.etJumlah.setText(data.jumlah.toString())
                binding.etCatatan.setText(data.catatan)
                tanggal = data.tanggal
            }
        }
        binding.btnTanggal.text = tanggalTampil(tanggal)

        binding.btnTanggal.setOnClickListener {
            pilihTanggal()
        }

        binding.btnSimpan.setOnClickListener {
            simpan()
        }
    }

    private fun hariIni(): String {
        val c = Calendar.getInstance()
        return String.format(
            Locale.US, "%04d-%02d-%02d",
            c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun pilihTanggal() {
        val bagian = tanggal.split("-")
        DatePickerDialog(
            this,
            { _, tahun, bulan, hari ->
                tanggal = String.format(Locale.US, "%04d-%02d-%02d", tahun, bulan + 1, hari)
                binding.btnTanggal.text = tanggalTampil(tanggal)
            },
            bagian[0].toInt(),
            bagian[1].toInt() - 1,
            bagian[2].toInt()
        ).show()
    }

    private fun simpan() {
        val jumlah = binding.etJumlah.text.toString().toLongOrNull()
        if (jumlah == null || jumlah <= 0) {
            Toast.makeText(this, "Jumlah harus lebih dari 0", Toast.LENGTH_SHORT).show()
            return
        }
        val kategori = binding.spKategori.selectedItem.toString()
        val catatan = binding.etCatatan.text.toString().trim()

        val semua = penyimpanan.ambilTransaksi()
        val transaksi: Transaksi
        if (idEdit == -1L) {
            transaksi = Transaksi(System.currentTimeMillis(), jenis, kategori, jumlah, tanggal, catatan)
            semua.add(transaksi)
        } else {
            transaksi = Transaksi(idEdit, jenis, kategori, jumlah, tanggal, catatan)
            val index = semua.indexOfFirst { it.id == idEdit }
            if (index >= 0) {
                semua[index] = transaksi
            }
        }
        penyimpanan.simpanTransaksi(semua)
        CloudSync.uploadTransaksi(this, transaksi)

        Toast.makeText(this, "Transaksi tersimpan", Toast.LENGTH_SHORT).show()
        finish()
    }
}