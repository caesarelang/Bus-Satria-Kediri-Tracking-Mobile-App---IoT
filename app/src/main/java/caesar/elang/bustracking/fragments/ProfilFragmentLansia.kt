package caesar.elang.bustracking.fragments

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import caesar.elang.bustracking.LoginActivity
import caesar.elang.bustracking.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class ProfilFragmentLansia : Fragment() {

    private lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profil_lansia, container, false)

        auth = FirebaseAuth.getInstance()
        val user = auth.currentUser

        val nameTextView     = view.findViewById<TextView>(R.id.nameTextView)
        val phoneTextView    = view.findViewById<TextView>(R.id.phoneTextView)
        val emailTextView    = view.findViewById<TextView>(R.id.emailTextView)
        val userTypeTextView = view.findViewById<TextView>(R.id.userTypeTextView)
        val logoutButton     = view.findViewById<Button>(R.id.logoutButton)

        if (user != null) {
            val uid = user.uid
            val userRef = FirebaseDatabase
                .getInstance()
                .getReference("penumpang/$uid")

            userRef.get().addOnSuccessListener { dataSnapshot ->
                nameTextView.text     = dataSnapshot.child("name").value.toString()
                phoneTextView.text    = dataSnapshot.child("phone").value.toString()
                emailTextView.text    = dataSnapshot.child("email").value.toString()
                userTypeTextView.text = dataSnapshot.child("userType").value.toString()
            }
        }

        logoutButton.setOnClickListener {
            auth.signOut()
            activity?.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
                ?.edit()
                ?.putBoolean("isLoggedIn", false)
                ?.apply()

            startActivity(Intent(activity, LoginActivity::class.java))
            activity?.finish()
        }

        return view
    }
}
