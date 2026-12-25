package dev.nova.tv

import android.app.Activity
import android.content.pm.LauncherApps
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val launcherApps: LauncherApps
        get() = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private lateinit var clock: TextView
    private lateinit var appGrid: LinearLayout

    private val clockTick = object : Runnable {
        override fun run() {
            if (::clock.isInitialized) {
                clock.text = SimpleDateFormat(
                    "EEE, MMM d  ·  h:mm a",
                    Locale.getDefault()
                ).format(Date())
            }
            mainHandler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 9, 11)
        window.navigationBarColor = Color.rgb(8, 9, 11)
        val home = createHome()
        setContentView(home)
        home.post {
            val content = (home as ViewGroup).getChildAt(2) as? ScrollView
            val sections = content?.getChildAt(0) as? ViewGroup
            val firstRow = (sections?.getChildAt(1) as? ViewGroup)?.getChildAt(0) as? ViewGroup
            firstRow?.getChildAt(0)?.requestFocus()
        }
        refreshApps()
        clockTick.run()
    }

    override fun onResume() {
        super.onResume()
        if (::appGrid.isInitialized) refreshApps()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(clockTick)
        super.onDestroy()
    }

    private fun createHome(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(56), dp(32), dp(56), dp(36))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 9, 11), Color.rgb(18, 19, 23), Color.rgb(8, 9, 11))
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = "NOVA"
            textSize = 28f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            letterSpacing = 0.14f
        })
        header.addView(TextView(this).apply {
            text = "  /  TV"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            letterSpacing = 0.12f
        })
        clock = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        header.addView(clock, LinearLayout.LayoutParams(0, dp(48), 1f))
        page.addView(header)

        page.addView(TextView(this).apply {
            text = "YOUR SPACE. YOUR ENTERTAINMENT."
            textSize = 12f
            setTextColor(Color.GRAY)
            letterSpacing = 0.18f
            setPadding(0, dp(4), 0, dp(24))
        })

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        content.addView(sectionHeading("QUICK SETTINGS", "Open Android system controls"))
        val settingsGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val shortcuts = listOf(
            Shortcut("Wi-Fi", "Network and internet", Settings.ACTION_WIFI_SETTINGS),
            Shortcut("Bluetooth", "Pair remotes and devices", Settings.ACTION_BLUETOOTH_SETTINGS),
            Shortcut("Audio", "Sound and output", Settings.ACTION_SOUND_SETTINGS),
            Shortcut("Display", "Picture and screen", Settings.ACTION_DISPLAY_SETTINGS),
            Shortcut("Storage", "Device storage", "android.settings.INTERNAL_STORAGE_SETTINGS"),
            Shortcut("System", "All Android settings", Settings.ACTION_SETTINGS)
        )
        addCards(settingsGrid, shortcuts) { shortcut ->
            createCard(shortcut.title, shortcut.subtitle, "›") {
                openSystemSettings(shortcut.action)
            }
        }
        content.addView(settingsGrid)

        content.addView(sectionHeading("YOUR APPS", "Apps installed on this TV"))
        appGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(appGrid)

        scroll.addView(content)
        page.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        return page
    }

    private fun sectionHeading(title: String, subtitle: String): View {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(12))
        }
        section.addView(TextView(this).apply {
            text = title
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            letterSpacing = 0.11f
        })
        section.addView(TextView(this).apply {
            text = "   $subtitle"
            textSize = 13f
            setTextColor(Color.GRAY)
        })
        return section
    }

    private data class Shortcut(val title: String, val subtitle: String, val action: String)

    private fun <T> addCards(
        destination: LinearLayout,
        entries: List<T>,
        makeCard: (T) -> View
    ) {
        val widthDp = resources.configuration.screenWidthDp
        val columns = (widthDp / 220).coerceIn(2, 6)
        entries.chunked(columns).forEach { rowItems ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.START
            }
            rowItems.forEach { item ->
                row.addView(
                    makeCard(item),
                    LinearLayout.LayoutParams(0, dp(92), 1f).apply {
                        marginEnd = dp(14)
                        bottomMargin = dp(12)
                    }
                )
            }
            repeat(columns - rowItems.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(92), 1f).apply {
                    marginEnd = dp(14)
                })
            }
            destination.addView(row)
        }
    }

    private fun createCard(title: String, subtitle: String, mark: String, onClick: () -> Unit): View {
        val titleView = TextView(this).apply {
            text = title
            textSize = 17f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            maxLines = 1
        }
        val subtitleView = TextView(this).apply {
            text = subtitle
            textSize = 12f
            setTextColor(Color.LTGRAY)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(5), 0, 0)
        }
        val markView = TextView(this).apply {
            text = mark
            textSize = 22f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(titleView)
            addView(subtitleView)
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = cardBackground(false)
            elevation = dp(2).toFloat()
            setOnClickListener { onClick() }
            setOnFocusChangeListener { view, focused ->
                view.background = cardBackground(focused)
                view.animate()
                    .scaleX(if (focused) 1.035f else 1f)
                    .scaleY(if (focused) 1.035f else 1f)
                    .setDuration(150)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
                titleView.setTextColor(if (focused) Color.BLACK else Color.WHITE)
                subtitleView.setTextColor(if (focused) Color.rgb(55, 55, 55) else Color.LTGRAY)
                markView.setTextColor(if (focused) Color.BLACK else Color.WHITE)
            }
        }
        card.addView(labels, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(markView, LinearLayout.LayoutParams(dp(28), ViewGroup.LayoutParams.MATCH_PARENT))
        return card
    }

    private fun createAppCard(info: LauncherActivityInfo): View {
        val label = TextView(this).apply {
            text = info.label
            textSize = 15f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = cardBackground(false)
            elevation = dp(2).toFloat()
            setOnFocusChangeListener { view, focused ->
                view.background = cardBackground(focused)
                view.animate()
                    .scaleX(if (focused) 1.035f else 1f)
                    .scaleY(if (focused) 1.035f else 1f)
                    .setDuration(150)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
                label.setTextColor(if (focused) Color.BLACK else Color.WHITE)
            }
            setOnClickListener {
                try {
                    launcherApps.startMainActivity(
                        info.componentName,
                        info.user,
                        null,
                        null
                    )
                } catch (exception: ActivityNotFoundException) {
                    Toast.makeText(this@MainActivity, "This app cannot be opened.", Toast.LENGTH_SHORT).show()
                } catch (exception: SecurityException) {
                    Toast.makeText(this@MainActivity, "Android blocked this app launch.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val icon = ImageView(this).apply {
            setImageDrawable(info.getIcon(0))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        card.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)).apply {
            marginEnd = dp(14)
        })
        card.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return card
    }

    private fun refreshApps() {
        if (!::appGrid.isInitialized) return
        appGrid.removeAllViews()
        val installedApps = launcherApps
            .getActivityList(null, Process.myUserHandle())
            .filterNot { it.applicationInfo.packageName == packageName }
            .distinctBy { it.applicationInfo.packageName }
            .sortedBy { it.label.toString().lowercase(Locale.getDefault()) }

        if (installedApps.isEmpty()) {
            appGrid.addView(TextView(this).apply {
                text = "No launchable apps were found."
                textSize = 15f
                setTextColor(Color.LTGRAY)
                setPadding(0, dp(12), 0, dp(24))
            })
            return
        }
        addCards(appGrid, installedApps) { app -> createAppCard(app) }
    }

    private fun openSystemSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (exception: ActivityNotFoundException) {
            Toast.makeText(this, "This settings screen isn't available on this TV.", Toast.LENGTH_LONG).show()
        } catch (exception: SecurityException) {
            Toast.makeText(this, "The TV manufacturer blocked this settings screen.", Toast.LENGTH_LONG).show()
        }
    }

    private fun cardBackground(focused: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(if (focused) Color.WHITE else Color.rgb(29, 30, 34))
            if (!focused) setStroke(dp(1), Color.rgb(56, 58, 64))
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
