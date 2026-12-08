package choliem.paba.wodet

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.firestore

object CloudSync {
    private const val TAG = "Firebase"

    fun uid(): String? = FirebaseAuth.getInstance().currentUser?.uid

    fun refUser(uid: String): DocumentReference =
        Firebase.firestore.collection("users").document(uid)

    fun refTransaksi(uid: String): CollectionReference = refUser(uid).collection("transaksi")

    fun refKategori(uid: String): CollectionReference = refUser(uid).collection("kategori")

    fun transaksiKeMap(t: Transaksi): HashMap<String, Any> = hashMapOf(
        "id" to t.id,
        "jenis" to t.jenis,
        "kategori" to t.kategori,
        "jumlah" to t.jumlah,
        "tanggal" to t.tanggal,
        "catatan" to t.catatan
    )

    fun mapKeTransaksi(doc: DocumentSnapshot): Transaksi = Transaksi(
        id = doc.getLong("id") ?: 0L,
        jenis = doc.getString("jenis") ?: "",
        kategori = doc.getString("kategori") ?: "",
        jumlah = doc.getLong("jumlah") ?: 0L,
        tanggal = doc.getString("tanggal") ?: "",
        catatan = doc.getString("catatan") ?: "",
        synced = true
    )

    fun kategoriKeMap(k: Kategori): HashMap<String, Any> = hashMapOf(
        "id" to k.id,
        "nama" to k.nama,
        "jenis" to k.jenis
    )

    fun mapKeKategori(doc: DocumentSnapshot): Kategori = Kategori(
        id = doc.getLong("id") ?: 0L,
        nama = doc.getString("nama") ?: "",
        jenis = doc.getString("jenis") ?: ""
    )

    fun uploadTransaksi(context: Context, t: Transaksi, selesai: (Boolean) -> Unit = {}) {
        val u = uid()
        if (u == null) {
            selesai(false)
            return
        }
        val appContext = context.applicationContext
        refTransaksi(u).document(t.id.toString())
            .set(transaksiKeMap(t))
            .addOnSuccessListener {
                Penyimpanan(appContext).tandaiSynced(t.id)
                Log.d(TAG, "Transaksi ${t.id} berhasil disinkron")
                selesai(true)
            }
            .addOnFailureListener {
                Log.d(TAG, it.message.toString())
                selesai(false)
            }
    }

    fun hapusTransaksi(id: Long) {
        val u = uid() ?: return
        refTransaksi(u).document(id.toString())
            .delete()
            .addOnSuccessListener { Log.d(TAG, "Transaksi $id dihapus dari cloud") }
            .addOnFailureListener { Log.d(TAG, it.message.toString()) }
    }

    fun simpanKategori(k: Kategori) {
        val u = uid() ?: return
        refKategori(u).document(k.id.toString())
            .set(kategoriKeMap(k))
            .addOnSuccessListener { Log.d(TAG, "Kategori ${k.nama} disinkron") }
            .addOnFailureListener { Log.d(TAG, it.message.toString()) }
    }

    fun hapusKategori(id: Long) {
        val u = uid() ?: return
        refKategori(u).document(id.toString())
            .delete()
            .addOnSuccessListener { Log.d(TAG, "Kategori $id dihapus dari cloud") }
            .addOnFailureListener { Log.d(TAG, it.message.toString()) }
    }

    fun syncSemua(context: Context, selesai: (Boolean, String) -> Unit) {
        val u = uid()
        if (u == null) {
            selesai(false, "Belum login")
            return
        }
        val penyimpanan = Penyimpanan(context.applicationContext)
        val belumSync = penyimpanan.ambilTransaksi().filter { !it.synced }

        val batch = Firebase.firestore.batch()
        for (t in belumSync) {
            batch.set(refTransaksi(u).document(t.id.toString()), transaksiKeMap(t))
        }
        batch.commit()
            .addOnSuccessListener {
                Log.d(TAG, "${belumSync.size} transaksi diupload")
                ambilDariCloud(u, penyimpanan, selesai)
            }
            .addOnFailureListener {
                Log.d(TAG, it.message.toString())
                selesai(false, it.message.toString())
            }
    }

    private fun ambilDariCloud(u: String, penyimpanan: Penyimpanan, selesai: (Boolean, String) -> Unit) {
        refKategori(u).get()
            .addOnSuccessListener { hasilKategori ->
                if (hasilKategori.isEmpty) {
                    for (k in penyimpanan.ambilKategori()) simpanKategori(k)
                } else {
                    penyimpanan.simpanKategori(ArrayList(hasilKategori.documents.map { mapKeKategori(it) }))
                }

                refTransaksi(u).get()
                    .addOnSuccessListener { hasilTransaksi ->
                        val dataCloud = ArrayList(hasilTransaksi.documents.map { mapKeTransaksi(it) })
                        val idCloud = dataCloud.map { it.id }.toSet()
                        val sisaLokal = penyimpanan.ambilTransaksi().filter { !it.synced && it.id !in idCloud }
                        dataCloud.addAll(sisaLokal)
                        penyimpanan.simpanTransaksi(dataCloud)
                        selesai(true, "${dataCloud.size} transaksi tersinkron")
                    }
                    .addOnFailureListener {
                        Log.d(TAG, it.message.toString())
                        selesai(false, it.message.toString())
                    }
            }
            .addOnFailureListener {
                Log.d(TAG, it.message.toString())
                selesai(false, it.message.toString())
            }
    }
}