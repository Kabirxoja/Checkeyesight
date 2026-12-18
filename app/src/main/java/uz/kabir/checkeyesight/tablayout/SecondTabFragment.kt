package uz.kabir.checkeyesight.tablayout


import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.databinding.FragmentSecondTabBinding
import uz.kabir.checkeyesight.home.HomeFragmentDirections

class SecondTabFragment : Fragment(), AdapterView.OnItemClickListener, RecyclerTab2.OnItemClickedListener {

    private var _binding: FragmentSecondTabBinding? = null
    private val binding get() = _binding!!
    private lateinit var recylerAdapterTab2: RecyclerTab2
    private val navController by lazy(LazyThreadSafetyMode.NONE) { view?.findNavController() }
    private var currentNightMode = Configuration.UI_MODE_NIGHT_UNDEFINED
    private var currentOrientation = Configuration.ORIENTATION_UNDEFINED

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentSecondTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val orientation = resources.configuration
        currentNightMode = orientation.uiMode and Configuration.UI_MODE_NIGHT_MASK
        currentOrientation = orientation.orientation
        orientationScreenState(orientation)
        applyThemeResources()

        recylerAdapterTab2 = RecyclerTab2(requireContext())
        binding.recyclerViewTab2.adapter = recylerAdapterTab2
        recylerAdapterTab2.setOnClickListener(this)

        val dataList = mutableListOf<DataModelTab>(
            DataModelTab(
                getString(R.string.restoration_of_vision),
                R.drawable.eye_focus,
                false
            ),
            DataModelTab(
                getString(R.string.exercise_for_farsightedness),
                R.drawable.eye_focus,
                false
            ),
            DataModelTab(
                getString(R.string.exercise_for_nearsightedness),
                R.drawable.eye_focus,
                false
            ),
            DataModelTab(
                getString(R.string.relaxation_of_vision),
                R.drawable.eye_focus,
                false
            )

        )
        recylerAdapterTab2.setDataList(dataList)
    }

    override fun onItemClick(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
    }

    override fun onClicked(position: Int) {

        when (position) {
            0 -> {
                navController?.navigate(HomeFragmentDirections.actionHomeFragmentToMainRecovery())
            }
            1 -> {
                navController?.navigate(HomeFragmentDirections.actionHomeFragmentToMainNearsightedness())
            }

            2 -> {
                navController?.navigate(HomeFragmentDirections.actionHomeFragmentToMainFarsightedness())
            }

            3 -> {
                navController?.navigate(HomeFragmentDirections.actionHomeFragmentToMainRelaxation())
            }
        }
    }


    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val recyclerView = _binding?.recyclerViewTab2
        val layoutState = recyclerView?.layoutManager?.onSaveInstanceState()

        if (newConfig.orientation != currentOrientation) {
            currentOrientation = newConfig.orientation
            orientationScreenState(newConfig)
        }

        val newNightMode = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (newNightMode != currentNightMode) {
            currentNightMode = newNightMode
            applyThemeResources()
            refreshListTheme(layoutState)
        } else {
            layoutState?.let { recyclerView?.layoutManager?.onRestoreInstanceState(it) }
        }
    }

    private fun refreshListTheme(layoutState: android.os.Parcelable?) {
        if (_binding == null || !::recylerAdapterTab2.isInitialized) return
        val recyclerView = binding.recyclerViewTab2
        recyclerView.adapter = null
        recyclerView.recycledViewPool.clear()
        recyclerView.adapter = recylerAdapterTab2
        layoutState?.let { recyclerView.layoutManager?.onRestoreInstanceState(it) }
    }

    private fun applyThemeResources() {
        val currentBinding = _binding ?: return
        val surfaceColor = ContextCompat.getColor(requireContext(), R.color.surface_color)
        currentBinding.root.setBackgroundColor(surfaceColor)
        currentBinding.recyclerViewTab2.setBackgroundColor(surfaceColor)
    }

    private fun orientationScreenState(newConfig: Configuration) {
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            binding.recyclerViewTab2.layoutManager = GridLayoutManager(requireContext(), 2)
        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            binding.recyclerViewTab2.layoutManager = GridLayoutManager(requireContext(), 1)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
