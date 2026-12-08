package com.example.plantcare.model

/**
 * Where the Bluetooth link to the ESP32 currently is: idle, waiting for the sleeping sensor to wake
 * up, connecting to it, or connected and receiving a reading.
 */
enum class ConnectionStatus { Disconnected, Scanning, Connecting, Connected }

/**
 * Everything the UI needs to know about the Bluetooth link: its [status], the latest text received,
 * when the last reading arrived, the latest watering progress and the reason for the last failure,
 * if any.
 */
data class SensorConnection(
    val status: ConnectionStatus = ConnectionStatus.Disconnected,
    val lastMessage: String? = null,     // short note about the last sync, for example "3 new readings"
    val lastSyncMillis: Long? = null,    // when the last batch of readings arrived (milliseconds since 1970), or null if none yet
    val wateringStatus: String? = null,  // latest valve report, e.g. "WATERING 350", "DONE 348", "ERROR BUSY"
    val error: String? = null,           // why the last connection attempt failed, if it did
)