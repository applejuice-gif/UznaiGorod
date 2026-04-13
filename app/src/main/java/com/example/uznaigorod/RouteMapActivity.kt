package com.example.uznaigorod

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

class RouteMapActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ROUTE_ID = "route_id"
    }

    private lateinit var webView: WebView
    private lateinit var route: RouteData

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        val routeId = intent.getIntExtra(EXTRA_ROUTE_ID, 1)
        route = Routes.all.first { it.id == routeId }

        setupUI()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupUI() {
        val root = FrameLayout(this)

        webView = WebView(this).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                // Разрешаем смешанный контент (http внутри https)
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }
            // Полностью разрешаем все переходы
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Загружаем HTML напрямую — Leaflet грузится с CDN
        webView.loadDataWithBaseURL(
            "https://tile.openstreetmap.org",
            buildMapHtml(),
            "text/html",
            "UTF-8",
            null
        )

        root.addView(webView)
        root.addView(buildHeader())
        root.addView(buildBottomPanel())

        setContentView(root)
    }

    private fun buildMapHtml(): String {
        val points = route.points
        val centerLat = points.map { it.latitude }.average()
        val centerLon = points.map { it.longitude }.average()

        val pointsJson = points.mapIndexed { i, p ->
            """{"lat":${p.latitude},"lon":${p.longitude},"name":"${p.name.replace("\"","&quot;")}","num":${i+1}}"""
        }.joinToString(",")

        // Строим строку координат для OSRM: lon,lat;lon,lat;...
        val osrmCoords = points.joinToString(";") { "${it.longitude},${it.latitude}" }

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
.pin{
  width:36px;height:36px;
  background:#2E7D32;
  border:3px solid #fff;
  border-radius:50%;
  display:flex;align-items:center;justify-content:center;
  color:#fff;font-weight:700;font-size:14px;font-family:sans-serif;
  box-shadow:0 2px 8px rgba(0,0,0,.4);
}
.leaflet-popup-content-wrapper{border-radius:14px;box-shadow:0 4px 20px rgba(0,0,0,.15)}
.leaflet-popup-content{font-family:sans-serif;font-size:14px;font-weight:600;color:#1a1a1a;margin:10px 14px}
#loading{
  position:absolute;top:50%;left:50%;transform:translate(-50%,-50%);
  background:white;border-radius:14px;padding:16px 24px;
  font-family:sans-serif;font-size:14px;font-weight:600;color:#333;
  box-shadow:0 4px 20px rgba(0,0,0,.2);z-index:1000;
}
</style>
</head>
<body>
<div id="map"></div>
<div id="loading">🗺 Строим маршрут...</div>
<script>
var map = L.map('map',{center:[$centerLat,$centerLon],zoom:15,zoomControl:true});

L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{
  attribution:'© OpenStreetMap',
  maxZoom:19,
  crossOrigin:true
}).addTo(map);

var pts = [$pointsJson];
var routeLayer = null;

// Добавляем метки точек
pts.forEach(function(p){
  var icon = L.divIcon({
    className:'',
    html:'<div class="pin">'+p.num+'</div>',
    iconSize:[36,36],iconAnchor:[18,18],popupAnchor:[0,-22]
  });
  L.marker([p.lat,p.lon],{icon:icon}).addTo(map).bindPopup('<b>'+p.num+'. '+p.name+'</b>');
});

// Запрашиваем реальный пешеходный маршрут через OSRM
var osrmUrl = 'https://router.project-osrm.org/route/v1/foot/$osrmCoords?overview=full&geometries=geojson';

fetch(osrmUrl)
  .then(function(r){ return r.json(); })
  .then(function(data){
    document.getElementById('loading').style.display = 'none';
    if(data.code === 'Ok' && data.routes && data.routes.length > 0){
      var geojson = data.routes[0].geometry;
      routeLayer = L.geoJSON(geojson, {
        style: {color:'#2E7D32', weight:5, opacity:0.85, lineJoin:'round', lineCap:'round'}
      }).addTo(map);
      map.fitBounds(routeLayer.getBounds(), {padding:[70,70]});
    } else {
      // Если OSRM не ответил — рисуем прямую линию как запасной вариант
      var lls = pts.map(function(p){return [p.lat,p.lon];});
      routeLayer = L.polyline(lls,{color:'#2E7D32',weight:5,opacity:.85}).addTo(map);
      map.fitBounds(L.latLngBounds(lls),{padding:[70,70]});
    }
  })
  .catch(function(){
    document.getElementById('loading').style.display = 'none';
    // Запасной вариант — прямая линия
    var lls = pts.map(function(p){return [p.lat,p.lon];});
    routeLayer = L.polyline(lls,{color:'#2E7D32',weight:5,opacity:.85}).addTo(map);
    map.fitBounds(L.latLngBounds(lls),{padding:[70,70]});
  });
</script>
</body>
</html>"""
    }

    private fun buildHeader(): View {
        val statusBarHeight = getStatusBarHeight()
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12.dp, statusBarHeight + 8.dp, 12.dp, 8.dp)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xDD1B5E20.toInt())
            }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val btnBack = ImageButton(this).apply {
            setImageResource(R.drawable.ic_arrow_back)
            setBackgroundResource(android.R.color.transparent)
            imageTintList = android.content.res.ColorStateList.valueOf(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(44.dp, 44.dp)
            setOnClickListener { finish() }
        }
        val tvTitle = TextView(this).apply {
            text = route.title
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = 8.dp }
        }
        header.addView(btnBack)
        header.addView(tvTitle)
        return header
    }

    private fun buildBottomPanel(): View {
        val navBarHeight = getNavBarHeight()
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFFFFFFF.toInt())
            setPadding(16.dp, 16.dp, 16.dp, (16 + navBarHeight / resources.displayMetrics.density.toInt()).dp)
            elevation = 16f
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        val infoRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12.dp }
        }
        fun chip(text: String, bg: Int, tc: Int) = TextView(this).apply {
            this.text = text; textSize = 13f; setTextColor(tc)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(bg); cornerRadius = 20.dp.toFloat()
            }
            setPadding(12.dp, 6.dp, 12.dp, 6.dp)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = 8.dp }
        }
        infoRow.addView(chip("📍 ${route.points.size} точек", 0xFFE8F5E9.toInt(), 0xFF2E7D32.toInt()))
        infoRow.addView(chip("🚶 ${route.distanceKm} км",     0xFFE3F2FD.toInt(), 0xFF1565C0.toInt()))
        infoRow.addView(chip("⭐ +${route.xpReward} XP",      0xFFFFF8E1.toInt(), 0xFFF57F17.toInt()))

        // Описание маршрута
        val tvDesc = TextView(this).apply {
            text = route.description
            textSize = 13f
            setTextColor(0xFF666666.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12.dp }
        }


        val btnStart = TextView(this).apply {
            text = "🚀 Начать маршрут"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@RouteMapActivity, R.color.green_primary))
                cornerRadius = 24.dp.toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 52.dp
            )
            setOnClickListener {
                startActivity(Intent(this@RouteMapActivity, RouteTrackingActivity::class.java).apply {
                    putExtra(RouteTrackingActivity.EXTRA_ROUTE_ID, route.id)
                })
            }
        }

        panel.addView(infoRow)
        panel.addView(tvDesc)
        panel.addView(btnStart)
        return panel
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    private fun getStatusBarHeight(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()
    private fun getNavBarHeight(): Int {
        val resourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }
}