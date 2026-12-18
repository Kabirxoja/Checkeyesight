package uz.kabir.checkeyesight

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import uz.kabir.checkeyesight.external.StoreActions
import uz.kabir.checkeyesight.language.Constants
import uz.kabir.checkeyesight.navigation.NavigationUiController

class MainActivity : AppCompatActivity() {

    private lateinit var navController: NavController
    private lateinit var navigationUi: NavigationUiController
    private lateinit var storeActions: StoreActions
    private var currentNightMode = Configuration.UI_MODE_NIGHT_UNDEFINED

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install before super.onCreate so Android 12+ uses the starting theme
        // for the whole launch. The existing SplashFragment remains the real
        // loading screen, so the platform splash must never hold the window.
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { false }
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            // Skip the platform exit fade; the first frame belongs to
            // SplashFragment and uses the same surface color as the theme.
            splashScreenView.remove()
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        applySystemBarAppearance()
        currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        applySystemBarInsets()

        navController = (supportFragmentManager.findFragmentById(R.id.fragment) as NavHostFragment).navController
        configureNavigationGraph()
        storeActions = StoreActions(this)
        navigationUi = NavigationUiController(this, navController, ::handleDrawerItem)
        navigationUi.setup()
        handleNotificationIntent(intent)
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        handlePendingLanguageNavigation()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        // Edge-to-edge is configured once during onCreate. Re-applying it on
        // every uiMode change can recreate system-bar surfaces and produce a
        // visible black/white blink.
        applySystemBarAppearance()

        val newNightMode = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (newNightMode == currentNightMode) return

        currentNightMode = newNightMode
        if (::navigationUi.isInitialized) navigationUi.onUiModeChanged()
        ViewCompat.requestApplyInsets(findViewById(R.id.main_activity))
    }

    override fun onStart() {
        super.onStart()
        navigationUi.start()
    }

    override fun onStop() {
        navigationUi.stop()
        super.onStop()
    }

    override fun onSupportNavigateUp(): Boolean =
        navigationUi.navigateUp() || super.onSupportNavigateUp()

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.action_menu, menu)
        menu?.findItem(R.id.info_uz)?.isVisible = false
        return true
    }

    override fun onDestroy() {
        if (::navigationUi.isInitialized) navigationUi.restoreSystemUi()
        super.onDestroy()
    }

    private fun configureNavigationGraph() {
        val graph = navController.navInflater.inflate(R.navigation.my_navgraph)
        graph.setStartDestination(R.id.splashFragment)
        navController.graph = graph
    }

    private fun applySystemBarInsets() {
        val root = findViewById<View>(R.id.main_activity)
        val navigationView = findViewById<View>(R.id.navigationView)
        val navHost = findViewById<View>(R.id.fragment)
        val appBar = findViewById<View>(R.id.app_bar)

        val navigationLeft = navigationView.paddingLeft
        val navigationTop = navigationView.paddingTop
        val navigationRight = navigationView.paddingRight
        val navigationBottom = navigationView.paddingBottom

        // DrawerLayout continues to draw the drawer background behind the
        // transparent status bar, while this padding keeps its header/menu
        // content clear of the clock and system icons.
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            navigationView.updatePadding(
                left = navigationLeft + systemBars.left,
                top = navigationTop + systemBars.top,
                right = navigationRight + systemBars.right,
                bottom = navigationBottom + systemBars.bottom,
            )
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(navHost) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(
                left = systemBars.left,
                right = systemBars.right,
                top = if (appBar.visibility == View.VISIBLE) 0 else systemBars.top,
                bottom = systemBars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
        ViewCompat.requestApplyInsets(navHost)
    }

    private fun applySystemBarAppearance() {
        val surfaceColor = ContextCompat.getColor(this, R.color.surface_color)
        val drawerLayout = findViewById<DrawerLayout>(R.id.drawer_layout)

        // DrawerLayout draws this opaque surface only in the status-bar inset.
        // It stays above the drawer scrim, preventing the grey status-bar flash
        // while the drawer opens or closes.
        drawerLayout.setStatusBarBackgroundColor(surfaceColor)
        drawerLayout.setBackgroundColor(surfaceColor)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val useDarkIcons = ColorUtils.calculateLuminance(surfaceColor) > 0.5
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = useDarkIcons
            isAppearanceLightNavigationBars = useDarkIcons
        }
    }

    private fun handleDrawerItem(itemId: Int, options: NavOptions) {
        when (itemId) {
            R.id.nav_choose_lan -> navController.navigate(R.id.chooseLanguageFragment, null, options)
            R.id.nav_history -> navController.navigate(R.id.viewResult, null, options)
            R.id.nav_alarm -> navController.navigate(R.id.alarmMainScreen, null, options)
            R.id.nav_calculate -> navController.navigate(R.id.calculate, null, options)
            R.id.nav_share -> storeActions.shareApp()
            R.id.nav_rate -> storeActions.rateApp()
            R.id.nav_exit -> finish()
        }
    }

    private fun handlePendingLanguageNavigation() {
        val preferences = getSharedPreferences(Constants.SHARED_PREFERENCE_NAME, MODE_PRIVATE)
        if (!preferences.getBoolean(Constants.KEY_PENDING_NAV, false)) return
        preferences.edit().putBoolean(Constants.KEY_PENDING_NAV, false).apply()
        val onboardingFinished = getSharedPreferences("onBoarding", MODE_PRIVATE).getBoolean("Finished", false)
        navController.navigate(if (onboardingFinished) R.id.homeFragment else R.id.viewPagerFragment)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getIntExtra(OPEN_TAB_INDEX, -1) == -1) return
        if (navController.currentDestination?.id != R.id.homeFragment) {
            navController.navigate(R.id.homeFragment)
        }
    }

    private companion object {
        const val OPEN_TAB_INDEX = "OPEN_TAB_INDEX"
    }
}
