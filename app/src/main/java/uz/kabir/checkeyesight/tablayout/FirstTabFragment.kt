package uz.kabir.checkeyesight.tablayout

import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.ads.AdManager
import uz.kabir.checkeyesight.databinding.FragmentFirstTabBinding
import uz.kabir.checkeyesight.home.HomeFragmentDirections


class FirstTabFragment : Fragment(), AdapterView.OnItemClickListener,
    RecyclerTab1.OnItemClickedListener {

    private var _binding: FragmentFirstTabBinding? = null
    private val binding get() = _binding!!
    private lateinit var recyclerAdapterTab1: RecyclerTab1
    private val navController by lazy(LazyThreadSafetyMode.NONE) { view?.findNavController() }
    private var currentNightMode = Configuration.UI_MODE_NIGHT_UNDEFINED
    private var currentOrientation = Configuration.ORIENTATION_UNDEFINED

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        _binding = FragmentFirstTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val orientation = resources.configuration
        currentNightMode = orientation.uiMode and Configuration.UI_MODE_NIGHT_MASK
        currentOrientation = orientation.orientation
        orientationScreenState(orientation)

        recyclerAdapterTab1 = RecyclerTab1()
        binding.recyclerViewTab1.adapter = recyclerAdapterTab1
        recyclerAdapterTab1.setOnClickListener(this)

        val dataList = mutableListOf(
            DataModelTab(getString(R.string.title1), R.drawable.item_e_chart, true),
            DataModelTab(getString(R.string.title2), R.drawable.item_c_chart, true),
            DataModelTab(getString(R.string.title3), R.drawable.item_snellen_test, false),
            DataModelTab(getString(R.string.title4), R.drawable.item_number_test, false),
            DataModelTab(getString(R.string.title8), R.drawable.item_bluetooth_test, true),
            DataModelTab(getString(R.string.title5), R.drawable.item_colorblindness_test, false),
            DataModelTab(getString(R.string.title6), R.drawable.item_duochrome_test, false),
            DataModelTab(getString(R.string.title7), R.drawable.item_astigmatism, false),
            DataModelTab(getString(R.string.title9), R.drawable.item_amslergrid_test, false),
            DataModelTab(getString(R.string.title10), R.drawable.item_near_vision, false),
            DataModelTab(getString(R.string.title11), R.drawable.item_contrast, false),
        )

        recyclerAdapterTab1.setDataList(dataList)
        AdManager.preload(requireContext())
    }

    override fun onClickedItem(position: Int) {
        openDestination(position)
    }

    override fun onClickedInfo(position: Int) {
        val builder = android.app.AlertDialog.Builder(context)
        val dialogView: View = layoutInflater.inflate(R.layout.custom_dialog_info, null)
        builder.setView(dialogView)

        val cancel = dialogView.findViewById<Button>(R.id.dialog_cancel_button)
        val start = dialogView.findViewById<Button>(R.id.dialog_start_button)

        val dialogTitle = dialogView.findViewById<TextView>(R.id.dialog_title)
        val infoTitle = dialogView.findViewById<TextView>(R.id.info_title)


        when (position) {
            0 -> {
                infoTitle.text = getString(R.string.info_tumbling_E_chart)
                dialogTitle.text = getString(R.string.info_tumbling_E_chart_headline)
            }

            1 -> {
                infoTitle.text = getString(R.string.info_landolt_C_chart)
                dialogTitle.text = getString(R.string.info_landolt_C_chart_headline)
            }

            2 -> {
                infoTitle.text = getString(R.string.info_snellen_chart)
                dialogTitle.text = getString(R.string.info_snellen_chart_headline)
            }

            3 -> {
                infoTitle.text = getString(R.string.info_snellen_number_chart)
                dialogTitle.text = getString(R.string.info_snellen_number_chart_headline)
            }

            4 -> {
                infoTitle.text = getString(R.string.info_bluetooth)
                dialogTitle.text = getString(R.string.title8)
            }

            5 -> {
                infoTitle.text = getString(R.string.info_color_blindness_test)
                dialogTitle.text = getString(R.string.info_color_blindness_dialog)
            }

            6 -> {
                infoTitle.text = getString(R.string.info_duochrome_test)
                dialogTitle.text = getString(R.string.info_duochrome_dialog)
            }

            7 -> {
                infoTitle.text = getString(R.string.info_astigmatism_test)
                dialogTitle.text = getString(R.string.info_astigmatism_dialog)
            }

            8 -> {
                infoTitle.text = getString(R.string.info_amslergrid_test)
                dialogTitle.text = getString(R.string.info_amslergrid_dialog)
            }

            9 -> {
                infoTitle.text = getString(R.string.info_near_vision_dialog)
                dialogTitle.text = getString(R.string.title10)
            }

            10 -> {
                infoTitle.text = getString(R.string.info_contrast)
                dialogTitle.text = getString(R.string.title11)
            }
        }


        val dialog = builder.create()
        dialog.show()

        cancel.setOnClickListener {
            dialog.dismiss()
        }
        start.setOnClickListener {
            openDestination(position) { dialog.dismiss() }
        }

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val recyclerView = _binding?.recyclerViewTab1
        val layoutState = recyclerView?.layoutManager?.onSaveInstanceState()

        if (newConfig.orientation != currentOrientation) {
            currentOrientation = newConfig.orientation
            orientationScreenState(newConfig)
        }

        val newNightMode = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (newNightMode != currentNightMode) {
            currentNightMode = newNightMode
            refreshListTheme(layoutState)
        } else {
            layoutState?.let { recyclerView?.layoutManager?.onRestoreInstanceState(it) }
        }
    }

    private fun refreshListTheme(layoutState: android.os.Parcelable?) {
        if (_binding == null || !::recyclerAdapterTab1.isInitialized) return
        val recyclerView = binding.recyclerViewTab1
        recyclerView.adapter = null
        recyclerView.recycledViewPool.clear()
        recyclerView.adapter = recyclerAdapterTab1
        layoutState?.let { recyclerView.layoutManager?.onRestoreInstanceState(it) }
    }

    private fun orientationScreenState(newConfig: Configuration) {
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            binding.recyclerViewTab1.layoutManager = GridLayoutManager(requireContext(), 2)

        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            binding.recyclerViewTab1.layoutManager = GridLayoutManager(requireContext(), 1)
        }
    }

    override fun onItemClick(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {}

    private fun openDestination(position: Int, beforeNavigation: () -> Unit = {}) {
        val navigate = {
            beforeNavigation()
            navigateToDestination(position)
        }

        if (position in AD_REQUIRED_POSITIONS) {
            navigateWithAd(navigate)
        } else {
            navigate()
        }
    }

    private fun navigateToDestination(position: Int) {
        when (position) {
            0, 1, 2, 3 -> navController?.navigate(
                HomeFragmentDirections.actionHomeFragmentToChooseDistance(position)
            )
            4 -> navController?.navigate(
                HomeFragmentDirections.actionHomeFragmentToChoosingConnectionFragment()
            )
            5 -> navController?.navigate(HomeFragmentDirections.actionHomeFragmentToColorBlindnessTest())
            6 -> navController?.navigate(HomeFragmentDirections.actionHomeFragmentToDuochromeTest())
            7 -> navController?.navigate(HomeFragmentDirections.actionHomeFragmentToLeftEyeTest())
            8 -> navController?.navigate(HomeFragmentDirections.actionHomeFragmentToAmslerGrid())
            9 -> navController?.navigate(HomeFragmentDirections.actionHomeFragmentToNearVisionTest())
            10 -> navController?.navigate(HomeFragmentDirections.actionHomeFragmentToContrastVisionTest())
        }
    }


    private fun navigateWithAd(navigate: () -> Unit) {
        AdManager.showIfReady(
            activity = requireActivity(),
            onUnavailable = {
                if (_binding != null) {
                    Toast.makeText(requireContext(), R.string.ad_not_loaded, Toast.LENGTH_SHORT).show()
                }
            },
            onContinue = navigate,
        )
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        val AD_REQUIRED_POSITIONS = setOf(0, 1, 4)
    }

}
