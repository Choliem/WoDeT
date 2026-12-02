package choliem.paba.wodet

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import choliem.paba.wodet.databinding.ActivityLaporanBinding
import java.util.Calendar
import java.util.Locale

class LaporanActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLaporanBinding
    private lateinit var penyimpanan: Penyimpanan

    private val namaBulan = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLaporanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        penyimpanan = Penyimpanan(this)

        val c = Calendar.getInstance()
        val tahunIni = c.get(Calendar.YEAR)
        val daftarTahun = (tahunIni - 3..tahunIni + 1).map { it.toString() }

        binding.spBulan.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, namaBulan
        )
        binding.spTahun.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, daftarTahun
        )
        binding.spBulan.setSelection(c.get(Calendar.MONTH))
        binding.spTahun.setSelection(daftarTahun.indexOf(tahunIni.toString()))

        val listenerSpinner = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                hitung()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.spBulan.onItemSelectedListener = listenerSpinner
        binding.spTahun.onItemSelectedListener = listenerSpinner
    }

    private fun hitung() {
        val bulan = binding.spBulan.selectedItemPosition + 1
        val tahun = binding.spTahun.selectedItem.toString()
        val awalan = String.format(Locale.US, "%s-%02d", tahun, bulan)

        val data = penyimpanan.ambilTransaksi().filter { it.tanggal.startsWith(awalan) }
        val income = data.filter { it.jenis == Jenis.INCOME }.sumOf { it.jumlah }
        val expense = data.filter { it.jenis == Jenis.EXPENSE }.sumOf { it.jumlah }
        val selisih = income - expense

        binding.tvLapIncome.text = "Pemasukan: ${rupiah(income)}"
        binding.tvLapExpense.text = "Pengeluaran: ${rupiah(expense)}"
        binding.tvLapSelisih.text = "Selisih: ${rupiah(selisih)}"
        binding.tvLapSelisih.setTextColor(
            if (selisih < 0) Color.parseColor("#C62828") else Color.parseColor("#2E7D32")
        )
        binding.tvLapJumlah.text = "${data.size} transaksi"

        val rincian = data
            .groupBy { it.jenis to it.kategori }
            .map { (kunci, isi) ->
                val label = if (kunci.first == Jenis.INCOME) "Pemasukan" else "Pengeluaran"
                "${kunci.second} ($label): ${rupiah(isi.sumOf { it.jumlah })}"
            }
        binding.tvLapRincian.text =
            if (rincian.isEmpty()) "Belum ada transaksi di bulan ini" else rincian.joinToString("\n")
    }
}