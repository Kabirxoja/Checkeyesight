package uz.kabir.checkeyesight.home

import android.app.Activity.RESULT_OK
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.LoadAdError
import uz.kabir.checkeyesight.ads.AdManager
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.databinding.FragmentHomeBinding
import uz.kabir.checkeyesight.tablayout.MyPagerAdapter


class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var appUpdateManager: AppUpdateManager
    private lateinit var activityResultLauncher: ActivityResultLauncher<IntentSenderRequest>


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val onBackPressedCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {

                val builder = android.app.AlertDialog.Builder(context)
                val dialogView: View = layoutInflater.inflate(R.layout.custom_dialog_info, null)
                builder.setView(dialogView)

                val cancel = dialogView.findViewById<Button>(R.id.dialog_cancel_button)
                val start = dialogView.findViewById<Button>(R.id.dialog_start_button)

                val dialogTitle = dialogView.findViewById<TextView>(R.id.dialog_title)
                val infoTitle = dialogView.findViewById<TextView>(R.id.info_title)
                infoTitle.visibility = View.GONE

                start.text = getString(R.string.answer_yes)
                cancel.text = getString(R.string.answer_no)

                dialogTitle.text = getString(R.string.close_app_question)

                val dialog = builder.create()
                dialog.show()

                cancel.setOnClickListener {
                    dialog.dismiss()
                }
                start.setOnClickListener {
                    activity?.finish()
                }
                dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        /*      In App Update       */
        appUpdateManager = AppUpdateManagerFactory.create(requireContext())

        // Initialize Activity Result Launcher
        activityResultLauncher = registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result: ActivityResult ->
            if (result.resultCode != RESULT_OK) {
                Toast.makeText(requireContext(), R.string.update_failed, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), R.string.update_successful, Toast.LENGTH_SHORT).show()
            }
        }

        checkForUpdate()

        binding.viewpager.adapter = MyPagerAdapter(this)

        TabLayoutMediator(binding.tabs, binding.viewpager) { tab, position ->
            when (position) {
                0 -> tab.text = getString(R.string.tab_layout1)
                1 -> tab.text = getString(R.string.tab_layout2)
            }
        }.attach()
        applyThemeResources()

        // Banner
        bannerAdmob()
        AdManager.preload(requireContext())
    }

    private fun bannerAdmob() {
        val adView = binding.bannerAdView
        adView.visibility = View.GONE
        adView.alpha = 0f
        val adRequest = AdRequest.Builder().build()
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                if (_binding == null) return
                adView.visibility = View.VISIBLE
                adView.animate().cancel()
                adView.animate().alpha(1f).setDuration(180L).start()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                adView.animate().cancel()
                adView.alpha = 0f
                adView.visibility = View.GONE
            }
        }
        adView.loadAd(adRequest)
    }

    private fun checkForUpdate() {
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                // Request an immediate update
                requestUpdate(appUpdateInfo)
            }
        }
    }

    /* Start an update */
    private fun requestUpdate(appUpdateInfo: AppUpdateInfo) {
        appUpdateManager.startUpdateFlowForResult(
            // Pass the intent that is returned by 'getAppUpdateInfo()'.
            appUpdateInfo,
            // an activity result launcher registered via registerForActivityResult
            activityResultLauncher,
            AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE)
                .setAllowAssetPackDeletion(true)
                .build()
        )
    }

    // Checks that the update is not stalled during 'onResume()'
    override fun onResume() {
        super.onResume()
        // Resume update if it was interrupted
        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                // If an in-app update is already running, resume the update.
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    activityResultLauncher,
                    AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                )
            }
        }
    }

    fun getNotificationIndex() {
        val navController = findNavController()
        val entry = navController.getBackStackEntry(R.id.homeFragment)
        val handle = entry.savedStateHandle

        // once to read
        val tabIndex = handle.get<Int>("OPEN_TAB_INDEX")
        if (tabIndex != null) {
            Log.d("NOTIFICATION_TEST", "home (direct get) = $tabIndex")

            binding.viewpager.post {
                binding.viewpager.setCurrentItem(tabIndex, false)
            }

            // after using remove
            handle.remove<Int>("OPEN_TAB_INDEX")
        }

        // if data comes again
        handle.getLiveData<Int>("OPEN_TAB_INDEX")
            .observe(viewLifecycleOwner) { index ->
                Log.d("NOTIFICATION_TEST", "home (observe) = $index")
                binding.viewpager.post {
                    binding.viewpager.setCurrentItem(index, false)
                }
                handle.remove<Int>("OPEN_TAB_INDEX")
            }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applyThemeResources(newConfig)
    }

    private fun applyThemeResources(configuration: Configuration = resources.configuration) {
        val currentBinding = _binding ?: return
        val context = requireContext()
        val isNightMode = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES

        val tabBackground = ContextCompat.getColor(
            context,
            if (isNightMode) R.color.tab_dark_background else R.color.tab_light_background,
        )
        val selectedTabBackground = ContextCompat.getColor(
            context,
            if (isNightMode) R.color.tab_dark_selected_background else R.color.tab_light_selected_background,
        )
        val tabText = ContextCompat.getColor(
            context,
            if (isNightMode) R.color.tab_dark_text else R.color.tab_light_text,
        )
        val selectedTabText = ContextCompat.getColor(
            context,
            if (isNightMode) R.color.tab_dark_selected_text else R.color.tab_light_selected_text,
        )

        currentBinding.root.setBackgroundColor(ContextCompat.getColor(context, R.color.surface_color))
        currentBinding.tabs.background = roundedTabDrawable(tabBackground)
        currentBinding.tabs.setTabTextColors(tabText, selectedTabText)
        val tabStrip = currentBinding.tabs.getChildAt(0) as? ViewGroup
        repeat(tabStrip?.childCount ?: 0) { index ->
            tabStrip?.getChildAt(index)?.background = StateListDrawable().apply {
                addState(
                    intArrayOf(android.R.attr.state_selected),
                    roundedTabDrawable(selectedTabBackground),
                )
                addState(intArrayOf(), roundedTabDrawable(tabBackground))
            }
        }
    }

    private fun roundedTabDrawable(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 16f * resources.displayMetrics.density
        setColor(color)
    }

    override fun onCreateOptionsMenu(menu1: Menu, inflater1: MenuInflater) {
        super.onCreateOptionsMenu(menu1, inflater1)
        inflater1.inflate(R.menu.action_menu, menu1)
        menu1.findItem(R.id.info_uz).isVisible = false
    }

    override fun onDestroyView() {
        binding.bannerAdView.destroy()
        super.onDestroyView()
        _binding = null
    }

}
