package uz.kabir.checkeyesight.bluetoothconnect

import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

/**
 * One line is one protocol message. Classic Bluetooth is a byte stream, so a
 * single read must never be treated as a complete application message.
 */
class BluetoothMessageConnection(
    private val socket: BluetoothSocket,
    private val onMessage: (String) -> Unit,
    private val onDisconnected: (IOException?) -> Unit,
) : Thread("BluetoothMessageConnection") {

    private val reader = BufferedReader(InputStreamReader(socket.inputStream, StandardCharsets.UTF_8))
    private val writer = BufferedWriter(OutputStreamWriter(socket.outputStream, StandardCharsets.UTF_8))

    @Volatile
    private var closed = false

    override fun run() {
        var failure: IOException? = null
        try {
            while (!closed) {
                val message = reader.readLine() ?: break
                if (message.isNotBlank()) onMessage(message)
            }
        } catch (error: IOException) {
            if (!closed) failure = error
        } finally {
            close()
            onDisconnected(failure)
        }
    }

    @Synchronized
    fun send(message: String): Boolean {
        if (closed) return false
        return try {
            writer.write(message)
            writer.newLine()
            writer.flush()
            true
        } catch (_: IOException) {
            close()
            false
        }
    }

    fun close() {
        if (closed) return
        closed = true
        runCatching { reader.close() }
        runCatching { writer.close() }
        runCatching { socket.close() }
    }
}
