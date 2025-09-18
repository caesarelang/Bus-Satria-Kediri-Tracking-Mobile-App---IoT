package caesar.elang.bustracking

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private lateinit var nameEditText: EditText
    private lateinit var phoneEditText: EditText
    private lateinit var emailEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var spinnerUserType: Spinner
    private lateinit var registerButton: Button
    private lateinit var loginTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance().reference.child("penumpang")

        nameEditText     = findViewById(R.id.editTextName)
        phoneEditText    = findViewById(R.id.editTextPhone)
        emailEditText    = findViewById(R.id.editTextEmail)
        passwordEditText = findViewById(R.id.editTextPassword)
        spinnerUserType  = findViewById(R.id.spinnerUserType)
        registerButton   = findViewById(R.id.btnRegister)
        loginTextView    = findViewById(R.id.textViewLogin)

        ArrayAdapter.createFromResource(
            this,
            R.array.user_types,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerUserType.adapter = adapter
        }

        registerButton.setOnClickListener {
            val name     = nameEditText.text.toString().trim()
            val phone    = phoneEditText.text.toString().trim()
            val email    = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()
            val userType = spinnerUserType.selectedItem.toString()

            if (name.isNotEmpty() && phone.isNotEmpty() && email.isNotEmpty()
                && password.isNotEmpty() && userType.isNotEmpty()
            ) {
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val userId = auth.currentUser?.uid
                            val userMap = hashMapOf(
                                "name"     to name,
                                "phone"    to phone,
                                "email"    to email,
                                "userType" to userType,
                                "poin"     to 0
                            )
                            userId?.let {
                                database.child(it).setValue(userMap)
                                    .addOnCompleteListener { dbTask ->
                                        if (dbTask.isSuccessful) {
                                            Toast.makeText(
                                                this,
                                                "Registrasi Berhasil",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            startActivity(
                                                Intent(this, LoginActivity::class.java)
                                            )
                                            finish()
                                        } else {
                                            Toast.makeText(
                                                this,
                                                "Database Error: ${dbTask.exception?.message}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                            }
                        } else {
                            Toast.makeText(
                                this,
                                "Registrasi Gagal: ${task.exception?.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
            } else {
                Toast.makeText(this, "Semua kolom wajib diisi!", Toast.LENGTH_SHORT).show()
            }
        }

        loginTextView.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }
}
