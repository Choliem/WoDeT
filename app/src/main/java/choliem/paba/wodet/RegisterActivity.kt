package choliem.paba.wodet

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import choliem.paba.wodet.databinding.ActivityRegisterBinding
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnDaftar.setOnClickListener {
            daftar()
        }

        binding.tvKeLogin.setOnClickListener {
            finish()
        }
    }

    private fun daftar() {
        val nama = binding.etNama.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val konfirmasi = binding.etKonfirmasi.text.toString()

        when {
            nama.isEmpty() -> pesan("Nama wajib diisi")
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> pesan("Format email tidak valid")
            password.length < 6 -> pesan("Password minimal 6 karakter")
            password != konfirmasi -> pesan("Konfirmasi password tidak sama")
            else -> buatAkun(nama, email, password)
        }
    }

    private fun buatAkun(nama: String, email: String, password: String) {
        setLoading(true)
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { hasil ->
                val uid = hasil.user?.uid ?: return@addOnSuccessListener
                val dataUser = hashMapOf(
                    "nama" to nama,
                    "email" to email,
                    "dibuat" to FieldValue.serverTimestamp()
                )
                CloudSync.refUser(uid).set(dataUser)
                    .addOnCompleteListener {
                        CloudSync.syncSemua(this) { _, _ ->
                            setLoading(false)
                            pesan("Akun berhasil dibuat")
                            val intent = Intent(this, MainActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                        }
                    }
            }
            .addOnFailureListener {
                setLoading(false)
                pesan("Daftar gagal: ${it.message}")
            }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressDaftar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnDaftar.isEnabled = !loading
    }

    private fun pesan(teks: String) {
        Toast.makeText(this, teks, Toast.LENGTH_SHORT).show()
    }
}