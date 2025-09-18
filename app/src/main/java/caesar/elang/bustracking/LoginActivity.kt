package caesar.elang.bustracking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var dbRef: DatabaseReference

    private lateinit var emailEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var loginButton: Button
    private lateinit var registerTextView: TextView
    private lateinit var textViewProfiling: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Inisialisasi Firebase Auth dan Database
        auth  = FirebaseAuth.getInstance()
        dbRef = FirebaseDatabase.getInstance()
            .getReference("penumpang")

        // Bind views
        emailEditText     = findViewById(R.id.editTextEmail)
        passwordEditText  = findViewById(R.id.editTextPassword)
        loginButton       = findViewById(R.id.btnLogin)
        registerTextView  = findViewById(R.id.textViewRegister)
        textViewProfiling = findViewById(R.id.textViewProfiling)

        loginButton.setOnClickListener {
            val email    = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Harus isi semua!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 1) Authentikasi
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        Toast.makeText(
                            this,
                            "Login Gagal: ${task.exception?.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@addOnCompleteListener
                    }

                    val uid = auth.currentUser?.uid ?: return@addOnCompleteListener

                    // 2) Fetch userType dari Realtime DB
                    dbRef.child(uid)
                        .child("userType")
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(snapshot: DataSnapshot) {
                                // Ambil role, default "Umum"
                                val type = snapshot.getValue(String::class.java)
                                    ?.lowercase()
                                    ?: "umum"

                                // 3) Simpan ke SharedPreferences
                                val prefs = getSharedPreferences(
                                    "UserPreferences",
                                    Context.MODE_PRIVATE
                                )
                                prefs.edit()
                                    .putBoolean("isLoggedIn", true)
                                    .putString("userType", type)
                                    .apply()

                                // 4) Routing ke Activity sesuai role
                                val targetActivity = when (type) {
                                    "lansia"  -> MainActivity2::class.java
                                    "pekerja" -> MainActivity::class.java
                                    "pelajar" -> MainActivity::class.java
                                    else      -> MainActivity::class.java
                                }

                                startActivity(Intent(this@LoginActivity, targetActivity))
                                finish()
                            }

                            override fun onCancelled(error: DatabaseError) {
                                // Jika gagal baca DB, fallback ke Umum
                                getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
                                    .edit()
                                    .putBoolean("isLoggedIn", true)
                                    .putString("userType", "umum")
                                    .apply()

                                startActivity(
                                    Intent(
                                        this@LoginActivity,
                                        MainActivity::class.java
                                    )
                                )
                                finish()
                            }
                        })
                }
        }

        registerTextView.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        textViewProfiling.setOnClickListener {
            startActivity(Intent(this, ProfilingActivity::class.java))
        }
    }
}
