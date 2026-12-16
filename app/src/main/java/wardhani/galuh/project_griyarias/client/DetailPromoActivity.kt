package wardhani.galuh.project_griyarias.client

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import wardhani.galuh.project_griyarias.R

class DetailPromoActivity : AppCompatActivity() {

    private lateinit var toolbarPromo: Toolbar
    private lateinit var tvJudulPromo: TextView
    private lateinit var tvDeskripsiPromo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_promo)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        toolbarPromo = findViewById(R.id.toolbarPromo)
        tvJudulPromo = findViewById(R.id.tvJudulPromo)
        tvDeskripsiPromo = findViewById(R.id.tvDeskripsiPromo)

        toolbarPromo.setNavigationOnClickListener {
            finish()
        }

        prosesDataIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        prosesDataIntent(intent)
    }

    private fun prosesDataIntent(intent: Intent?) {
        val bundle = intent?.extras ?: return

        val title = bundle.getString("title") ?: "Promo Spesial Griya Rias"
        val body = bundle.getString("body") ?: bundle.getString("promo") ?: "Detail promo tidak tersedia."
        val imageUrl = bundle.getString("imageUrl") ?: ""
        val promoUntil = bundle.getString("promoUntil") ?: ""

        tvJudulPromo.text = title
        tvDeskripsiPromo.text = if (promoUntil.isNotEmpty()) {
            "$body\n\nBerlaku sampai: $promoUntil"
        } else {
            body
        }

        tampilkanInAppPromoDialog(title, body, imageUrl, promoUntil)
    }

    private fun tampilkanInAppPromoDialog(
        title: String,
        body: String,
        imageUrl: String,
        promoUntil: String
    ) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_promo, null)
        val ivPromo = dialogView.findViewById<ImageView>(R.id.ivPromoImage)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvPromoTitle)
        val tvBody = dialogView.findViewById<TextView>(R.id.tvPromoBody)
        val btnKlaim = dialogView.findViewById<Button>(R.id.btnKlaim)

        tvTitle.text = title
        tvBody.text = if (promoUntil.isNotEmpty()) "$body\n\nS&K: $promoUntil" else body

        if (imageUrl.isNotEmpty()) {
            ivPromo.visibility = View.VISIBLE
            Glide.with(this)
                .load(imageUrl)
                .into(ivPromo)
        } else {
            ivPromo.visibility = View.GONE
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        btnKlaim.setOnClickListener {
            getSharedPreferences("PROMO_PREFS", MODE_PRIVATE).edit()
                .putString("CLAIMED_PROMO", title)
                .apply()

            Toast.makeText(
                this,
                "Promo \"$title\" diklaim! Silakan pilih paket layanan.",
                Toast.LENGTH_LONG
            ).show()

            dialog.dismiss()
            startActivity(Intent(this, KatalogPaketActivity::class.java))
            finish()
        }

        dialog.show()
    }
}