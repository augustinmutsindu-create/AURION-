package com.augustart.aurionbm

import android.animation.ObjectAnimator
import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs

class MainActivity : Activity() {

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private lateinit var gd: GestureDetector
    private lateinit var bg: BackgroundView
    private lateinit var pageHost: FrameLayout
    private lateinit var clock: ClockView
    private lateinit var dots: LinearLayout
    private lateinit var dock: LinearLayout
    private lateinit var hint: TextView
    private lateinit var appsOverlay: FrameLayout
    private lateinit var ring: AppRingView
    private lateinit var sortBtn: TextView
    private lateinit var searchOverlay: FrameLayout
    private lateinit var searchAdapter: ArrayAdapter<String>
    private lateinit var settingsOverlay: ScrollView
    private lateinit var settingsBox: LinearLayout
    private lateinit var shortcuts: LinearLayout

    private val circles = mutableListOf<TextView>()
    private var apps: List<AppInfo> = emptyList()
    private var filtered: List<AppInfo> = emptyList()
    private var page = 0          // 0 à 3 : accueil ; 4 : raccourcis
    private var sortMode = 0

    private val sc: Style.Scheme get() = Style.scheme(this)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpf(v: Float): Float = v * resources.displayMetrics.density

    private fun circleDrawable(): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(sc.fill)
        setStroke(dp(2), sc.gold)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gd = GestureDetector(this, Swipe())

        val root = FrameLayout(this)
        bg = BackgroundView(this)
        root.addView(bg, FrameLayout.LayoutParams(MATCH, MATCH))

        pageHost = FrameLayout(this)
        root.addView(pageHost, FrameLayout.LayoutParams(MATCH, MATCH))
        clock = ClockView(this)
        shortcuts = buildShortcuts()

