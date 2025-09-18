package caesar.elang.bustracking


import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import caesar.elang.bustracking.fragments.HomeFragmentLansia
import caesar.elang.bustracking.fragments.ProfilFragmentLansia
import caesar.elang.bustracking.fragments.TrackingFragmentLansia
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity2 : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main2)

        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        loadFragment(HomeFragmentLansia())

        bottomNavigationView.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> loadFragment(HomeFragmentLansia())
                R.id.nav_tracking -> loadFragment(TrackingFragmentLansia())
                R.id.nav_profil -> loadFragment(ProfilFragmentLansia())
            }
            true
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
