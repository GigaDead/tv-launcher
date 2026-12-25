package dev.nova.tv

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val launcherApps: LauncherApps
        get() = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps

    private lateinit var clock: TextView
    private lateinit var date: TextView
    private lateinit var wallpaperView: ImageView
    private lateinit var appRail: LinearLayout
    private lateinit var libraryPanel: LinearLayout
    private lateinit var libraryScroll: ScrollView
    private var libraryOpen = false

    private val tick = object : Runnable {
        override fun run() {
            val now = Date()
            clock.text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
            date.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
            handler.postDelayed(this, 15_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        setContentView(buildHome())
        loadWallpaper()
        tick.run()
        refreshApps()
    }

    override fun onResume() {
        super.onResume()
        if (::appRail.isInitialized) refreshApps()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun buildHome(): View {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(13, 15, 19))
            isFocusableInTouchMode = true
        }

        wallpaperView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.rgb(17, 19, 24))
            contentDescription = "NOVA wallpaper"
        }
        root.addView(wallpaperView, FrameLayout.LayoutParams(-1, -1))

        val shade = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x55060910, 0x33060910, 0xCC060910.toInt(), 0xF2060910.toInt())
            )
        }
        root.addView(shade, FrameLayout.LayoutParams(-1, -1))

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(64), dp(38), dp(64), dp(34))
        }
        root.addView(page, FrameLayout.LayoutParams(-1, -1))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(text("N O V A", 18f, Color.WHITE, true).apply {
            letterSpacing = 0.16f
        })
        top.addView(text("   /   TV", 13f, 0xFFB7BBC5.toInt()).apply {
            letterSpacing = 0.12f
        })
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        top.addView(text("ANDROID TV  •  HOME", 11f, 0xFFB7BBC5.toInt()).apply {
            letterSpacing = 0.12f
        })
        page.addView(top)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(44), 0, dp(24))
        }
        clock = text("9:41", 88f, Color.WHITE, true).apply {
            letterSpacing = -0.04f
            includeFontPadding = false
        }
        date = text("", 20f, 0xFFE1E3E8.toInt()).apply {
            setPadding(dp(4), dp(4), 0, 0)
            letterSpacing = 0.03f
        }
        hero.addView(clock)
        hero.addView(date)
        page.addView(hero)

        page.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        val railHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(14))
        }
        railHeader.addView(text("YOUR APPS", 13f, Color.WHITE, true).apply {
            letterSpacing = 0.16f
        })
        railHeader.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        railHeader.addView(actionText("ALL APPS  ↗") {
            showLibrary()
        })
        page.addView(railHeader)

        val horizontal = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        appRail = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        horizontal.addView(appRail)
        page.addView(horizontal, LinearLayout.LayoutParams(-1, dp(116)))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(20), 0, 0)
        }
        bottom.addView(actionText("WALLPAPER") { chooseWallpaper() })
        bottom.addView(actionText("WI-FI") { openSettings(Settings.ACTION_WIFI_SETTINGS) }, LinearLayout.LayoutParams(-2, dp(44)).apply { marginStart = dp(12) })
        bottom.addView(actionText("BLUETOOTH") { openSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }, LinearLayout.LayoutParams(-2, dp(44)).apply { marginStart = dp(12) })
        bottom.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        bottom.addView(text("SELECT  OPEN     •     BACK  CLOSE", 10f, 0xFF9DA3AE.toInt()).apply {
            letterSpacing = 0.08f
        })
        page.addView(bottom)

        libraryPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(64), dp(48), dp(64), dp(40))
            background = GradientDrawable().apply {
                setColor(0xF20B0D12.toInt())
            }
            visibility = View.GONE
        }
        val libHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        libHeader.addView(text("APP LIBRARY", 26f, Color.WHITE, true))
        libHeader.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        libHeader.addView(actionText("CLOSE  ✕") { hideLibrary() })
        libraryPanel.addView(libHeader)
        libraryPanel.addView(text("All apps installed on this TV", 14f, 0xFFADB3BE.toInt()).apply {
            setPadding(0, dp(8), 0, dp(24))
        })
        libraryScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        libraryPanel.addView(libraryScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(libraryPanel, FrameLayout.LayoutParams(-1, -1))
        return root
    }

    private fun refreshApps() {
        if (!::appRail.isInitialized) return
        appRail.removeAllViews()
        val apps = installedApps()
        if (apps.isEmpty()) {
            appRail.addView(text("No launchable apps found", 16f, Color.WHITE))
            return
        }
        apps.forEach { info ->
            appRail.addView(appCard(info, compact = true), LinearLayout.LayoutParams(dp(190), dp(104)).apply {
                marginEnd = dp(14)
            })
        }
        if (libraryOpen) populateLibrary(apps)
    }

    private fun installedApps(): List<LauncherActivityInfo> =
        launcherApps.getActivityList(null, Process.myUserHandle())
            .filterNot { it.applicationInfo.packageName == packageName }
            .distinctBy { it.applicationInfo.packageName }
            .sortedBy { it.label.toString().lowercase(Locale.getDefault()) }

    private fun appCard(info: LauncherActivityInfo, compact: Boolean): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = glassBackground(false)
            setOnFocusChangeListener { view, focused ->
                view.background = glassBackground(focused)
                view.animate().scaleX(if (focused) 1.045f else 1f)
                    .scaleY(if (focused) 1.045f else 1f).setDuration(160).start()
                (view as? ViewGroup)?.getChildAt(1)?.let { child ->
                    (child as? TextView)?.setTextColor(if (focused) Color.BLACK else Color.WHITE)
                }
            }
            setOnClickListener { launchApp(info) }
        }
        val icon = ImageView(this).apply {
            setImageDrawable(info.getIcon(0))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        card.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)).apply {
            marginEnd = dp(13)
        })
        val label = text(info.label.toString(), if (compact) 15f else 17f, Color.WHITE, true).apply {
            maxLines = 2
        }
        card.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        return card
    }

    private fun populateLibrary(apps: List<LauncherActivityInfo>) {
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val columns = 4
        apps.chunked(columns).forEach { rowApps ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowApps.forEach { info ->
                row.addView(appCard(info, compact = false), LinearLayout.LayoutParams(0, dp(104), 1f).apply {
                    marginEnd = dp(14)
                    bottomMargin = dp(14)
                })
            }
            repeat(columns - rowApps.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(104), 1f))
            }
            grid.addView(row)
        }
        libraryScroll.removeAllViews()
        libraryScroll.addView(grid)
    }

    private fun showLibrary() {
        libraryOpen = true
        populateLibrary(installedApps())
        libraryPanel.visibility = View.VISIBLE
        libraryPanel.bringToFront()
        libraryPanel.post {
            val first = (libraryScroll.getChildAt(0) as? ViewGroup)
                ?.getChildAt(0) as? ViewGroup
            first?.getChildAt(0)?.requestFocus()
        }
    }

    private fun hideLibrary() {
        libraryOpen = false
        libraryPanel.visibility = View.GONE
        appRail.getChildAt(0)?.requestFocus()
    }

    override fun onBackPressed() {
        if (libraryOpen) hideLibrary() else super.onBackPressed()
    }

    private fun chooseWallpaper() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, REQUEST_WALLPAPER)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "No image picker is available.", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Kept compatible with the current simple Activity setup")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_WALLPAPER && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                getSharedPreferences("nova", MODE_PRIVATE).edit().putString("wallpaper", uri.toString()).apply()
                wallpaperView.setImageURI(uri)
            } catch (_: SecurityException) {
                Toast.makeText(this, "Could not save wallpaper access.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun loadWallpaper() {
        val saved = getSharedPreferences("nova", MODE_PRIVATE).getString("wallpaper", null) ?: return
        try {
            wallpaperView.setImageURI(Uri.parse(saved))
        } catch (_: Exception) {
            getSharedPreferences("nova", MODE_PRIVATE).edit().remove("wallpaper").apply()
        }
    }

    private fun launchApp(info: LauncherActivityInfo) {
        try {
            launcherApps.startMainActivity(info.componentName, info.user, null, null)
        } catch (_: Exception) {
            Toast.makeText(this, "This app could not be opened.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (_: Exception) {
            Toast.makeText(this, "This setting is unavailable on this TV.", Toast.LENGTH_LONG).show()
        }
    }

    private fun actionText(value: String, action: () -> Unit): TextView =
        text(value, 11f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(10), dp(16), dp(10))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = glassBackground(false)
            setOnFocusChangeListener { view, focused ->
                view.background = glassBackground(focused)
                view.animate().scaleX(if (focused) 1.04f else 1f)
                    .scaleY(if (focused) 1.04f else 1f).setDuration(140).start()
            }
            setOnClickListener { action() }
        }

    private fun glassBackground(focused: Boolean) = GradientDrawable().apply {
        cornerRadius = dp(18).toFloat()
        if (focused) {
            setColor(Color.WHITE)
            setStroke(dp(1), Color.WHITE)
        } else {
            setColor(0x662A303A)
            setStroke(dp(1), 0x66FFFFFF)
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_WALLPAPER = 4102
    }
}
