package uz.kabir.checkeyesight.bluetoothconnect

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import uz.kabir.checkeyesight.R
import uz.kabir.checkeyesight.databinding.FragmentWriteBinding
import java.io.IOException
import java.util.LinkedHashMap
import java.util.UUID

/** Controller device: connects to the screen device and sends one answer at a time. */
class WriteFragment : Fragment() {
    private var _binding: FragmentWriteBinding? = null
    private val binding get() = _binding!!
    private val mainHandler = Handler(Looper.getMainLooper())
    private val bluetoothAdapter: BluetoothAdapter? by lazy { BluetoothAdapter.getDefaultAdapter() }
    private val devicesByAddress = LinkedHashMap<String, BluetoothDevice>()
    private var connection: BluetoothMessageConnection? = null
    private var connectingSocket: BluetoothSocket? = null
    private var pendingPairDevice: BluetoothDevice? = null
    private var receiverRegistered = false

    private val discoveryReceiver = object : BroadcastReceiver() {
        @Suppress("DEPRECATION")
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
                    devicesByAddress[device.address] = device
                    updateDeviceList()
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
                    val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    if (device.address == pendingPairDevice?.address && state == BluetoothDevice.BOND_BONDED) {
                        pendingPairDevice = null
                        connectTo(device)
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    if (_binding != null && connection == null) binding.status.setText(R.string.bluetooth_select_device)
                }
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWriteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        showDeviceSearch()
        binding.lvDevices.emptyView = binding.emptyDevices
        updateDeviceList()
        setAnswerControls(false)
        if (bluetoothAdapter?.isEnabled != true || !hasBluetoothPermissions()) {
            binding.status.setText(R.string.bluetooth_unavailable)
            binding.btnListDevices.isEnabled = false
        }
        implementListeners()
    }

    @SuppressLint("MissingPermission")
    private fun implementListeners() {
        binding.btnListDevices.setOnClickListener {
            startDeviceDiscovery()
        }
        binding.lvDevices.setOnItemClickListener { _, _, position, _ ->
            val device = devicesByAddress.values.elementAt(position)
            if (device.bondState == BluetoothDevice.BOND_BONDED) connectTo(device) else pairThenConnect(device)
        }
        binding.tvOptionOne.setOnClickListener { sendAnswer("1", binding.tvOptionOne) }
        binding.tvOptionTwo.setOnClickListener { sendAnswer("2", binding.tvOptionTwo) }
        binding.tvOptionThree.setOnClickListener { sendAnswer("3", binding.tvOptionThree) }
        binding.tvOptionFour.setOnClickListener { sendAnswer("4", binding.tvOptionFour) }
    }

