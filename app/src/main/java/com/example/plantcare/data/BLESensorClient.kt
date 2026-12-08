package com.example.plantcare.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.example.plantcare.model.ConnectionStatus
import com.example.plantcare.model.SensorConnection
import com.example.plantcare.model.SensorReadings
import com.example.plantcare.model.TimedReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Keeps in touch with the ESP32, which sleeps most of the time and only wakes up now and then for a
 * short Bluetooth window. After [connect] this client waits for the sensor to wake up (it looks for
 * a device advertising our service UUID, see the companion object, so the device name does not
 * matter), connects, receives all the readings the sensor has stored since the last sync (one every
 * 2 hours or so), tells the sensor it can go back to sleep, disconnects,
 * and then goes back to waiting for the next wake-up. It keeps doing this until [disconnect] is
 * called.
 *
 * Callers must check [hasPermissions] before calling [connect]; the UI does this.
 */
@SuppressLint("MissingPermission")
class BleSensorClient(
    context: Context,
    private val onReadings: (List<TimedReading>) -> Unit,
) {

    private val appContext = context.applicationContext
    private val bluetooth: BluetoothAdapter? =
        (appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    private val handler = Handler(Looper.getMainLooper())

    private var gatt: BluetoothGatt? = null
    private var scanning = false

    /**
     * True from the moment the user taps Connect until they tap Stop. While true, the client keeps
     * waiting for the sensor to wake up, instead of giving up after one attempt.
     */
    @Volatile private var autoSync = false

    /** True once we have told the sensor it can go back to sleep during the current connection. */
    @Volatile private var ackSent = false

    /**
     * The readings of the current sync that have arrived so far, by their index in the batch. The
     * sensor sends them round and round until it hears "ACK", so this fills up even if some
     * notifications are missed the first time.
     */
    private val batch = ConcurrentHashMap<Int, ParsedMessage>()

    /**
     * The moisture target to send to the sensor at every sync, as a raw soil sensor number (see
     * [SensorRepository.percentToRaw]), or null to send nothing. Set by the view model.
     */
    @Volatile var targetRaw: Int? = null

    /** Called with the raw target number once the sensor has accepted it. Set by the view model. */
    @Volatile var onTargetDelivered: ((Int) -> Unit)? = null

    /**
     * The water level to send to the sensor at every sync (a WaterLevel code: 0 low, 1 medium,
     * 2 heavy), or null to send nothing. The sensor opens the valve for the time it has set for that
     * level each time it waters. Set by the view model.
     */
    @Volatile var level: Int? = null

    /** Called with the level once the sensor has accepted it. Set by the view model. */
    @Volatile var onLevelDelivered: ((Int) -> Unit)? = null

    /**
     * Commands waiting to be written to the sensor. Android allows only one write at a time, so
     * they go out one after another (see [sendNextQueued]).
     */
    private val commandQueue = java.util.ArrayDeque<String>()

    /** The command that has been written but not yet confirmed by the sensor, or null. Guarded by [commandQueue]. */
    private var inFlightCommand: String? = null

    /** The ESP32's command characteristic, where commands are written. Null until found. */
    private var commandCharacteristic: BluetoothGattCharacteristic? = null

    private val _state = MutableStateFlow(SensorConnection())

    /**
     * The current state of the Bluetooth link, including the last message received and when it
     * arrived. The UI observes this.
     */
    val state: StateFlow<SensorConnection> = _state.asStateFlow()

    /**
     * Starts waiting for the sensor. Checks permissions and that Bluetooth is on, then scans for a
     * device advertising our service, with no time limit, because the sensor may be asleep for hours.
     * Does nothing if already started.
     */
    fun connect() {
        if (autoSync) return
        if (!hasPermissions(appContext)) { fail("Bluetooth permission was not granted."); return }
        val adapter = bluetooth
        if (adapter == null) { fail("This device has no Bluetooth."); return }
        if (!adapter.isEnabled) { fail("Bluetooth is off. Turn it on and try again."); return }

        autoSync = true
        _state.update { it.copy(error = null) }
        startScan()
    }

    /**
     * Stops waiting for the sensor, or drops the connection if one is open. The last reading stays
     * on screen. Safe to call at any time.
     */
    fun disconnect() {
        autoSync = false
        handler.removeCallbacksAndMessages(null)
        stopScan()
        _state.update { it.copy(status = ConnectionStatus.Disconnected, error = null) }
        gatt?.disconnect()   // the callback below closes it
    }

    /**
     * Starts scanning for the sensor. Does nothing if already scanning, already connected or if the
     * user has stopped syncing. The scan has no time limit, because the sensor may be asleep for
     * hours.
     */
    private fun startScan() {
        if (!autoSync || scanning || gatt != null) return
        val scanner = bluetooth?.takeIf { it.isEnabled }?.bluetoothLeScanner
        if (scanner == null) { fail("Bluetooth is off or scanning is not available."); return }

        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE_UUID)).build()
        // Balanced uses far less tablet battery than continuous scanning, and still catches an
        // advertising window of 20 seconds or more.
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_BALANCED).build()

        scanning = true
        _state.update { it.copy(status = ConnectionStatus.Scanning, error = null) }
        scanner.startScan(listOf(filter), settings, scanCallback)
    }

    /**
     * Stops syncing and reports a failure message to the UI, returning to the disconnected state.
     */
    private fun fail(message: String) {
        autoSync = false
        handler.removeCallbacksAndMessages(null)
        stopScan()
        _state.update { it.copy(status = ConnectionStatus.Disconnected, error = message) }
    }

    /** Stops the Bluetooth scan. Does nothing if not scanning. */
    private fun stopScan() {
        if (!scanning) return
        scanning = false
        bluetooth?.bluetoothLeScanner?.stopScan(scanCallback)
    }

    /** Receives scan results. As soon as the ESP32 is seen, stops scanning and connects to it. */
    private val scanCallback = object : ScanCallback() {
        /**
         * Called when a matching device is found, meaning the sensor has woken up. Stops the scan
         * and opens a connection to it. Ignored if an earlier result is already being handled.
         */
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (!scanning) return   // already handling an earlier result
            stopScan()
            _state.update { it.copy(status = ConnectionStatus.Connecting) }
            gatt = result.device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        }

        /** Called if Android could not start or continue the scan. */
        override fun onScanFailed(errorCode: Int) {
            fail("Bluetooth scan failed (code $errorCode).")
        }
    }

    /**
     * Runs shortly after we confirm the reading: closes the connection, so the sensor can go back
     * to sleep without waiting for a timeout.
     */
    private val disconnectAfterAck = Runnable { gatt?.disconnect() }

    /**
     * Receives events from the open connection (connected, services found, data arrived). Android
     * calls these on a background thread.
     */
    private val gattCallback = object : BluetoothGattCallback() {

        /**
         * Called when the link goes up or down. On connect it asks for a bigger message size. On
         * disconnect (the normal end of every sync, since the sensor goes back to sleep, or a failed
         * attempt) it cleans up and, unless the user stopped syncing, goes back to waiting for the
         * sensor's next wake-up.
         */
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                ackSent = false
                batch.clear()
                // Ask for a bigger message size first. The default fits only 20 bytes per update,
                // which would cut off the sensor message. Services are discovered in onMtuChanged.
                if (!g.requestMtu(DESIRED_MTU)) g.discoverServices()
            } else {
                handler.removeCallbacks(disconnectAfterAck)
                g.close()
                gatt = null
                commandCharacteristic = null
                synchronized(commandQueue) { commandQueue.clear(); inFlightCommand = null }
                if (autoSync) {
                    _state.update { it.copy(status = ConnectionStatus.Scanning, error = null) }
                    handler.postDelayed({ startScan() }, RESCAN_DELAY_MS)
                } else {
                    _state.update { it.copy(status = ConnectionStatus.Disconnected) }
                }
            }
        }

        /**
         * Called when the maximum message size has been agreed with the ESP32 (or the request failed,
         * in which case the default small size stays). Either way, the next step is finding the services.
         */
        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
            g.discoverServices()
        }

        /**
         * Called once the ESP32's services are known. Finds our characteristics and asks the ESP32 to
         * push updates (notifications) by switching on a standard setting called the CCCD
         * descriptor. Fails if the service is missing, which usually means the wrong device or
         * mismatched UUIDs.
         */
        @Suppress("DEPRECATION")
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val characteristic = g.getService(SERVICE_UUID)?.getCharacteristic(CHARACTERISTIC_UUID)
            val cccd = characteristic?.getDescriptor(CCCD_UUID)
            commandCharacteristic = g.getService(SERVICE_UUID)?.getCharacteristic(COMMAND_UUID)
            if (characteristic == null || cccd == null) {
                fail("Connected, but the sensor service was not found.")
                g.disconnect()
                return
            }
            g.setCharacteristicNotification(characteristic, true)
            // Tell the ESP32 we want updates pushed to us
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                g.writeDescriptor(cccd)
            }
        }

        /**
         * Called when the ESP32 confirms the notification setting. Only now is the link fully ready,
         * so the state becomes Connected and the reading can arrive.
         */
        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _state.update { it.copy(status = ConnectionStatus.Connected, error = null) }
            } else {
                fail("Could not subscribe to sensor updates (code $status).")
                g.disconnect()
            }
        }

        /**
         * Called when the ESP32 has accepted or rejected a command we wrote. A confirmed TARGET
         * command is reported through [onTargetDelivered]. A confirmed ACK is followed by closing
         * the connection a moment later. A failed watering command is reported through the watering
         * status. Then the next waiting command, if any, is sent.
         */
        override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            val command = synchronized(commandQueue) { inFlightCommand.also { inFlightCommand = null } }
            val ok = status == BluetoothGatt.GATT_SUCCESS
            when {
                command == null -> {}
                command.startsWith(TARGET_PREFIX) ->
                    if (ok) command.removePrefix(TARGET_PREFIX).trim().toIntOrNull()?.let { onTargetDelivered?.invoke(it) }
                command.startsWith(LEVEL_PREFIX) ->
                    if (ok) command.removePrefix(LEVEL_PREFIX).trim().toIntOrNull()?.let { onLevelDelivered?.invoke(it) }
                command == ACK_COMMAND -> {
                    handler.removeCallbacks(disconnectAfterAck)
                    handler.postDelayed(disconnectAfterAck, DISCONNECT_AFTER_ACK_MS)
                }
                else -> if (!ok) _state.update { it.copy(wateringStatus = "ERROR SEND_FAILED") }
            }
            sendNextQueued()
        }

        /**
         * Called each time the ESP32 sends an update, on Android 13 and newer. The data arrives
         * directly as [value].
         */
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            onMessage(value)
        }

        /**
         * The same callback for Android 12 and older, where the data is read from the characteristic
         * object instead.
         */
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            characteristic.value?.let { onMessage(it) }
        }
    }

    /**
     * Handles one text message from the ESP32. Messages starting with STATUS: are watering reports.
     * Anything else is a stored reading such as `M:512;L:340;T:24.5;A:7200;I:2;N:6` (see
     * [parseMessage]). The sensor repeats its readings until it hears "ACK", so each one is kept
     * under its index, and once all N have arrived the batch is passed on (see [completeBatch]).
     */
    @Synchronized
    private fun onMessage(bytes: ByteArray) {
        val text = String(bytes, Charsets.UTF_8)
        if (text.startsWith(STATUS_PREFIX)) {
            val status = text.removePrefix(STATUS_PREFIX).trim()
            _state.update { it.copy(wateringStatus = status) }
            return
        }

        val message = parseMessage(text)
        if (message == null) {
            _state.update { it.copy(lastMessage = text) }
            return
        }
        if (ackSent) return   // the batch is already complete; the sensor is about to go to sleep
        batch[message.index] = message
        if (batch.size >= message.total) completeBatch()
    }

    /**
     * Called when every reading of the batch has arrived. Works out when each one was taken (now
     * minus its age), passes them all on, records the sync time, and tells the sensor it can go back
     * to sleep (see [finishSync]).
     */
    private fun completeBatch() {
        val now = System.currentTimeMillis()
        val readings = batch.values
            .sortedByDescending { it.ageSeconds }   // oldest first
            .map { TimedReading(now - it.ageSeconds * 1000L, it.readings) }
        batch.clear()
        onReadings(readings)
        val count = readings.size
        _state.update {
            it.copy(
                lastMessage = if (count == 1) "1 new reading" else "$count new readings",
                lastSyncMillis = now,
            )
        }
        finishSync()
    }

    /**
     * Called when the whole batch has arrived. Sends the moisture target and the water level (each only
     * if there is one) and then an "ACK" command, which tells the sensor it can clear its stored readings and go back to sleep.
     * The connection is closed a moment after the ACK is confirmed, or after a few seconds anyway if
     * that confirmation never comes. Only runs once per connection, because the sensor repeats its
     * readings until it hears the ACK.
     */
    private fun finishSync() {
        if (ackSent) return
        ackSent = true
        targetRaw?.let { queueCommand("$TARGET_PREFIX$it") }
        level?.let { queueCommand("$LEVEL_PREFIX$it") }
        queueCommand(ACK_COMMAND)
        sendNextQueued()
        handler.postDelayed(disconnectAfterAck, DISCONNECT_FALLBACK_MS)
    }

    /** Adds a command to the list of commands waiting to be sent. */
    private fun queueCommand(command: String) {
        synchronized(commandQueue) { commandQueue.add(command) }
    }

    /**
     * Sends the next waiting command, unless one is already on its way. Each command is sent only
     * after the previous one has been confirmed, because Android allows one write at a time. A
     * command that cannot be started is skipped, so that the ACK still goes out.
     */
    private fun sendNextQueued() {
        while (true) {
            val next = synchronized(commandQueue) {
                if (inFlightCommand != null) return
                commandQueue.poll()
            } ?: return
            if (writeCommand(next)) return
        }
    }

    /**
     * One decoded message from the sensor: the values, how old the reading is, and which reading of
     * the batch it is (counting from 0, out of [total]).
     */
    private class ParsedMessage(
        val readings: SensorReadings,
        val ageSeconds: Long,
        val index: Int,
        val total: Int,
    )

    /**
     * Decodes a sensor message of the form `M:512;L:340;T:24.5;A:7200;I:2;N:6`: soil moisture raw
     * number, light in lux, temperature in °C, age in seconds, this reading's index and the number of
     * readings in the batch. A value the sensor could not measure arrives as `x` and comes out as
     * null. A message without A, I and N (the older format) counts as a single reading of age 0.
     * Returns null for anything else, such as plain text.
     */
    private fun parseMessage(text: String): ParsedMessage? {
        val fields = text.split(";").mapNotNull { part ->
            val colon = part.indexOf(':')
            if (colon > 0) part.substring(0, colon).trim() to part.substring(colon + 1).trim() else null
        }.toMap()

        val moisture = fields["M"]?.toFloatOrNull()
        val light = fields["L"]?.toFloatOrNull()
        val temperature = fields["T"]?.toFloatOrNull()
        val index = fields["I"]?.toIntOrNull()
        val total = fields["N"]?.toIntOrNull()
        val hasValue = moisture != null || light != null || temperature != null
        if (!hasValue && (index == null || total == null)) return null

        return ParsedMessage(
            readings = SensorReadings(
                temperatureC = temperature,
                lightLux = light?.roundToInt(),
                moistureRaw = moisture?.roundToInt(),
            ),
            ageSeconds = fields["A"]?.toLongOrNull() ?: 0L,
            index = index ?: 0,
            total = (total ?: 1).coerceAtLeast(1),
        )
    }

    /**
     * Asks the ESP32 to water once with the given level (a WaterLevel code: 0 low, 1 medium, 2 heavy).
     * The ESP32 uses the open time it has set for that level and enforces its own safety limits.
     * Progress comes back through [state]. Only possible while the sensor is awake and connected.
     */
    fun waterNow(level: Int) = sendWateringCommand("WATER $level")

    /** Asks the ESP32 to close the valve immediately, ending any watering in progress. */
    fun stopWatering() = sendWateringCommand("STOP")

    /**
     * Sends a watering command, or shows an error through the watering status if that is not
     * possible (not connected, or the sensor's firmware has no command support).
     */
    private fun sendWateringCommand(command: String) {
        if (gatt == null || _state.value.status != ConnectionStatus.Connected) {
            _state.update { it.copy(wateringStatus = "ERROR NOT_CONNECTED") }
            return
        }
        if (commandCharacteristic == null) {
            _state.update { it.copy(wateringStatus = "ERROR NO_WATERING_SUPPORT") }
            return
        }
        if (!writeCommand(command)) _state.update { it.copy(wateringStatus = "ERROR SEND_FAILED") }
    }

    /**
     * Writes a short text command to the ESP32's command characteristic. Returns false if that was
     * not possible (not connected, old firmware, or Android refuse writes).
     */
    @Suppress("DEPRECATION")
    private fun writeCommand(command: String): Boolean {
        val g = gatt ?: return false
        val characteristic = commandCharacteristic ?: return false
        synchronized(commandQueue) {
            if (inFlightCommand != null) return false   // another write is still on its way
            inFlightCommand = command
        }
        val bytes = command.toByteArray(Charsets.UTF_8)
        val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(characteristic, bytes, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
                    BluetoothStatusCodes.SUCCESS
        } else {
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            characteristic.value = bytes
            g.writeCharacteristic(characteristic)
        }
        if (!started) synchronized(commandQueue) { inFlightCommand = null }
        return started
    }

    companion object {
        // These must match the UUIDs in the ESP32 sketch
        val SERVICE_UUID: UUID = UUID.fromString("7d1c0001-3a4b-4c5d-9e6f-1a2b3c4d5e6f")
        val CHARACTERISTIC_UUID: UUID = UUID.fromString("7d1c0002-3a4b-4c5d-9e6f-1a2b3c4d5e6f")
        val COMMAND_UUID: UUID = UUID.fromString("7d1c0003-3a4b-4c5d-9e6f-1a2b3c4d5e6f")
        private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private const val STATUS_PREFIX = "STATUS:"
        private const val DESIRED_MTU = 185   // matches BLEDevice::setMTU(185) in the ESP32 sketch
        private const val RESCAN_DELAY_MS = 2_000L           // pause before waiting for the next wake-up
        private const val TARGET_PREFIX = "TARGET "          // command that sets the moisture target
        private const val LEVEL_PREFIX = "LEVEL "            // command that sets the water level (0, 1 or 2)
        private const val ACK_COMMAND = "ACK"                // command that lets the sensor go to sleep
        private const val DISCONNECT_AFTER_ACK_MS = 300L     // pause after the ACK is confirmed, before disconnecting
        private const val DISCONNECT_FALLBACK_MS = 3_000L    // disconnect anyway if the ACK is never confirmed

        /**
         * The runtime permissions this Android version needs. Android 12 and newer use the Bluetooth
         * permissions. Android 11 needs location, because scanning can reveal a person's position.
         */
        fun requiredPermissions(): Array<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            }

        /** True if every permission from [requiredPermissions] has been granted. */
        fun hasPermissions(context: Context): Boolean = requiredPermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }
}