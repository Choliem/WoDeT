package choliem.paba.wodet

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import choliem.paba.wodet.databinding.ActivityMainBinding
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var penyimpanan: Penyimpanan

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        penyimpanan = Penyimpanan(this)

        if (Firebase.auth.currentUser == null) {
            keLogin()
            return
        }
        tampilkanNamaUser()

        binding.btnLogout.setOnClickListener {
            konfirmasiLogout()
        }
        binding.btnSyncSemua.setOnClickListener {
            syncSemua()
        }
        binding.btnDataCloud.setOnClickListener {
            startActivity(Intent(this, CloudActivity::class.java))
        }

        binding.btnKategori.setOnClickListener {
            startActivity(Intent(this, KategoriActivity::class.java))
        }
        binding.btnPemasukan.setOnClickListener {
            bukaDaftar(Jenis.INCOME)
        }
        binding.btnPengeluaran.setOnClickListener {
            bukaDaftar(Jenis.EXPENSE)
        }
        binding.btnTransaksi.setOnClickListener {
            bukaDaftar(Jenis.SEMUA)
        }
        binding.btnLaporan.setOnClickListener {
            startActivity(Intent(this, LaporanActivity::class.java))
        }
    }

    private fun bukaDaftar(jenis: String) {
        val intent = Intent(this, TransaksiListActivity::class.java)
        intent.putExtra("jenis", jenis)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        tampilkanRingkasan()
    }

    private fun tampilkanNamaUser() {
        val user = Firebase.auth.currentUser ?: return
        binding.tvHalo.text = "Halo, ${user.email}"
        CloudSync.refUser(user.uid).get()
            .addOnSuccessListener { doc ->
                val nama = doc.getString("nama")
                if (!nama.isNullOrEmpty()) binding.tvHalo.text = "Halo, $nama"
            }
    }

    private fun syncSemua(setelahSelesai: () -> Unit = {}) {
        binding.btnSyncSemua.isEnabled = false
        Toast.makeText(this, "Sinkronisasi...", Toast.LENGTH_SHORT).show()
        CloudSync.syncSemua(this) { berhasil, pesan ->
            binding.btnSyncSemua.isEnabled = true
            val info = if (berhasil) "Sync selesai: $pesan" else "Sync gagal: $pesan"
            Toast.makeText(this, info, Toast.LENGTH_SHORT).show()
            tampilkanRingkasan()
            if (berhasil) setelahSelesai()
        }
    }

    private fun konfirmasiLogout() {
        val belum = penyimpanan.jumlahBelumSync()
        val dialog = AlertDialog.Builder(this).setTitle("Logout")
        if (belum > 0) {
            dialog.setMessage("Ada $belum transaksi yang belum tersinkron. Sync dulu sebelum logout?")
                .setPositiveButton("Sync & Logout") { _, _ -> syncSemua { logout() } }
                .setNeutralButton("Logout saja") { _, _ -> logout() }
        } else {
            dialog.setMessage("Yakin mau logout?")
                .setPositiveButton("Logout") { _, _ -> logout() }
        }
        dialog.setNegativeButton("Batal", null).show()
    }

    private fun logout() {
        Firebase.auth.signOut()
        penyimpanan.hapusSemua()
        keLogin()
    }

    private fun keLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun tampilkanRingkasan() {
        val semua = penyimpanan.ambilTransaksi()
        val totalIncome = semua.filter { it.jenis == Jenis.INCOME }.sumOf { it.jumlah }
        val totalExpense = semua.filter { it.jenis == Jenis.EXPENSE }.sumOf { it.jumlah }

        binding.tvSaldo.text = rupiah(totalIncome - totalExpense)
        binding.tvTotalIncome.text = rupiah(totalIncome)
        binding.tvTotalExpense.text = rupiah(totalExpense)

        val belum = semua.count { !it.synced }
        binding.tvStatusSync.text =
            if (belum == 0) "Semua data tersinkron ke cloud" else "$belum transaksi belum tersinkron"

        val c = Calendar.getInstance()
        val awalan = String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
        val bulanIni = semua.filter { it.tanggal.startsWith(awalan) }
        val incomeBulanIni = bulanIni.filter { it.jenis == Jenis.INCOME }.sumOf { it.jumlah }
        val expenseBulanIni = bulanIni.filter { it.jenis == Jenis.EXPENSE }.sumOf { it.jumlah }
        binding.tvBulanIni.text =
            "Bulan ini: masuk ${rupiah(incomeBulanIni)}, keluar ${rupiah(expenseBulanIni)}"

        val terakhir = semua
            .sortedWith(compareByDescending<Transaksi> { it.tanggal }.thenByDescending { it.id })
            .take(5)
        binding.tvTerakhir.text = if (terakhir.isEmpty()) {
            "Belum ada transaksi"
        } else {
            terakhir.joinToString("\n") {
                val tanda = if (it.jenis == Jenis.INCOME) "+" else "-"
                "${tanggalTampil(it.tanggal)}  ${it.kategori}  $tanda${rupiah(it.jumlah)}"
            }
        }
    }
}