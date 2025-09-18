package caesar.elang.bustracking

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    private val SPLASH_DELAY = 2000L  // 2 detik

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo: ImageView = findViewById(R.id.imageLogo)
        val title: TextView = findViewById(R.id.textTitle)

        // Animasi slide in dari kiri
        val slideIn = AnimationUtils.loadAnimation(this, R.anim.slide_in_left)
        logo.startAnimation(slideIn)
        logo.visibility = View.VISIBLE

        slideIn.setAnimationListener(object : android.view.animation.Animation.AnimationListener {
            override fun onAnimationStart(animation: android.view.animation.Animation?) { }

            override fun onAnimationEnd(animation: android.view.animation.Animation?) {
                // Tunda sebentar setelah animasi selesai
                Handler().postDelayed({
                    val prefs = getSharedPreferences("UserPreferences", MODE_PRIVATE)
                    val isLoggedIn = prefs.getBoolean("isLoggedIn", false)
                    val userType = prefs.getString("userType", "umum")?.lowercase()

                    // Tentukan intent sesuai kondisi
                    val nextIntent = when {
                        !isLoggedIn -> {
                            // Belum login → LoginActivity
                            Intent(this@SplashActivity, LoginActivity::class.java)
                        }
                        userType == "lansia" -> {
                            Intent(this@SplashActivity, MainActivity2::class.java)
                        }
                        userType == "pekerja" -> {
                            Intent(this@SplashActivity, MainActivity::class.java)
                        }
                        userType == "pelajar" -> {
                            Intent(this@SplashActivity, MainActivity::class.java)
                        }
                        else -> {
                            // default “umum”
                            Intent(this@SplashActivity, MainActivity::class.java)
                        }
                    }

                    startActivity(nextIntent)
                    finish()
                }, SPLASH_DELAY)
            }

            override fun onAnimationRepeat(animation: android.view.animation.Animation?) { }
        })
    }
}
