package uz.kabir.checkeyesight.navigation

import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.appbar.AppBarLayout
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.navigation.NavigationView
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.theme.ThemeManager
import uz.kabir.checkeyesight.ui.SystemUiController

class NavigationUiController(
    private val activity: AppCompatActivity,
    private val navController: NavController,
    private val onDrawerItemSelected: (Int, NavOptions) -> Unit,
) {
    private val drawerLayout: DrawerLayout = activity.findViewById(R.id.drawer_layout)
    private val navigationView: NavigationView = activity.findViewById(R.id.navigationView)
    private val appBar: AppBarLayout = activity.findViewById(R.id.app_bar)
    private val toolbar: MaterialToolbar = activity.findViewById<MaterialToolbar>(R.id.toolbar)
        ?: MaterialToolbar(activity).also { fallbackToolbar ->
            // Keep startup resilient if an older/alternate activity_main layout
            // contains the AppBarLayout but not the toolbar child.
            fallbackToolbar.id = R.id.toolbar
            fallbackToolbar.layoutParams = AppBarLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            appBar.addView(fallbackToolbar)
        }
    private val navHost: View = activity.findViewById(R.id.fragment)
    private val scrollingBehavior = AppBarLayout.ScrollingViewBehavior()
    private val systemUi = SystemUiController(activity, toolbar)
    private var headerLayout: View? = null
    private var themeSwitch: SwitchCompat? = null
    // The graph starts at Splash, but Home is the only screen that owns the drawer.
    private val appBarConfiguration = AppBarConfiguration(setOf(R.id.homeFragment), drawerLayout)

    private val destinationListener = NavController.OnDestinationChangedListener { _, destination, _ ->
        applyDestination(destination.id)
    }

    private fun applyDestination(destinationId: Int) {
        updateTitle(destinationId)
        drawerLayout.setDrawerLockMode(
            if (destinationId == R.id.homeFragment) DrawerLayout.LOCK_MODE_UNLOCKED
            else DrawerLayout.LOCK_MODE_LOCKED_CLOSED
        )
        when (destinationId) {
            R.id.homeFragment -> {
                systemUi.showHome()
                configureDrawerMenu()
            }
            R.id.splashFragment -> systemUi.showSplash()
            R.id.chooseLanguageFragment, R.id.viewResult,
            R.id.lineChartFragment, R.id.colorBlindnessTest, R.id.duochromeTest,
            R.id.amslerGrid, R.id.contrastVisionTest, R.id.calculate,
            R.id.showResultGlass2, R.id.alarmMainScreen, R.id.chooseDistance -> systemUi.showActionBar()
            R.id.closingLeftEye, R.id.closingRightEye, R.id.VPNewFragment,
            R.id.leftEyeTest, R.id.rightEyeTest, R.id.resultColorBlindness,
            R.id.resultScreen, R.id.readFragment, R.id.writeFragment -> systemUi.showHiddenActionBar()
            R.id.leftVisionEye, R.id.rightVisionTest, R.id.astigmatismTest -> systemUi.showFullBrightnessTest()
            R.id.swipeTestBySymbols, R.id.swipeTestBySymbolsRight -> systemUi.showSwipeTest()
            R.id.resultAstigmatism -> systemUi.showAstigmatismResult()
            R.id.choosingConnection, R.id.nearVisionTest, R.id.mainFarsightedness,
            R.id.mainNearsightedness, R.id.mainRecovery, R.id.mainRelaxation -> systemUi.showSimpleHiddenScreen()
        }

        // Detail/test screens own their content edge-to-edge. Home is the only
        // destination that displays the app bar and drawer affordance.
        setAppBarVisible(destinationId == R.id.homeFragment)
    }

    private fun setAppBarVisible(visible: Boolean) {
        val visibility = if (visible) View.VISIBLE else View.GONE
        appBar.visibility = visibility
        toolbar.visibility = visibility

        // The scrolling behavior reserves space for AppBarLayout. Remove it
        // together with the AppBar on detail screens so the NavHost can use
        // the full safe viewport instead of leaving an empty toolbar gap.
        val params = navHost.layoutParams as CoordinatorLayout.LayoutParams
        params.behavior = if (visible) scrollingBehavior else null
        navHost.layoutParams = params

        ViewCompat.requestApplyInsets(navHost)
    }

    fun setup() {
        activity.setSupportActionBar(toolbar)
        activity.setupActionBarWithNavController(navController, appBarConfiguration)
        activity.supportActionBar?.setHomeAsUpIndicator(R.drawable.icon_burger)
        navController.currentDestination?.let { applyDestination(it.id) }
        navigationView.setupWithNavController(navController)
        configureDrawerMenu()

        headerLayout = navigationView.inflateHeaderView(R.layout.nav_header)
        themeSwitch = headerLayout?.findViewById(R.id.switch_id)
        refreshDrawerTheme()
    }

    fun start() {
        navController.addOnDestinationChangedListener(destinationListener)
        // Apply the current destination as well. This covers navigation that
        // happened before Activity.onStart(), such as notification deep links.
        navController.currentDestination?.let { applyDestination(it.id) }
    }

    fun stop() {
        navController.removeOnDestinationChangedListener(destinationListener)
    }

    fun navigateUp(): Boolean = navController.navigateUp(appBarConfiguration)

    fun restoreSystemUi() = systemUi.restoreDefaults()

    fun onUiModeChanged() {
        refreshDrawerTheme()
        navController.currentDestination?.let { applyDestination(it.id) }
    }

    private fun configureDrawerMenu() {
        navigationView.menu.clear()
        navigationView.inflateMenu(R.menu.drawer_menu)
        val options = NavOptions.Builder()
            .setEnterAnim(R.anim.nav_slide_in_right)
            .setExitAnim(R.anim.nav_slide_out_left)
            .setPopEnterAnim(R.anim.nav_slide_in_left)
            .setPopExitAnim(R.anim.nav_slide_out_right)
            .build()
        navigationView.setNavigationItemSelectedListener { item ->
            onDrawerItemSelected(item.itemId, options)
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun isDarkModeEnabled(): Boolean =
        activity.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun refreshDrawerTheme() {
        navigationView.setBackgroundColor(ContextCompat.getColor(activity, R.color.surface_color))
        appBar.setBackgroundColor(ContextCompat.getColor(activity, R.color.surface_color))
        navigationView.itemIconTintList =
            AppCompatResources.getColorStateList(activity, R.color.primary_color)
        navigationView.itemTextColor =
            AppCompatResources.getColorStateList(activity, R.color.on_surface_color)
        headerLayout?.setBackgroundResource(R.drawable.only_bottom_radius)

        themeSwitch?.apply {
            setOnCheckedChangeListener(null)
            thumbDrawable = AppCompatResources.getDrawable(activity, R.drawable.theme_thumb)
            trackDrawable = AppCompatResources.getDrawable(activity, R.drawable.theme_track)
            setBackgroundResource(R.drawable.btn_background_selected)
            isChecked = isDarkModeEnabled()
            setOnCheckedChangeListener { _, enabled -> ThemeManager.setDarkMode(activity, enabled) }
        }
    }

    private fun updateTitle(destinationId: Int) {
        activity.supportActionBar?.title = activity.getString(R.string.toolbar_title)
    }
}
