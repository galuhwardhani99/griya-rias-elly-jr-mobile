package wardhani.galuh.project_griyarias.admin

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import wardhani.galuh.project_griyarias.R
import wardhani.galuh.project_griyarias.admin.fragments.AdminGaleriFragment
import wardhani.galuh.project_griyarias.admin.fragments.AdminJadwalFragment
import wardhani.galuh.project_griyarias.admin.fragments.AdminOverviewFragment
import wardhani.galuh.project_griyarias.admin.fragments.AdminPaketFragment
import wardhani.galuh.project_griyarias.admin.fragments.AdminUlasanFragment
import wardhani.galuh.project_griyarias.auth.LoginActivity

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val toolbar = findViewById<Toolbar>(R.id.toolbarAdmin)
        setSupportActionBar(toolbar)

        auth = FirebaseAuth.getInstance()
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        if (savedInstanceState == null) {
            loadFragment(AdminOverviewFragment())
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_overview -> loadFragment(AdminOverviewFragment())
                R.id.nav_paket -> loadFragment(AdminPaketFragment())
                R.id.nav_galeri -> loadFragment(AdminGaleriFragment())
                R.id.nav_jadwal -> loadFragment(AdminJadwalFragment())
                R.id.nav_jenis -> loadFragment(AdminUlasanFragment())
            }
            true
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_admin, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_sync_data -> {
                startActivity(Intent(this, SyncDataActivity::class.java))
                true
            }
            R.id.action_logout -> {
                FirebaseAuth.getInstance().signOut()

                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}