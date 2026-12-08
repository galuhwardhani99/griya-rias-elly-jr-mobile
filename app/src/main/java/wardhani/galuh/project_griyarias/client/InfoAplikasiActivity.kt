package wardhani.galuh.project_griyarias.client

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mumayank.com.airlocationlibrary.AirLocation
import org.osmdroid.bonuspack.routing.OSRMRoadManager
import org.osmdroid.bonuspack.routing.Road
import org.osmdroid.bonuspack.routing.RoadManager
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.compass.CompassOverlay
import org.osmdroid.views.overlay.compass.InternalCompassOrientationProvider
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import wardhani.galuh.project_griyarias.FragmentWebView
import wardhani.galuh.project_griyarias.R
import wardhani.galuh.project_griyarias.databinding.ActivityInfoAplikasiBinding
import java.util.Locale

class InfoAplikasiActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var b: ActivityInfoAplikasiBinding
    private lateinit var map: MapView
    private val fragmentWebView = FragmentWebView()

    private val arrayFxdOverlay = ArrayList<Overlay>()
    private val arrayOverlay = ArrayList<Overlay>()

    private var updateLokasiSekaliSaja = true
    private var lat = 0.0
    private var lng = 0.0

    private val lokasiGriyaRias = GeoPoint(-7.8142841, 112.0432846)
    private var airLocation: AirLocation? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Wajib dipanggil sebelum setContentView agar tile OpenStreetMap tidak diblokir server
        val prefs = getSharedPreferences("osmdroid_config", Context.MODE_PRIVATE)
        Configuration.getInstance().load(applicationContext, prefs)
        Configuration.getInstance().userAgentValue = packageName

        b = ActivityInfoAplikasiBinding.inflate(layoutInflater)
        setContentView(b.root)

        setSupportActionBar(b.toolbarInfo)
        b.toolbarInfo.setNavigationOnClickListener {
            if (b.frameLayoutWebView.isVisible) {
                b.frameLayoutWebView.visibility = View.GONE
            } else {
                finish()
            }
        }

        map = b.map
        setupMap()

        // Listener komponen OSM Lanjut
        b.chip.setOnClickListener(this)
        b.btnCari.setOnClickListener(this)
        b.btnRuteGriyaRias.setOnClickListener(this)
        b.fabPolyline.setOnClickListener(this)
        b.fabPolygon.setOnClickListener(this)
        b.fabDelete.setOnClickListener(this)

        // Listener tombol Instagram & TikTok (membuka WebView)
        b.btnInstagram.setOnClickListener(this)
        b.btnTiktok.setOnClickListener(this)

        // PopupMenu pada tekan lama logo tetap 2 pilihan
        b.ivLogoInfo.setOnLongClickListener { view ->
            showLogoOptions(view)
            true
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupMap() {
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.zoomController.setVisibility(
            CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT
        )

        // Mencegah ScrollView mengambil alih sentuhan saat user menggeser peta
        map.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    view.parent.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    view.parent.requestDisallowInterceptTouchEvent(false)
                }
            }
            false
        }

        drawMap()
    }

    private fun startAirLocation() {
        airLocation = AirLocation(
            this,
            object : AirLocation.Callback {
                override fun onFailure(locationFailedEnum: AirLocation.LocationFailedEnum) {
                    Toast.makeText(
                        this@InfoAplikasiActivity,
                        "Gagal mendapatkan lokasi GPS: $locationFailedEnum",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onSuccess(locations: ArrayList<Location>) {
                    if (locations.isNotEmpty()) {
                        lat = locations[0].latitude
                        lng = locations[0].longitude
                        b.txPosisiku.text = String.format(
                            Locale.US,
                            "Lat = %.6f\nLng = %.6f",
                            lat,
                            lng
                        )
                        drawMap()
                    }
                }
            },
            isLocationRequiredOnlyOneTime = updateLokasiSekaliSaja
        )
        airLocation?.start()
    }

    // Menggambar banyak garis (Polyline)
    private fun drawPolyline() {
        val baseLat = if (lat != 0.0) lat else lokasiGriyaRias.latitude
        val baseLng = if (lng != 0.0) lng else lokasiGriyaRias.longitude

        val polyline = Polyline()
        arrayOverlay.add(polyline)
        polyline.color = Color.BLUE
        polyline.width = 10f
        polyline.outlinePaint.strokeJoin = Paint.Join.ROUND

        val points = listOf(
            GeoPoint(baseLat, baseLng),
            GeoPoint(baseLat, baseLng + 0.00200),
            GeoPoint(baseLat + 0.00200, baseLng + 0.00200),
            GeoPoint(baseLat + 0.00200, baseLng - 0.00200),
            GeoPoint(baseLat - 0.00200, baseLng - 0.00200),
            GeoPoint(baseLat - 0.00200, baseLng + 0.00200),
            GeoPoint(baseLat - 0.00050, baseLng + 0.00200)
        )

        polyline.setPoints(points)
        map.overlays.add(polyline)
        map.invalidate()

        val bbox = polyline.bounds
        if (bbox != null) {
            map.zoomToBoundingBox(bbox, true, 120)
        }
    }

    // Menggambar area dengan banyak sudut (Polygon) di sekitar Griya Rias Elly Jr
    private fun drawPolygon() {
        val polygon = Polygon()
        arrayOverlay.add(polygon)

        val pLat = lokasiGriyaRias.latitude
        val pLng = lokasiGriyaRias.longitude

        val points = listOf(
            GeoPoint(pLat + 0.00200, pLng + 0.00200),
            GeoPoint(pLat + 0.00200, pLng - 0.00200),
            GeoPoint(pLat - 0.00200, pLng - 0.00200),
            GeoPoint(pLat - 0.00200, pLng + 0.00200)
        )

        polygon.points = points
        polygon.setFillColor(Color.argb(110, 0, 200, 83))
        polygon.setStrokeColor(Color.rgb(0, 100, 0))
        polygon.setStrokeWidth(5f)

        map.overlays.add(polygon)
        map.invalidate()

        val bbox = polygon.bounds
        if (bbox != null) {
            map.zoomToBoundingBox(bbox, true, 120)
        }
    }

    // Menggambar rute antar dua lokasi menggunakan OSRMRoadManager
    private fun drawRoute(startPoint: GeoPoint, endPoint: GeoPoint, namaTujuan: String) {
        b.txInfo.text = "Menghitung rute perjalanan..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val roadManager: RoadManager = OSRMRoadManager(
                    map.context,
                    "wardhani.galuh/project_griyarias/v1.0"
                )
                val waypoints = ArrayList<GeoPoint>().apply {
                    add(startPoint)
                    add(endPoint)
                }

                val road: Road? = roadManager.getRoad(waypoints)

                withContext(Dispatchers.Main) {
                    if (road != null && road.mStatus == Road.STATUS_OK) {
                        val jarak = "${String.format(Locale.US, "%.2f", road.mLength)} km"
                        var detik = road.mDuration.toLong()
                        val jam = detik / 3600
                        val menit = (detik % 3600) / 60
                        detik %= 60

                        b.txInfo.text =
                            "Jarak tempuh $jarak, durasi $jam jam $menit menit $detik detik"

                        val rutePolyline: Polyline = RoadManager.buildRoadOverlay(road)
                        arrayOverlay.add(rutePolyline)
                        rutePolyline.color = Color.rgb(228, 0, 92)
                        rutePolyline.width = 10f
                        map.overlays.add(rutePolyline)

                        val marker = Marker(map)
                        marker.position = endPoint
                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        marker.snippet = "${endPoint.latitude}, ${endPoint.longitude}"
                        marker.title = namaTujuan
                        map.overlays.add(marker)
                        arrayOverlay.add(marker)

                        map.invalidate()

                        val bbox = rutePolyline.bounds
                        if (bbox != null) {
                            map.zoomToBoundingBox(bbox, true, 60)
                        }
                    } else {
                        b.txInfo.text = "Gagal mendapatkan rute perjalanan."
                        Toast.makeText(
                            map.context,
                            "Gagal mendapatkan rute perjalanan.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    b.txInfo.text = "Error rute: ${e.message}"
                }
            }
        }
    }

    // Menampilkan lokasi saya, kompas, dan lokasi Griya Rias Elly Jr
    private fun drawMap() {
        for (i in arrayFxdOverlay.size - 1 downTo 0) {
            map.overlays.remove(arrayFxdOverlay[i])
        }
        arrayFxdOverlay.clear()

        // Tambahkan Kompas
        val compass = CompassOverlay(
            applicationContext,
            InternalCompassOrientationProvider(applicationContext),
            map
        )
        compass.enableCompass()
        map.overlays.add(compass)
        arrayFxdOverlay.add(compass)

        // Tambahkan Lokasi Saya (GPS)
        val gps = GpsMyLocationProvider(applicationContext)
        val me = MyLocationNewOverlay(gps, map)
        me.enableMyLocation()
        map.overlays.add(me)
        arrayFxdOverlay.add(me)

        // Marker Utama Griya Rias Elly Jr
        val markerGriya = Marker(map)
        markerGriya.position = lokasiGriyaRias
        markerGriya.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        markerGriya.title = "Griya Rias Elly Jr"
        markerGriya.snippet = "Doko, Kec. Ngasem, Kab. Kediri"
        markerGriya.icon = ContextCompat.getDrawable(
            this,
            org.osmdroid.library.R.drawable.marker_default
        )
        map.overlays.add(markerGriya)
        arrayFxdOverlay.add(markerGriya)
        markerGriya.showInfoWindow()

        val focusPoint = if (lat != 0.0 && lng != 0.0) GeoPoint(lat, lng) else lokasiGriyaRias
        map.controller.setZoom(16.0)
        map.controller.animateTo(focusPoint)
        map.invalidate()
    }

    // Pencarian lokasi tujuan menggunakan Geocoder
    private fun cariLokasi(query: String) {
        if (query.isBlank()) {
            Toast.makeText(this, "Masukkan nama lokasi tujuan!", Toast.LENGTH_SHORT).show()
            return
        }

        val startPoint = if (lat != 0.0 && lng != 0.0) {
            GeoPoint(lat, lng)
        } else {
            Toast.makeText(
                this,
                "Lokasi GPS belum aktif, silakan aktifkan GPS lalu tekan Refresh",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val geoCoder = Geocoder(this@InfoAplikasiActivity, Locale("id", "ID"))
                @Suppress("DEPRECATION")
                val arrAlamat = geoCoder.getFromLocationName(query, 5)

                withContext(Dispatchers.Main) {
                    if (!arrAlamat.isNullOrEmpty()) {
                        val alamatTujuan = arrAlamat[0]
                        val endPoint = GeoPoint(alamatTujuan.latitude, alamatTujuan.longitude)
                        b.txTujuan.text = String.format(
                            Locale.US,
                            "Lat = %.6f, Lng = %.6f",
                            alamatTujuan.latitude,
                            alamatTujuan.longitude
                        )
                        drawRoute(startPoint, endPoint, query)
                    } else {
                        Toast.makeText(
                            this@InfoAplikasiActivity,
                            "Lokasi '$query' tidak ditemukan",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@InfoAplikasiActivity,
                        "Gagal mencari lokasi: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun showLogoOptions(anchorView: View) {
        val popup = PopupMenu(this, anchorView)
        popup.menu.add("Tentang Griya Wedding")
        popup.menu.add("Maps Griya Wedding")

        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Tentang Griya Wedding" -> {
                    tampilkanTentang()
                    true
                }
                "Maps Griya Wedding" -> {
                    tampilkanPetaOsm()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun tampilkanTentang() {
        b.cvMap.visibility = View.GONE
        b.cvTentang.visibility = View.VISIBLE
        b.scrollViewInfo.post {
            b.scrollViewInfo.smoothScrollTo(0, b.cvTentang.top)
        }
    }

    private fun tampilkanPetaOsm() {
        b.cvTentang.visibility = View.GONE
        b.cvMap.visibility = View.VISIBLE
        b.tvMapLabel.visibility = View.VISIBLE
        startAirLocation()

        map.post {
            drawMap()
            b.scrollViewInfo.smoothScrollTo(0, b.cvMap.top)
        }
    }

    private fun openWebView(url: String) {
        FragmentWebView.url = url
        b.frameLayoutWebView.visibility = View.GONE

        val ft = supportFragmentManager.beginTransaction()
        if (fragmentWebView.isAdded) {
            ft.remove(fragmentWebView).commitNow()
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.frameLayoutWebView, fragmentWebView)
            .commit()

        b.frameLayoutWebView.visibility = View.VISIBLE
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.btnInstagram -> {
                openWebView("https://www.instagram.com/elly_rudiana")
            }
            R.id.btnTiktok -> {
                openWebView("https://www.tiktok.com/@elly_rudiana")
            }
            R.id.chip -> {
                updateLokasiSekaliSaja = updateLokasiSekaliSaja.not()
                startAirLocation()
                drawMap()
            }
            R.id.btnCari -> {
                val tujuan = b.edTujuan.text.toString().trim()
                cariLokasi(tujuan)
            }
            R.id.btnRuteGriyaRias -> {
                if (lat == 0.0 && lng == 0.0) {
                    Toast.makeText(
                        this,
                        "Menunggu koordinat GPS, tekan Refresh jika belum muncul",
                        Toast.LENGTH_SHORT
                    ).show()
                    startAirLocation()
                } else {
                    b.edTujuan.setText("Griya Rias Elly Jr")
                    b.txTujuan.text = String.format(
                        Locale.US,
                        "Lat = %.6f, Lng = %.6f",
                        lokasiGriyaRias.latitude,
                        lokasiGriyaRias.longitude
                    )
                    drawRoute(GeoPoint(lat, lng), lokasiGriyaRias, "Griya Rias Elly Jr")
                }
            }
            R.id.fabPolyline -> {
                drawPolyline()
            }
            R.id.fabPolygon -> {
                drawPolygon()
            }
            R.id.fabDelete -> {
                for (i in arrayOverlay.size - 1 downTo 0) {
                    map.overlays.remove(arrayOverlay[i])
                }
                arrayOverlay.clear()
                b.txInfo.text = "Overlay dihapus"
                map.invalidate()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (b.frameLayoutWebView.isVisible) {
            if (fragmentWebView.b.webV.canGoBack()) {
                fragmentWebView.b.webV.goBack()
            } else {
                b.frameLayoutWebView.visibility = View.GONE
            }
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        map.onDetach()
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        @Suppress("DEPRECATION")
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        airLocation?.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        airLocation?.onActivityResult(requestCode, resultCode, data)
    }
}