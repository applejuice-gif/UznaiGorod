package com.example.uznaigorod

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.*
import kotlinx.coroutines.launch
import java.util.Calendar

class RouteTrackingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ROUTE_ID = "route_id"
        private const val LOCATION_PERMISSION_REQUEST = 1001
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var route: RouteData
    private lateinit var db: AppDatabase
    private lateinit var webView: WebView

    private var currentPointIndex = 0
    private var totalDistanceTraveled = 0f
    private var lastLocation: Location? = null
    private var startTimeMs = 0L
    private var startHour = 0

    private lateinit var tvPointName: TextView
    private lateinit var tvPointDesc: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvTimer: TextView
    private lateinit var tvDistance: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnImHere: Button

    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            updateTimerDisplay()
            timerHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        val routeId = intent.getIntExtra(EXTRA_ROUTE_ID, 1)
        route = Routes.all.first { it.id == routeId }
        db = AppDatabase.getInstance(this)
        startTimeMs = System.currentTimeMillis()
        startHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        setupUI()
        timerHandler.postDelayed(timerRunnable, 1000)
        checkLocationPermission()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupUI() {
        val statusBarHeight = getStatusBarHeight()
        val root = FrameLayout(this).apply {
            setBackgroundColor(0xFFF5F5F5.toInt())
        }

        webView = WebView(this).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        webView.loadDataWithBaseURL(
            "https://tile.openstreetmap.org",
            buildNavMapHtml(),
            "text/html", "UTF-8", null
        )
        root.addView(webView)
        root.addView(buildHeader(statusBarHeight))
        root.addView(buildBottomPanel())

        setContentView(root)
    }

    private fun buildHeader(statusBarHeight: Int): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xF01B5E20.toInt())
            }
            setPadding(16.dp, statusBarHeight + 8.dp, 16.dp, 12.dp)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val btnBack = ImageButton(this).apply {
            setImageResource(R.drawable.ic_arrow_back)
            setBackgroundResource(android.R.color.transparent)
            imageTintList = android.content.res.ColorStateList.valueOf(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(40.dp, 40.dp)
            setOnClickListener { confirmExit() }
        }

        val tvTitle = TextView(this).apply {
            text = route.title
            textSize = 17f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = 8.dp }
        }

        row1.addView(btnBack)
        row1.addView(tvTitle)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = route.points.size
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(0xFF69F0AE.toInt())
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0x44FFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 8.dp
            ).apply { topMargin = 8.dp }
        }

        tvProgress = TextView(this).apply {
            text = "Точка 1 из ${route.points.size}"
            textSize = 12f
            setTextColor(0xCCFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 2.dp }
        }

        val statsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 6.dp }
        }

        tvTimer = TextView(this).apply {
            text = "⏱ 00:00"
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        tvDistance = TextView(this).apply {
            text = "🚶 0.0 км"
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        statsRow.addView(tvTimer)
        statsRow.addView(tvDistance)

        header.addView(row1)
        header.addView(progressBar)
        header.addView(tvProgress)
        header.addView(statsRow)
        return header
    }

    private fun buildBottomPanel(): View {
        val navBarHeight = getNavBarHeight()

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFFFFFFF.toInt())
            setPadding(16.dp, 14.dp, 16.dp, 14.dp + navBarHeight)
            elevation = 20f
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        tvPointName = TextView(this).apply {
            text = route.points[0].name
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF1A1A1A.toInt())
        }

        tvPointDesc = TextView(this).apply {
            text = route.points[0].description
            textSize = 13f
            setTextColor(0xFF777777.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 2.dp }
        }

        tvStatus = TextView(this).apply {
            text = "🔍 Ищем местоположение..."
            textSize = 13f
            setTextColor(0xFF555555.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 6.dp }
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 12.dp }
        }

        // Кнопка всегда активна
        btnImHere = Button(this).apply {
            text = "📍 Я здесь!"
            setBackgroundColor(ContextCompat.getColor(this@RouteTrackingActivity, R.color.green_primary))
            setTextColor(0xFFFFFFFF.toInt())
            isEnabled = true
            alpha = 1f
            layoutParams = LinearLayout.LayoutParams(0, 52.dp, 1f).apply { marginEnd = 8.dp }
            setOnClickListener { onImHereClicked() }
        }

        val btnFinish = Button(this).apply {
            text = "Завершить"
            setBackgroundColor(0xFFEEEEEE.toInt())
            setTextColor(0xFF333333.toInt())
            layoutParams = LinearLayout.LayoutParams(0, 52.dp, 1f)
            setOnClickListener { confirmFinish() }
        }

        btnRow.addView(btnImHere)
        btnRow.addView(btnFinish)

        panel.addView(tvPointName)
        panel.addView(tvPointDesc)
        panel.addView(tvStatus)
        panel.addView(btnRow)
        return panel
    }

    private fun buildNavMapHtml(): String {
        val pts = route.points
        val centerLat = pts.map { it.latitude }.average()
        val centerLon = pts.map { it.longitude }.average()

        val pointsJson = pts.mapIndexed { i, p ->
            """{"lat":${p.latitude},"lon":${p.longitude},"name":"${p.name.replace("\"", "&quot;")}","num":${i + 1}}"""
        }.joinToString(",")

        val osrmCoords = pts.joinToString(";") { "${it.longitude},${it.latitude}" }

        return """<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
*{margin:0;padding:0;box-sizing:border-box}
html,body,#map{width:100%;height:100%}
.pin{width:32px;height:32px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:#fff;font-weight:700;font-size:13px;font-family:sans-serif;border:2px solid white;box-shadow:0 2px 6px rgba(0,0,0,.4);}
.pin.done{background:#9E9E9E}
.pin.active{background:#FF6F00;width:38px;height:38px;font-size:15px;border:3px solid white}
.pin.upcoming{background:#2E7D32}
.user-dot{width:18px;height:18px;background:#1565C0;border:3px solid white;border-radius:50%;box-shadow:0 2px 8px rgba(0,0,0,.5);}
.leaflet-popup-content-wrapper{border-radius:12px}
.leaflet-popup-content{font-family:sans-serif;font-size:13px;font-weight:600;margin:8px 12px}
</style>
</head>
<body>
<div id="map"></div>
<script>
var map = L.map('map',{center:[$centerLat,$centerLon],zoom:15,zoomControl:false});
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,crossOrigin:true}).addTo(map);
var pts = [$pointsJson];
var currentIdx = 0;
var routeLayer = null;
var markers = [];
pts.forEach(function(p,i){
  var cls = i===0 ? 'active' : 'upcoming';
  var icon = L.divIcon({className:'',html:'<div class="pin '+cls+'">'+p.num+'</div>',iconSize:[38,38],iconAnchor:[19,19],popupAnchor:[0,-22]});
  markers.push(L.marker([p.lat,p.lon],{icon:icon}).addTo(map).bindPopup('<b>'+p.num+'. '+p.name+'</b>'));
});
var userMarker=null,userLat=null,userLon=null,rerouteTimeout=null,lastRerouteLat=null,lastRerouteLon=null;
function buildRoute(fromLat,fromLon){
  if(currentIdx>=pts.length)return;
  var remaining=pts.slice(currentIdx);
  var coords=fromLon+','+fromLat;
  remaining.forEach(function(p){coords+=';'+p.lon+','+p.lat;});
  fetch('https://router.project-osrm.org/route/v1/foot/'+coords+'?overview=full&geometries=geojson')
    .then(function(r){return r.json();})
    .then(function(data){
      if(data.code==='Ok'&&data.routes.length>0){
        if(routeLayer){map.removeLayer(routeLayer);}
        routeLayer=L.geoJSON(data.routes[0].geometry,{style:{color:'#2E7D32',weight:5,opacity:.85,lineJoin:'round',lineCap:'round'}}).addTo(map);
      }else{fallbackRoute(fromLat,fromLon);}
    }).catch(function(){fallbackRoute(fromLat,fromLon);});
}
function fallbackRoute(fromLat,fromLon){
  if(routeLayer){map.removeLayer(routeLayer);}
  var lls=[[fromLat,fromLon]].concat(pts.slice(currentIdx).map(function(p){return[p.lat,p.lon];}));
  routeLayer=L.polyline(lls,{color:'#2E7D32',weight:5,opacity:.85,dashArray:'8,6'}).addTo(map);
}
var lls=pts.map(function(p){return[p.lat,p.lon];});
map.fitBounds(L.latLngBounds(lls),{padding:[60,60]});
buildRoute(pts[0].lat,pts[0].lon);
function updateUserLocation(lat,lon){
  userLat=lat;userLon=lon;
  var pos=[lat,lon];
  if(userMarker===null){
    var ui=L.divIcon({className:'',html:'<div class="user-dot"></div>',iconSize:[18,18],iconAnchor:[9,9]});
    userMarker=L.marker(pos,{icon:ui,zIndexOffset:1000}).addTo(map);
    buildRoute(lat,lon);lastRerouteLat=lat;lastRerouteLon=lon;
  }else{userMarker.setLatLng(pos);}
  map.panTo(pos,{animate:true,duration:0.5});
  if(lastRerouteLat!==null){
    var dlat=lat-lastRerouteLat,dlon=lon-lastRerouteLon;
    if(Math.sqrt(dlat*dlat+dlon*dlon)*111000>50){
      if(rerouteTimeout){clearTimeout(rerouteTimeout);}
      rerouteTimeout=setTimeout(function(){buildRoute(lat,lon);lastRerouteLat=lat;lastRerouteLon=lon;},10000);
    }
  }
}
function markPointDone(idx){
  currentIdx=idx+1;
  markers[idx].setIcon(L.divIcon({className:'',html:'<div class="pin done">'+pts[idx].num+'</div>',iconSize:[32,32],iconAnchor:[16,16]}));
  if(currentIdx<pts.length){
    markers[currentIdx].setIcon(L.divIcon({className:'',html:'<div class="pin active">'+pts[currentIdx].num+'</div>',iconSize:[38,38],iconAnchor:[19,19]}));
    if(userLat!==null){buildRoute(userLat,userLon);}
  }
}
</script>
</body>
</html>"""
    }

    private fun updateTimerDisplay() {
        val elapsed = System.currentTimeMillis() - startTimeMs
        val totalSec = (elapsed / 1000).toInt()
        val min = totalSec / 60
        val sec = totalSec % 60
        tvTimer.text = "⏱ %02d:%02d".format(min, sec)
        val km = totalDistanceTraveled / 1000f
        tvDistance.text = "🚶 %.1f км".format(km)
    }

    private fun updateMapLocation(lat: Double, lon: Double) {
        webView.post { webView.evaluateJavascript("updateUserLocation($lat, $lon);", null) }
    }

    private fun markMapPointDone(index: Int) {
        webView.post { webView.evaluateJavascript("markPointDone($index);", null) }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            startTracking()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST &&
            grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startTracking()
        } else {
            Toast.makeText(this, "GPS недоступен, но вы можете нажимать «Я здесь!» вручную", Toast.LENGTH_LONG).show()
        }
    }

    private fun startTracking() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { onNewLocation(it) }
            }
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
            .setMinUpdateDistanceMeters(5f)
            .build()

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            tvStatus.text = "📡 GPS активен — идите к точке"
        }
    }

    private fun onNewLocation(location: Location) {
        lastLocation?.let { totalDistanceTraveled += it.distanceTo(location) }
        lastLocation = location
        updateMapLocation(location.latitude, location.longitude)

        if (currentPointIndex >= route.points.size) return

        val target = route.points[currentPointIndex]
        val targetLoc = Location("").apply {
            latitude = target.latitude
            longitude = target.longitude
        }
        val dist = location.distanceTo(targetLoc)
        val distText = if (dist >= 1000) "%.1f км".format(dist / 1000) else "${dist.toInt()} м"
        tvStatus.text = "🧭 До точки: $distText"
    }

    private fun onImHereClicked() {
        val point = route.points[currentPointIndex]
        if (point.question != null) {
            showQuestionDialog(point.question) {
                markMapPointDone(currentPointIndex)
                advanceToNextPoint()
            }
        } else {
            markMapPointDone(currentPointIndex)
            advanceToNextPoint()
        }
    }

    private fun showQuestionDialog(q: RouteQuestion, onDone: () -> Unit) {
        when (q.type) {
            QuestionType.CHOICE -> {
                val container = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(0xFFFFFFFF.toInt())
                }
                container.addView(TextView(this).apply {
                    text = q.question
                    textSize = 16f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(0xFF1A1A1A.toInt())
                    setLineSpacing(0f, 1.35f)
                    setPadding(24.dp, 20.dp, 24.dp, 12.dp)
                })
                val radioGroup = RadioGroup(this).apply {
                    orientation = RadioGroup.VERTICAL
                    setPadding(16.dp, 4.dp, 16.dp, 8.dp)
                }
                q.options.forEachIndexed { i, option ->
                    radioGroup.addView(RadioButton(this).apply {
                        text = "${"ABCD"[i]}. $option"
                        textSize = 15f
                        setTextColor(0xFF1A1A1A.toInt())
                        id = i
                        setPadding(4.dp, 12.dp, 4.dp, 12.dp)
                        buttonTintList = android.content.res.ColorStateList.valueOf(
                            ContextCompat.getColor(this@RouteTrackingActivity, R.color.green_primary)
                        )
                    })
                }
                container.addView(radioGroup)

                val dialog = AlertDialog.Builder(this)
                    .setView(container)
                    .setCancelable(false)
                    .setPositiveButton("Ответить", null)
                    .create()

                dialog.setOnShowListener {
                    dialog.window?.setBackgroundDrawable(
                        android.graphics.drawable.ColorDrawable(0xFFFFFFFF.toInt())
                    )
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                        setTextColor(ContextCompat.getColor(this@RouteTrackingActivity, R.color.green_primary))
                        setOnClickListener {
                            val sel = radioGroup.checkedRadioButtonId
                            if (sel == -1) {
                                Toast.makeText(this@RouteTrackingActivity, "Выберите вариант", Toast.LENGTH_SHORT).show()
                                return@setOnClickListener
                            }
                            dialog.dismiss()
                            showFactDialog(sel == q.correctOptionIndex, q.options[q.correctOptionIndex], q.fact, onDone)
                        }
                    }
                }
                dialog.show()
            }

            QuestionType.NUMBER -> {
                val container = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(0xFFFFFFFF.toInt())
                    setPadding(24.dp, 20.dp, 24.dp, 16.dp)
                }
                container.addView(TextView(this).apply {
                    text = q.question
                    textSize = 16f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(0xFF1A1A1A.toInt())
                    setLineSpacing(0f, 1.35f)
                })
                val et = EditText(this).apply {
                    hint = "Введите число"
                    inputType = android.text.InputType.TYPE_CLASS_NUMBER
                    textSize = 16f
                    setTextColor(0xFF1A1A1A.toInt())
                    setHintTextColor(0xFF999999.toInt())
                    setPadding(12.dp, 12.dp, 12.dp, 12.dp)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 16.dp }
                }
                container.addView(et)

                val dialog = AlertDialog.Builder(this)
                    .setView(container)
                    .setCancelable(false)
                    .setPositiveButton("Ответить", null)
                    .create()

                dialog.setOnShowListener {
                    dialog.window?.setBackgroundDrawable(
                        android.graphics.drawable.ColorDrawable(0xFFFFFFFF.toInt())
                    )
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                        setTextColor(ContextCompat.getColor(this@RouteTrackingActivity, R.color.green_primary))
                        setOnClickListener {
                            val input = et.text.toString().trim()
                            if (input.isEmpty()) {
                                Toast.makeText(this@RouteTrackingActivity, "Введите число", Toast.LENGTH_SHORT).show()
                                return@setOnClickListener
                            }
                            dialog.dismiss()
                            val answer = input.toIntOrNull() ?: 0
                            showFactDialog(
                                Math.abs(answer - q.correctNumber) <= q.numberTolerance,
                                q.correctNumber.toString(), q.fact, onDone
                            )
                        }
                    }
                }
                dialog.show()
            }
        }
    }

    private fun showFactDialog(isCorrect: Boolean, correctAnswer: String, fact: String, onDone: () -> Unit) {
        val scrollView = ScrollView(this).apply { isFillViewport = true }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFFFFFFF.toInt())
            setPadding(24.dp, 20.dp, 24.dp, 8.dp)
        }

        card.addView(TextView(this).apply {
            text = if (isCorrect) "✅ Правильно!" else "❌ Неверно. Правильный ответ: $correctAnswer"
            textSize = 17f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(if (isCorrect) 0xFF2E7D32.toInt() else 0xFFC62828.toInt())
        })

        card.addView(View(this).apply {
            setBackgroundColor(0xFFEEEEEE.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1.dp
            ).apply { setMargins(0, 14.dp, 0, 14.dp) }
        })

        card.addView(TextView(this).apply {
            text = "💡 Интересный факт:"
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF555555.toInt())
        })

        card.addView(TextView(this).apply {
            text = fact
            textSize = 15f
            setTextColor(0xFF1A1A1A.toInt())
            setLineSpacing(0f, 1.4f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 8.dp }
        })

        scrollView.addView(card)

        AlertDialog.Builder(this)
            .setView(scrollView)
            .setCancelable(false)
            .setPositiveButton("Продолжить") { _, _ -> onDone() }
            .show()
    }

    private fun advanceToNextPoint() {
        currentPointIndex++
        progressBar.progress = currentPointIndex
        tvProgress.text = "Точка $currentPointIndex из ${route.points.size}"

        if (currentPointIndex >= route.points.size) {
            finishRoute(completed = true)
        } else {
            val next = route.points[currentPointIndex]
            tvPointName.text = next.name
            tvPointDesc.text = next.description
            tvStatus.text = "🚶 Идите к следующей точке"
        }
    }

    private fun confirmFinish() {
        AlertDialog.Builder(this)
            .setTitle("Завершить маршрут?")
            .setMessage("Вы прошли $currentPointIndex из ${route.points.size} точек.")
            .setPositiveButton("Завершить") { _, _ -> finishRoute(completed = false) }
            .setNegativeButton("Продолжить", null)
            .show()
    }

    private fun confirmExit() {
        AlertDialog.Builder(this)
            .setTitle("Выйти?")
            .setMessage("Прогресс маршрута не будет сохранён.")
            .setPositiveButton("Выйти") { _, _ -> finish() }
            .setNegativeButton("Остаться", null)
            .show()
    }

    private fun finishRoute(completed: Boolean) {
        stopTracking()
        val ratio = currentPointIndex.toFloat() / route.points.size
        val earnedXp = (route.xpReward * ratio).toInt()
        val earnedKm = totalDistanceTraveled / 1000f
        val durationMinutes = ((System.currentTimeMillis() - startTimeMs) / 60_000).toInt().coerceAtLeast(1)
        val isWinter = Calendar.getInstance().get(Calendar.MONTH).let { it == 11 || it <= 1 }

        lifecycleScope.launch {
            val dao = db.userProfileDao()
            val profile = dao.getProfile() ?: UserProfileEntity()
            val updated = profile.copy(
                xpCurrent = profile.xpCurrent + earnedXp,
                routesDone = profile.routesDone + 1,
                kmTotal = profile.kmTotal + earnedKm,
                minutesSpent = profile.minutesSpent + durationMinutes,
                lastRouteTimestamp = System.currentTimeMillis()
            ).withCompletedRoute(route.id)

            val newAchievements = AchievementConfig.checkAfterRoute(
                profile = updated,
                completedRoute = route,
                startHour = startHour,
                isWinter = isWinter
            )
            var finalProfile = updated
            newAchievements.forEach { finalProfile = finalProfile.withUnlocked(it) }
            dao.saveProfile(finalProfile)

            runOnUiThread {
                showResultDialog(earnedXp, earnedKm, durationMinutes, newAchievements, completed)
            }
        }
    }

    private fun showResultDialog(
        xp: Int,
        km: Float,
        minutes: Int,
        newAchievements: List<Int>,
        completed: Boolean
    ) {
        val title = if (completed) "🎉 Маршрут завершён!" else "Маршрут завершён досрочно"
        val achievementsText = if (newAchievements.isNotEmpty())
            "\n\n🏅 Новые достижения:\n" + newAchievements.joinToString("\n") {
                val a = AchievementConfig.all[it]; "${a.emoji} ${a.title}"
            } else ""
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("Получено XP: +$xp\nПройдено: %.1f км\nВремя: $minutes мин$achievementsText".format(km))
            .setPositiveButton("Отлично!") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    private fun stopTracking() {
        if (::fusedLocationClient.isInitialized && ::locationCallback.isInitialized)
            fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTracking()
        timerHandler.removeCallbacks(timerRunnable)
    }

    private fun getStatusBarHeight(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private fun getNavBarHeight(): Int {
        val resourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()
}