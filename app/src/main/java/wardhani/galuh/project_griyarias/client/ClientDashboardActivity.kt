package wardhani.galuh.project_griyarias.client

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.inappmessaging.FirebaseInAppMessaging
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import wardhani.galuh.project_griyarias.R
import wardhani.galuh.project_griyarias.adapter.GaleriAdapter
import wardhani.galuh.project_griyarias.adapter.PaketDashboardAdapter
import wardhani.galuh.project_griyarias.auth.LoginActivity
import wardhani.galuh.project_griyarias.data.GaleriModel
import wardhani.galuh.project_griyarias.data.Paket
import wardhani.galuh.project_griyarias.data.RetrofitClient
import wardhani.galuh.project_griyarias.data.SupabaseClient
import wardhani.galuh.project_griyarias.service.MyFirebaseMessagingService
import wardhani.galuh.project_griyarias.service.PromoIntentHelper
import wardhani.galuh.project_griyarias.util.ThemeHelper

class ClientDashboardActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var auth: FirebaseAuth
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView

    private lateinit var rvPaketUnggulan: RecyclerView
    private lateinit var pbPaketUnggulan: ProgressBar
    private lateinit var tvEmptyPaketDashboard: TextView
    private lateinit var paketDashboardAdapter: PaketDashboardAdapter

    private lateinit var rvGaleri: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var galeriAdapter: GaleriAdapter

    companion object {
        private const val FIAM_EVENT = "client_dashboard_open"
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(this, "Izin notifikasi diberikan", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Izin notifikasi ditolak, notifikasi tidak bisa masuk",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_client_dashboard)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()

        if (savedInstanceState == null) {
            PromoIntentHelper.handleNotificationIntent(this, intent)
        }

        askNotificationPermission()
        subscribeToFirebaseTopic()

        FirebaseInstallations.getInstance().id.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Log.d("FIAM_ID", "INSTALLATION_ID: ${task.result}")
            } else {
                Log.e("FIAM_ID", "Gagal ambil installation ID: ${task.exception?.message}")
            }
        }

        FirebaseInAppMessaging.getInstance().isAutomaticDataCollectionEnabled = true

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.nav_view)

        rvPaketUnggulan = findViewById(R.id.rvPaketUnggulan)
        pbPaketUnggulan = findViewById(R.id.pbPaketUnggulan)
        tvEmptyPaketDashboard = findViewById(R.id.tvEmptyPaketDashboard)

        rvGaleri = findViewById(R.id.rvGaleriClient)
        progressBar = findViewById(R.id.progressBarClient)

        findViewById<View>(R.id.btnKatalogHero)?.setOnClickListener {
            startActivity(Intent(this, KatalogPaketActivity::class.java))
        }

        findViewById<View>(R.id.tvLihatSemuaPaket)?.setOnClickListener {
            startActivity(Intent(this, KatalogPaketActivity::class.java))
        }

        findViewById<View>(R.id.btnScanQrDashboard)?.setOnClickListener {
            startActivity(Intent(this, ScanQrReservasiActivity::class.java))
        }
        findViewById<View>(R.id.fabChatbot)?.setOnClickListener {
            startActivity(Intent(this, ChatbotActivity::class.java))
        }

        setupPaketRecyclerView()
        setupRecyclerView()

        loadPaketUnggulanFromApi()
        loadGaleriFromSupabase()

        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.open_nav, R.string.close_nav
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        navView.setNavigationItemSelectedListener(this)
        updateThemeMenuItem()

        val headerView = navView.getHeaderView(0)
        val tvUserEmail = headerView.findViewById<TextView>(R.id.tvUserEmail)
        tvUserEmail?.text = auth.currentUser?.email ?: "client@email.com"

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null) {
            // Jeda agar transisi activity selesai sebelum event dikirim
            Handler(Looper.getMainLooper()).postDelayed({
                if (!isFinishing && !isDestroyed && auth.currentUser != null) {
                    val fiam = FirebaseInAppMessaging.getInstance()
                    Log.d("FIAM_DEBUG", "trigger $FIAM_EVENT, suppressed=${fiam.areMessagesSuppressed()}")
                    fiam.triggerEvent(FIAM_EVENT)
                }
            }, 800L)
        }

        if (::paketDashboardAdapter.isInitialized && paketDashboardAdapter.itemCount == 0) {
            loadPaketUnggulanFromApi()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PromoIntentHelper.handleNotificationIntent(this, intent)
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun subscribeToFirebaseTopic() {
        val messaging = FirebaseMessaging.getInstance()
        messaging.unsubscribeFromTopic(MyFirebaseMessagingService.OLD_TOPIC)
        messaging.subscribeToTopic(MyFirebaseMessagingService.TOPIC)
            .addOnCompleteListener { task ->
                val msg = if (task.isSuccessful) {
                    "Berhasil subscribe ke topik ${MyFirebaseMessagingService.TOPIC}"
                } else {
                    "Gagal subscribe ke topik ${MyFirebaseMessagingService.TOPIC}: ${task.exception?.message}"
                }
                Log.d("FCM_TOKEN", msg)
            }

        messaging.token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Log.d("FCM_TOKEN", "TOKEN: ${task.result}")
            } else {
                Log.e("FCM_TOKEN", "Gagal ambil token: ${task.exception?.message}")
            }
        }
    }

    private fun setupPaketRecyclerView() {
        paketDashboardAdapter = PaketDashboardAdapter(emptyList()) { paket ->
            bukaFormReservasi(paket)
        }
        rvPaketUnggulan.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvPaketUnggulan.isNestedScrollingEnabled = false
        rvPaketUnggulan.adapter = paketDashboardAdapter
    }

    private fun loadPaketUnggulanFromApi() {
        pbPaketUnggulan.visibility = View.VISIBLE
        tvEmptyPaketDashboard.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getPakets()
                pbPaketUnggulan.visibility = View.GONE

                val paketTersedia = response.listPaket.filter {
                    it.status.equals("Aktif", ignoreCase = true)
                }

                if (response.success && paketTersedia.isNotEmpty()) {
                    tvEmptyPaketDashboard.visibility = View.GONE
                    paketDashboardAdapter.updateData(paketTersedia)
                } else {
                    tvEmptyPaketDashboard.visibility = View.VISIBLE
                    tvEmptyPaketDashboard.text = "Belum ada paket layanan yang tersedia saat ini."
                    paketDashboardAdapter.updateData(emptyList())
                }
            } catch (e: Exception) {
                Log.e("CLIENT_PAKET_DASH", "Gagal memuat paket: ${e.message}", e)
                pbPaketUnggulan.visibility = View.GONE
                tvEmptyPaketDashboard.visibility = View.VISIBLE
                tvEmptyPaketDashboard.text = "Gagal memuat daftar paket. Pastikan server aktif."
            }
        }
    }

    private fun bukaFormReservasi(paket: Paket) {
        val intent = Intent(this, FormReservasiActivity::class.java).apply {
            putExtra("EXTRA_PAKET_ID", paket.id ?: -1L)
            putExtra("EXTRA_NAMA_PAKET", paket.namaPaket)
            putExtra("EXTRA_KATEGORI_PAKET", paket.kategori)
        }
        startActivity(intent)
    }

    private fun setupRecyclerView() {
        galeriAdapter = GaleriAdapter(emptyList())
        rvGaleri.layoutManager = GridLayoutManager(this, 2)
        rvGaleri.isNestedScrollingEnabled = false
        rvGaleri.adapter = galeriAdapter
    }

    private fun loadGaleriFromSupabase() {
        progressBar.visibility = View.VISIBLE

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val listFoto = SupabaseClient.client.postgrest["tabel_galeri"]
                    .select {
                        order(column = "id", order = Order.DESCENDING)
                    }
                    .decodeList<GaleriModel>()
                    .filter { !it.imageUrl.isNullOrBlank() }

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    galeriAdapter.updateData(listFoto)
                }
            } catch (e: Exception) {
                Log.e("CLIENT_GALERI", "Gagal memuat galeri dari Supabase: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(
                        this@ClientDashboardActivity,
                        "Gagal memuat galeri: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun updateThemeMenuItem() {
        val item = navView.menu.findItem(R.id.nav_mode_tema) ?: return
        item.title = if (ThemeHelper.isDarkMode(this)) "Mode Terang" else "Mode Gelap"
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_jadwal -> startActivity(Intent(this, LihatJadwalActivity::class.java))
            R.id.nav_katalog -> startActivity(Intent(this, KatalogPaketActivity::class.java))
            R.id.nav_reservasi -> startActivity(Intent(this, RiwayatReservasiActivity::class.java))

            R.id.nav_scan_qris -> {
                val intent = Intent(this, PembayaranActivity::class.java)
                intent.putExtra("ID_RESERVASI", 0L)
                startActivity(intent)
            }

            R.id.nav_profil -> startActivity(Intent(this, ProfilClientActivity::class.java))

            R.id.nav_info_aplikasi -> startActivity(Intent(this, InfoAplikasiActivity::class.java))
            R.id.nav_mode_tema -> {
                drawerLayout.closeDrawer(GravityCompat.START)
                ThemeHelper.toggle(this)
                return true
            }
            R.id.nav_logout -> logoutClient()
        }
        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    private fun logoutClient() {
        auth.signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}