    @SuppressLint("MissingPermission")
    private fun startDeviceDiscovery() {
        if (!hasBluetoothPermissions()) return showPermissionError()
        val adapter = bluetoothAdapter ?: return
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requireContext().registerReceiver(discoveryReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                requireContext().registerReceiver(discoveryReceiver, filter)
            }
            receiverRegistered = true
        }
        devicesByAddress.clear()
        adapter.bondedDevices.forEach { devicesByAddress[it.address] = it }
        updateDeviceList()
        binding.status.setText(R.string.bluetooth_searching)
        adapter.cancelDiscovery()
        if (!adapter.startDiscovery()) binding.status.setText(R.string.bluetooth_discovery_failed)
    }

    @SuppressLint("MissingPermission")
    private fun updateDeviceList() {
        if (_binding == null) return
        binding.lvDevices.adapter = object : ArrayAdapter<BluetoothDevice>(
            requireContext(), 0, devicesByAddress.values.toList()
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: layoutInflater.inflate(R.layout.item_bluetooth_device, parent, false)
                val device = getItem(position) ?: return row
                row.findViewById<TextView>(R.id.device_name).text =
                    device.name ?: getString(R.string.unknown_device)
                row.findViewById<TextView>(R.id.device_address).text = device.address
                row.findViewById<TextView>(R.id.device_state).setText(
                    if (device.bondState == BluetoothDevice.BOND_BONDED) R.string.device_paired
                    else R.string.tap_to_pair
                )
                return row
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun pairThenConnect(device: BluetoothDevice) {
        if (!hasBluetoothPermissions()) return showPermissionError()
        pendingPairDevice = device
        binding.status.text = getString(R.string.bluetooth_pairing, device.name ?: getString(R.string.unknown_device))
        if (!device.createBond()) {
            pendingPairDevice = null
            binding.status.setText(R.string.bluetooth_pairing_failed)
        }
    }

    private fun sendAnswer(answer: String, selected: View) {
        if (connection?.send(answer) != true) {
            binding.status.setText(R.string.bluetooth_connection_lost)
            return
        }
        clearBtnSelected()
        selected.isSelected = true
        // The screen device sends "ready" only after rendering the next symbol.
        setAnswerControls(false)
    }

    @SuppressLint("MissingPermission")
    private fun connectTo(device: BluetoothDevice) {
        if (!hasBluetoothPermissions()) return showPermissionError()
        connection?.close()
        binding.status.setText(R.string.bluetooth_listening)
        binding.btnListDevices.isEnabled = false
        Thread {
            try {
                bluetoothAdapter?.cancelDiscovery()
                val socket = device.createRfcommSocketToServiceRecord(MY_UUID)
                connectingSocket = socket
                socket.connect()
                connectingSocket = null
                val newConnection = BluetoothMessageConnection(
                    socket,
                    onMessage = { message -> mainHandler.post { handleMessage(message) } },
                    onDisconnected = { mainHandler.post { showDisconnected() } },
                )
                connection = newConnection
                mainHandler.post { binding.status.setText(R.string.bluetooth_connected) }
                newConnection.start()
            } catch (_: IOException) {
                mainHandler.post {
                    if (_binding != null) {
                        binding.status.setText(R.string.bluetooth_connection_failed)
                        binding.btnListDevices.isEnabled = true
                    }
                }
            }
        }.start()
    }

    private fun handleMessage(message: String) {
        when {
            message == "started" -> {
                binding.rlFindDevices.visibility = View.GONE
                binding.connectionImage.visibility = View.GONE
                binding.screenHint.visibility = View.GONE
                binding.linearVariants.visibility = View.VISIBLE
                dialogScreen(Eye.LEFT)
            }
            message == "ready" -> {
                clearBtnSelected()
                setAnswerControls(true)
            }
            message == "finishing" -> dialogScreen(Eye.RIGHT)
            message.startsWith("restart|") -> showResult(message.removePrefix("restart|"))
        }
    }

    private fun showResult(payload: String) {
        val values = payload.split("|", limit = 2)
        if (values.size != 2) {
            binding.status.setText(R.string.bluetooth_connection_failed)
            return
        }
        val (rightEye, leftEye) = values
        val dialogView = layoutInflater.inflate(R.layout.custom_dialog_result, null)
        val dialog = AlertDialog.Builder(requireContext(), R.style.myFullscreenAlertDialogStyle)
            .setView(dialogView).setCancelable(false).create()
        dialogView.findViewById<TextView>(R.id.dialog_title).setText(R.string.result)
        dialogView.findViewById<TextView>(R.id.info_title).apply {
            gravity = Gravity.CENTER
            text = "${getString(R.string.right_eye)}: $rightEye\n${getString(R.string.left_eye)}: $leftEye"
        }
        dialogView.findViewById<Button>(R.id.dialog_cancel_button).setOnClickListener {
            connection?.send("no")
            dialog.dismiss()
            findNavController().navigate(R.id.homeFragment)
        }
        dialogView.findViewById<Button>(R.id.dialog_start_button).setOnClickListener {
            connection?.send("yes")
            dialog.dismiss()
            dialogScreen(Eye.LEFT)
            setAnswerControls(true)
        }
        dialog.show()
        dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
    }

    private fun dialogScreen(eye: Eye) {
        val dialogView = layoutInflater.inflate(R.layout.custom_dialog_bluetooth, null)
        val dialog = AlertDialog.Builder(requireContext(), R.style.myFullscreenAlertDialogStyle)
            .setView(dialogView).setCancelable(false).create()
        val title = dialogView.findViewById<TextView>(R.id.text)
        val image = dialogView.findViewById<ImageView>(R.id.left_right_image_bluetooth)
        if (eye == Eye.RIGHT) {
            image.setImageResource(R.drawable.vp_close_left_eye)
            title.setText(R.string.close_left_eye)
        } else {
            image.setImageResource(R.drawable.vp_close_right_eye)
            title.setText(R.string.close_right_eye)
        }
        dialogView.findViewById<Button>(R.id.button_continue).setOnClickListener {
            if (eye == Eye.RIGHT) {
                connection?.send("yesNext")
            }
            // Both the first-eye and second-eye instruction dialogs gate input.
            // Once the operator acknowledges the instruction, answers may be sent.
            setAnswerControls(true)
            dialog.dismiss()
        }
        dialog.show()
        dialog.window?.setGravity(Gravity.CENTER_VERTICAL)
        dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
    }

    private fun setAnswerControls(enabled: Boolean) {
        if (_binding == null) return
        listOf(binding.tvOptionOne, binding.tvOptionTwo, binding.tvOptionThree, binding.tvOptionFour)
            .forEach {
                it.isEnabled = enabled
                it.alpha = if (enabled) 1f else 0.5f
            }
    }

    private fun clearBtnSelected() {
        if (_binding == null) return
        binding.tvOptionOne.isSelected = false
        binding.tvOptionTwo.isSelected = false
        binding.tvOptionThree.isSelected = false
        binding.tvOptionFour.isSelected = false
    }

    private fun showDisconnected() {
        if (_binding != null) {
            binding.status.setText(R.string.bluetooth_connection_lost)
            setAnswerControls(false)
            binding.btnListDevices.isEnabled = true
            showDeviceSearch()
        }
    }

    private fun showDeviceSearch() {
        binding.connectionImage.visibility = View.VISIBLE
        binding.screenHint.visibility = View.VISIBLE
        binding.rlFindDevices.visibility = View.VISIBLE
        binding.linearVariants.visibility = View.GONE
    }

    private fun hasBluetoothPermissions() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun showPermissionError() {
        Toast.makeText(requireContext(), R.string.bluetooth_permission_required, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        bluetoothAdapter?.cancelDiscovery()
        if (receiverRegistered) {
            runCatching { requireContext().unregisterReceiver(discoveryReceiver) }
            receiverRegistered = false
        }
        connectingSocket?.runCatching { close() }
        connectingSocket = null
        connection?.close()
        connection = null
        mainHandler.removeCallbacksAndMessages(null)
        _binding = null
        super.onDestroyView()
    }

    private enum class Eye { LEFT, RIGHT }

    private companion object {
        val MY_UUID: UUID = UUID.fromString("58e0a7d7-eebc-11d8-9669-0800200c9a66")
    }
}
