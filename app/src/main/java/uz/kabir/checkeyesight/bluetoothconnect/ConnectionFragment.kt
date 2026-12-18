package uz.kabir.checkeyesight.bluetoothconnect


import android.Manifest
import android.app.Activity.RESULT_OK
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.databinding.FragmentChoosingConnectionBinding


class ConnectionFragment : Fragment() {

    private var _binding: FragmentChoosingConnectionBinding? = null
    private val binding get() = _binding!!
    private val bluetoothAdapter by lazy {
        BluetoothAdapter.getDefaultAdapter()
    }
    private var pendingDestination: Int? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentChoosingConnectionBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        checkBluetoothPermissions()

        binding.readBtn.setOnClickListener {
            openBluetoothRole(R.id.action_choosingConnection_to_readFragment)
        }

        binding.writeBtn.setOnClickListener {
            openBluetoothRole(R.id.action_choosingConnection_to_writeFragment)
        }

    }

    private fun openBluetoothRole(destination: Int) {
        pendingDestination = destination
        when {
            bluetoothAdapter == null -> Toast.makeText(context, R.string.bluetooth_not_supported, Toast.LENGTH_SHORT).show()
            !hasBluetoothPermissions() -> checkBluetoothPermissions()
            !isBluetoothEnabled() -> enableBluetooth()
            else -> navigateToPendingDestination()
        }
    }

    private fun navigateToPendingDestination() {
        pendingDestination?.let(findNavController()::navigate)
        pendingDestination = null
    }

    // Check if device supports Bluetooth and permissions are granted
    private fun checkBluetoothPermissions() {
        if (!hasBluetoothPermissions()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                bluetoothPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.BLUETOOTH_ADVERTISE,
                    )
                )
            } else {
                bluetoothPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
            }
        }
    }

    // Permission request launcher
    private val bluetoothPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val granted = permissions.all { it.value }
            if (granted) {
                openBluetoothRole(pendingDestination ?: return@registerForActivityResult)
            } else {
                Toast.makeText(context, R.string.bluetooth_permission_denied, Toast.LENGTH_SHORT).show()
            }
        }

    private fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.BLUETOOTH_ADVERTISE
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    // Check if Bluetooth is enabled
    private fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    // Enable Bluetooth via system dialog
    private fun enableBluetooth() {
        if (bluetoothAdapter == null) {
            Toast.makeText(context, R.string.bluetooth_not_supported, Toast.LENGTH_SHORT).show()
            return
        }

        if (!isBluetoothEnabled()) {
            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            requestBluetoothLauncher.launch(intent)
        }
    }

    // Enable Bluetooth launcher
    private val requestBluetoothLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                navigateToPendingDestination()
            } else {
                Toast.makeText(context, R.string.bluetooth_unavailable, Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onPrepareOptionsMenu(menu: Menu) {
        super.onPrepareOptionsMenu(menu)
        menu.removeItem(R.id.info_uz)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