        dots = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        root.addView(
            dots,
            FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(122)
            }
        )

        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        root.addView(
            dock,
            FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(28)
            }
        )

        hint = TextView(this).apply {
            text = "»"
            textSize = 30f
            gravity = Gravity.CENTER
            setOnClickListener { showApps() }
        }
        root.addView(
            hint,
            FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.END).apply {
                bottomMargin = dp(40)
                marginEnd = dp(14)
            }
        )
        ObjectAnimator.ofFloat(hint, "alpha", 0.25f, 1f).apply {
            duration = 900L
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            start()
        }

        appsOverlay = buildAppsOverlay()
        root.addView(appsOverlay, FrameLayout.LayoutParams(MATCH, MATCH))
        searchOverlay = buildSearch()
        root.addView(searchOverlay, FrameLayout.LayoutParams(MATCH, MATCH))
        settingsOverlay = buildSettings()
        root.addView(settingsOverlay, FrameLayout.LayoutParams(MATCH, MATCH))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        apps = AppStore.load(this)
        applyStyle()
        if (appsOverlay.visibility != View.VISIBLE) showPage(page)
        bg.start()
    }

    override fun onPause() {
        bg.stop()
        super.onPause()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gd.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onBackPressed() {
        when {
            searchOverlay.visibility == View.VISIBLE -> searchOverlay.visibility = View.GONE
            settingsOverlay.visibility == View.VISIBLE -> settingsOverlay.visibility = View.GONE
            appsOverlay.visibility == View.VISIBLE -> hideApps()
            else -> Unit
        }
    }

    // ---------- Pages d'accueil ----------

    private fun showPage(p: Int) {
        page = p.coerceIn(0, 4)
        pageHost.removeAllViews()
        if (page == 4) {
            pageHost.addView(shortcuts, FrameLayout.LayoutParams(MATCH, MATCH))
        } else if (page == 0) {
            pageHost.addView(
                clock,
                FrameLayout.LayoutParams(MATCH, (resources.displayMetrics.heightPixels * 0.62f).toInt(), Gravity.CENTER_VERTICAL)
            )
        }
        val home = page != 4
        dots.visibility = if (home) View.VISIBLE else View.GONE
        dock.visibility = if (home) View.VISIBLE else View.GONE
        hint.visibility = if (home) View.VISIBLE else View.GONE
        updateDots()
    }

    private fun updateDots() {
        dots.removeAllViews()
        for (i in 0 until 4) {
            val d = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (i == page) sc.gold else Color.argb(90, 255, 255, 255))
                }
            }
            dots.addView(d, LinearLayout.LayoutParams(dp(9), dp(9)).apply {
                marginStart = dp(5)
                marginEnd = dp(5)
            })
        }
    }

    private fun rebuildDock() {
        dock.removeAllViews()
        val p = Style.prefs(this)
        for (i in 0 until 4) {
            val pkg = p.getString("dock$i", null) ?: apps.getOrNull(i)?.pkg ?: continue
            val info = apps.firstOrNull { it.pkg == pkg } ?: continue
            val img = ImageView(this).apply {
                setImageDrawable(info.icon)
                background = circleDrawable()
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener { AppStore.launch(this@MainActivity, pkg) }
            }
            dock.addView(img, LinearLayout.LayoutParams(dp(60), dp(60)).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            })
        }
    }

    // ---------- Page des raccourcis (balayage de droite à gauche) ----------

    private fun buildShortcuts(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL or Gravity.END
        setPadding(0, 0, dp(24), 0)
    }

    private fun refreshShortcuts() {
        shortcuts.removeAllViews()
        for (i in 0 until 4) {
            shortcuts.addView(slotView(i), LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(18) })
        }
    }

    private fun slotView(i: Int): LinearLayout {
        val pkg = Style.prefs(this).getString("slot$i", "") ?: ""
        val info = apps.firstOrNull { it.pkg == pkg }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val img = ImageView(this).apply {
            background = circleDrawable()
            setPadding(dp(10), dp(10), dp(10), dp(10))
            if (info != null) setImageDrawable(info.icon)
            else setImageResource(android.R.drawable.ic_input_add)
        }
        val label = TextView(this).apply {
            text = info?.label ?: "Vide"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(sc.text)
            typeface = Style.typeface(this@MainActivity)
        }
        col.addView(img, LinearLayout.LayoutParams(dp(64), dp(64)))
        col.addView(label, LinearLayout.LayoutParams(dp(90), WRAP))
        col.setOnClickListener {
            if (info == null) {
                pickApp("Raccourci ${if (i < 3) (i + 1).toString() else "secondaire"}") { chosen ->
                    Style.prefs(this).edit().putString("slot$i", chosen.pkg).apply()
                    refreshShortcuts()
                }
            } else {
                AppStore.launch(this, pkg)
            }
        }
        return col
    }

    // ---------- Écran des applications ----------

    private fun buildAppsOverlay(): FrameLayout {
        val f = FrameLayout(this)
        ring = AppRingView(this)
        ring.onPick = { info -> AppStore.launch(this, info.pkg) }
        f.addView(ring, FrameLayout.LayoutParams(MATCH, MATCH))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        col.addView(ctrl("Veille") { lockScreen() }, LinearLayout.LayoutParams(dp(64), dp(64)).apply { bottomMargin = dp(12) })
        col.addView(ctrl("Loupe") { openSearch() }, LinearLayout.LayoutParams(dp(64), dp(64)).apply { bottomMargin = dp(12) })
        sortBtn = ctrl("Récent") {
            sortMode = (sortMode + 1) % 3
            ring.setApps(AppStore.sorted(this, apps, sortMode))
            sortBtn.text = sortName()
        }
        col.addView(sortBtn, LinearLayout.LayoutParams(dp(64), dp(64)).apply { bottomMargin = dp(12) })
        col.addView(ctrl("Réglages") { openSettings() }, LinearLayout.LayoutParams(dp(64), dp(64)))

        f.addView(
            col,
            FrameLayout.LayoutParams(WRAP, WRAP, Gravity.END or Gravity.CENTER_VERTICAL).apply { marginEnd = dp(10) }
        )
        return f
    }

    private fun sortName(): String = listOf("Récent", "A → Z", "Z → A")[sortMode]

    private fun ctrl(label: String, onClick: () -> Unit): TextView {
        val tv = TextView(this).apply {
            text = label
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(sc.text)
            typeface = Style.typeface(this@MainActivity)
            background = circleDrawable()
            setOnClickListener { onClick() }
        }
        circles.add(tv)
        return tv
    }

    private fun showApps() {
        ring.setApps(AppStore.sorted(this, apps, sortMode))
        sortBtn.text = sortName()
        appsOverlay.visibility = View.VISIBLE
        dots.visibility = View.GONE
        dock.visibility = View.GONE
        hint.visibility = View.GONE
    }

    private fun hideApps() {
        appsOverlay.visibility = View.GONE
        showPage(page)
    }

    private fun lockScreen() {
        val dpm = getSystemService(DevicePolicyManager::class.java)
        val comp = ComponentName(this, AdminReceiver::class.java)
        if (dpm.isAdminActive(comp)) {
            dpm.lockNow()
        } else {
            startActivity(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Autorise AURION BM à verrouiller l'écran.")
            )
        }
    }

    // ---------- Recherche (loupe) ----------

    private fun buildSearch(): FrameLayout {
        val f = FrameLayout(this).apply {
            setBackgroundColor(Color.argb(235, 0, 0, 0))
            visibility = View.GONE
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(48), dp(16), dp(16))
        }
        val edit = EditText(this).apply {
            hint = "Rechercher une application"
            setTextColor(sc.text)
            typeface = Style.typeface(this@MainActivity)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                    refreshSearch(s?.toString() ?: "")
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        col.addView(edit, LinearLayout.LayoutParams(MATCH, WRAP))
        searchAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, ArrayList<String>())
        val list = ListView(this).apply {
            adapter = searchAdapter
            setOnItemClickListener { _, _, pos, _ ->
                filtered.getOrNull(pos)?.let { AppStore.launch(this@MainActivity, it.pkg) }
            }
        }
        col.addView(list, LinearLayout.LayoutParams(MATCH, 0, 1f))
        f.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
        return f
    }

    private fun refreshSearch(q: String) {
        filtered = apps.filter { it.label.contains(q, ignoreCase = true) }
        searchAdapter.clear()
        searchAdapter.addAll(filtered.map { it.label })
        searchAdapter.notifyDataSetChanged()
    }

    private fun openSearch() {
        refreshSearch("")
        searchOverlay.visibility = View.VISIBLE
    }

    // ---------- Réglages du lanceur ----------

    private fun buildSettings(): ScrollView {
        settingsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(40), dp(20), dp(40))
        }
        return ScrollView(this).apply {
            setBackgroundColor(Color.argb(240, 0, 0, 0))
            visibility = View.GONE
            addView(settingsBox)
        }
    }

    private fun openSettings() {
        refreshSettings()
        settingsOverlay.visibility = View.VISIBLE
    }

    private fun reapply() {
        applyStyle()
        refreshSettings()
    }

    private fun refreshSettings() {
        val p = Style.prefs(this)
        settingsBox.removeAllViews()
        settingsBox.addView(TextView(this).apply {
            text = "Réglages du lanceur"
            textSize = 22f
            setTextColor(sc.gold)
            typeface = Style.typeface(this@MainActivity)
            setPadding(0, 0, 0, dp(16))
        })
        row("Couleurs : ${sc.name}") {
            p.edit().putInt("scheme", (p.getInt("scheme", 0) + 1) % Style.schemes.size).apply()
            reapply()
        }
        row("Police : ${Style.fontNames[p.getInt("font", 0).coerceIn(0, Style.fontNames.size - 1)]}") {
            pickList("Police", Style.fontNames) { i ->
                p.edit().putInt("font", i).apply()
                reapply()
            }
        }
        val anim = p.getBoolean("bgAnim", false)
        row("Fond : ${if (anim) "animé" else "fixe"}") {
            p.edit().putBoolean("bgAnim", !anim).apply()
            reapply()
        }
        row("Choisir le fond") {
            if (anim) {
                pickList("Animation", Style.animNames) { i ->
                    p.edit().putInt("bgKind", i).apply()
                    reapply()
                }
            } else {
                pickList("Photo", List(Style.PHOTO_COUNT) { "Photo ${it + 1}" }) { i ->
                    p.edit().putInt("bgPhoto", i).apply()
                    reapply()
                }
            }
        }
        val orees = p.getBoolean("orees", true)
        row("Contours dorés et motifs : ${if (orees) "oui" else "non"}") {
            p.edit().putBoolean("orees", !orees).apply()
            reapply()
        }
        row("Dock : 4 emplacements") { pickDock(0) }
        row("Raccourcis : 3 boutons + secondaire") {
            pickList("Emplacement", listOf("Bouton 1", "Bouton 2", "Bouton 3", "Secondaire")) { i ->
                pickApp("Raccourci") { chosen ->
                    p.edit().putString("slot$i", chosen.pkg).apply()
                    reapply()
                }
            }
        }
        row("Verrouillage (veille)") { lockScreen() }
        row("Fermer") { settingsOverlay.visibility = View.GONE }
    }

    private fun pickDock(i: Int) {
        if (i > 3) {
            applyStyle()
            return
        }
        pickApp("Dock ${i + 1}") { chosen ->
            Style.prefs(this).edit().putString("dock$i", chosen.pkg).apply()
            pickDock(i + 1)
        }
    }

    private fun row(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 16f
        setTextColor(sc.text)
        typeface = Style.typeface(this@MainActivity)
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = GradientDrawable().apply {
            setColor(sc.fill)
            setStroke(dp(1), sc.gold)
            cornerRadius = dpf(12f)
        }
        setOnClickListener { onClick() }
        settingsBox.addView(this, LinearLayout.LayoutParams(MATCH, WRAP).apply { bottomMargin = dp(10) })
    }

    private fun pickList(title: String, items: List<String>, onPick: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(items.toTypedArray()) { _, which -> onPick(which) }
            .show()
    }

    private fun pickApp(title: String, onPick: (AppInfo) -> Unit) {
        if (apps.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(apps.map { it.label }.toTypedArray()) { _, which -> onPick(apps[which]) }
            .show()
    }

    // ---------- Application du style ----------

    private fun applyStyle() {
        val s = sc
        val p = Style.prefs(this)
        bg.setStyle(
            s,
            p.getBoolean("bgAnim", false),
            p.getInt("bgKind", 0),
            p.getInt("bgPhoto", 0),
            p.getBoolean("orees", true)
        )
        if (p.getBoolean("bgAnim", false)) bg.start()
        clock.applyScheme(s, Style.typeface(this))
        ring.setScheme(s)
        hint.setTextColor(s.gold)
        circles.forEach {
            it.setTextColor(s.text)
            it.typeface = Style.typeface(this)
            it.background = circleDrawable()
        }
        rebuildDock()
        refreshShortcuts()
        updateDots()
    }

    // ---------- Balayage ----------

    private inner class Swipe : GestureDetector.SimpleOnGestureListener() {
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            if (e1 == null) return false
            if (searchOverlay.visibility == View.VISIBLE || settingsOverlay.visibility == View.VISIBLE) return false
            val dx = e2.x - e1.x
            val dy = e2.y - e1.y
            if (abs(dx) < dp(80) || abs(dx) < abs(dy) * 1.2f) return false
            if (appsOverlay.visibility == View.VISIBLE) {
                if (dx < 0) hideApps()
                return true
            }
            if (dx < 0) {
                if (page < 4) showPage(page + 1)
            } else {
                if (page == 0) showApps() else showPage(page - 1)
            }
            return true
        }
    }
}
