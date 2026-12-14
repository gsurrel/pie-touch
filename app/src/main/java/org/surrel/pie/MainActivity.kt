package org.surrel.pie

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val pad = (24 * d).toInt()

        status = TextView(this).apply { textSize = 18f }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(TextView(context).apply {
                text = getString(R.string.app_name)
                textSize = 26f
            })
            addView(status)
            addView(TextView(context).apply {
                text = getString(R.string.intro)
                setPadding(0, (16 * d).toInt(), 0, (16 * d).toInt())
            })
            addView(Button(context).apply {
                text = getString(R.string.open_settings)
                setOnClickListener {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            })
            addView(TextView(context).apply {
                text = getString(R.string.battery_hint)
                setPadding(0, (24 * d).toInt(), 0, (8 * d).toInt())
            })
            addView(Button(context).apply {
                text = getString(R.string.open_battery)
                setOnClickListener {
                    try {
                        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    } catch (_: ActivityNotFoundException) {
                        startActivity(Intent(Settings.ACTION_SETTINGS))
                    }
                }
            })
        }
        setContentView(root)
        styleNavigationBar()
    }

    /** Nav bar colour comes from the theme; here only the icon tint (dark icons on a light bar). */
    private fun styleNavigationBar() {
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val decor = window.decorView
        val flags = decor.systemUiVisibility
        decor.systemUiVisibility = if (night) {
            flags and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
        } else {
            flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
    }

    override fun onResume() {
        super.onResume()
        status.text = getString(if (isServiceEnabled()) R.string.status_on else R.string.status_off)
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val me = ComponentName(this, PieService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }
}
