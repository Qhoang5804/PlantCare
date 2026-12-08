package com.example.plantcare

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.plantcare.data.BleSensorClient
import com.example.plantcare.data.PlantDatabase
import com.example.plantcare.data.PlantIdClient
import com.example.plantcare.data.PlantRepository
import com.example.plantcare.data.SensorRepository
import com.example.plantcare.data.SensorSettings
import com.example.plantcare.model.IdentifyState
import com.example.plantcare.model.NewPlantDraft
import com.example.plantcare.model.Plant
import com.example.plantcare.model.PlantSuggestion
import com.example.plantcare.model.SensorConnection
import com.example.plantcare.model.SensorReadings
import com.example.plantcare.model.WaterLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Holds the app's state and handles user actions, so the screens stay simple. It survives screen
 * rotation. It talks to [PlantRepository] for saved plants, [SensorRepository] for the shared sensor
 * readings and [BleSensorClient] for the Bluetooth link to the ESP32.
 */
class PlantsViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = PlantRepository(
        dao = PlantDatabase.get(app).plantDao(),
        photoDir = File(app.filesDir, "photos"),
    )
    private val sensorRepository = SensorRepository(PlantDatabase.get(app).readingDao())
    private val bleClient = BleSensorClient(app) { batch ->
        viewModelScope.launch { sensorRepository.addBatch(batch) }
    }

    private val settings = SensorSettings(app)

    init {
        // Show the last known reading right away, even though the sensor is probably asleep
        viewModelScope.launch { sensorRepository.loadLatest() }

        // Give the Bluetooth client the moisture target to send at each sync, and learn when the
        // sensor has accepted it
        bleClient.targetRaw = SensorRepository.percentToRaw(settings.targetPercent.value)
        bleClient.onTargetDelivered = { raw ->
            if (raw == SensorRepository.percentToRaw(settings.targetPercent.value)) {
                settings.markDelivered(settings.targetPercent.value)
            }
        }
    }

    /**
     * The water level to use each time the soil is below the target, as a WaterLevel code: the level
     * of the plant the valve is connected to, or null if no plant has been chosen (then the sensor
     * waters nothing). It follows the plant's water level automatically.
     */
    val currentLevel: StateFlow<Int?> =
        combine(repository.plants, settings.valvePlantId) { plants, id -> plants.firstOrNull { it.id == id }?.waterLevel?.code }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Hand every new level to the Bluetooth client, which sends it at the next sync, and learn
        // when the sensor has accepted it
        viewModelScope.launch { currentLevel.collect { bleClient.level = it } }
        bleClient.onLevelDelivered = { level ->
            if (level == currentLevel.value) settings.markLevelDelivered(level)
        }
    }

    /** The id of the plant the valve waters, or null if none has been chosen. */
    val valvePlantId: StateFlow<Int?> = settings.valvePlantId

    /**
     * Chooses which plant the valve waters ([plantId]), or none (null). The sensor will give that
     * plant's water amount each time it waters.
     */
    fun setValvePlant(plantId: Int?) = settings.setValvePlantId(plantId)

    /** The moisture the sensor should keep the soil at, in percent. Shared by all plants. */
    val moistureTargetPercent: StateFlow<Int> = settings.targetPercent

    /**
     * True once the sensor has confirmed it holds the current moisture target and, if a plant is
     * connected to the valve, the current water level.
     */
    val moistureTargetSynced: StateFlow<Boolean> =
        combine(settings.targetPercent, settings.deliveredPercent, currentLevel, settings.deliveredLevel) {
                target, deliveredTarget, level, deliveredLevel ->
            target == deliveredTarget && (level == null || level == deliveredLevel)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /**
     * Saves a new moisture target. It is sent to the sensor at its next Bluetooth window, so it can
     * take up to a few hours to arrive; [moistureTargetSynced] tells when it has.
     */
    fun setMoistureTarget(percent: Int) {
        settings.setTargetPercent(percent)
        bleClient.targetRaw = SensorRepository.percentToRaw(settings.targetPercent.value)
    }

    /** Always reflects what is in the database. */
    val plants: StateFlow<List<Plant>> = repository.plants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Shared by every profile: there is one physical sensor. */
    val readings: StateFlow<SensorReadings> = sensorRepository.readings

    /** Bluetooth link to the ESP32 (for now it only carries the Hello World test message). */
    val sensorConnection: StateFlow<SensorConnection> = bleClient.state

    /** null means "nothing chosen yet"; the UI then shows the first plant. */
    var selectedPlantId by mutableStateOf<Int?>(null)
        private set

    /** Non-null while the Add plant form is open. */
    var draft by mutableStateOf<NewPlantDraft?>(null)
        private set

    /** Whether the AI plant ID tip is currently expanded in the list. */
    var showIdentifierTip by mutableStateOf(false)
        private set

    /**
     * Shows the given plant on the right. Also closes the Add plant form if it is open, discarding
     * what was typed.
     */
    fun selectPlant(id: Int) {
        draft = null   // picking a plant closes an open Add plant form
        selectedPlantId = id
    }

    /** Shows or hides the AI plant ID tip. */
    fun toggleIdentifierTip() { showIdentifierTip = !showIdentifierTip }

    // ----- Add plant -----

    /**
     * Opens a blank Add plant form. Does nothing if the form is already open, so a second tap does
     * not wipe a half-filled form.
     */
    fun startAddingPlant() {
        if (draft == null) draft = NewPlantDraft()
    }

    /**
     * Replaces the form contents with [newDraft]. Called on every keystroke, photo or slider change.
     * Nothing is saved yet.
     */
    fun updateDraft(newDraft: NewPlantDraft) { draft = newDraft }

    /** Closes the Add plant form and throws away whatever was entered. */
    fun cancelAddingPlant() { draft = null }

    /**
     * Saves the form as a new plant, selects it and closes the form. Ignored if the name is blank.
     * The saving runs in the background.
     */
    fun savePlant() {
        val d = draft ?: return
        if (d.name.isBlank()) return
        viewModelScope.launch {
            val id = repository.addPlant(d.name.trim(), d.location.trim(), d.waterLevel, d.photo)
            selectedPlantId = id
            draft = null
        }
    }

    // ----- Identify plant (Plant.id) -----

    /** What the Identify pop-up is showing. Idle means it is closed. */
    var identifyState by mutableStateOf<IdentifyState>(IdentifyState.Idle)
        private set

    /** Which saved plant the pop-up is about, or null if it is about the Add plant form. */
    private var identifyTargetId: Int? = null
    private var identifyJob: Job? = null

    /** Identifies the photo in the Add plant form. Ignored if the form has no photo. */
    fun identifyDraftPlant() {
        val photo = draft?.photo ?: return
        startIdentify(targetId = null) { photo }
    }

    /** Identifies the saved photo of [plant]. Ignored if the plant has no photo. */
    fun identifyPlant(plant: Plant) {
        val file = plant.photo ?: return
        startIdentify(targetId = plant.id) { BitmapFactory.decodeFile(file.path) }
    }

    /**
     * Opens the pop-up with a spinner, loads the photo and sends it to Plant.id in the background,
     * then shows what came back. A request still running from before is cancelled first.
     */
    private fun startIdentify(targetId: Int?, loadPhoto: () -> Bitmap?) {
        identifyJob?.cancel()
        identifyTargetId = targetId
        identifyState = IdentifyState.Loading
        identifyJob = viewModelScope.launch {
            val photo = withContext(Dispatchers.IO) { loadPhoto() }
            identifyState = if (photo == null) {
                IdentifyState.Error("The photo could not be read.")
            } else {
                PlantIdClient.identify(photo)
            }
        }
    }

    /**
     * Gives the plant (or the Add plant form) the name of the match the user picked, then closes
     * the pop-up.
     */
    fun useIdentifiedName(suggestion: PlantSuggestion) {
        val name = suggestion.displayName
        val plantId = identifyTargetId
        if (plantId == null) {
            draft = draft?.copy(name = name)
        } else {
            viewModelScope.launch { repository.setName(plantId, name) }
        }
        dismissIdentify()
    }

    /** Closes the Identify pop-up and cancels any request still in progress. */
    fun dismissIdentify() {
        identifyJob?.cancel()
        identifyState = IdentifyState.Idle
        identifyTargetId = null
    }

    // ----- Existing plants -----

    /**
     * Deletes the plant and its photo. If it was the selected plant the selection is cleared, so the
     * UI falls back to the first remaining plant.
     */
    fun deletePlant(id: Int) {
        if (selectedPlantId == id) selectedPlantId = null
        if (settings.valvePlantId.value == id) settings.setValvePlantId(null)
        viewModelScope.launch { repository.deletePlant(id) }
    }

    /** Saves how much water a plant gets each time: low, medium or heavy. */
    fun setWaterLevel(id: Int, level: WaterLevel) {
        viewModelScope.launch { repository.setWaterLevel(id, level) }
    }

    /** Saves a newly taken photo for a plant, replacing the old one. */
    fun setPhoto(id: Int, photo: Bitmap) {
        viewModelScope.launch { repository.setPhoto(id, photo) }
    }

    // ----- Sensor connection (the UI checks Bluetooth permissions before calling connect) -----

    /**
     * Starts looking for the ESP32 and connects to it. The caller must already have checked the
     * Bluetooth permissions.
     */
    fun connectSensor() = bleClient.connect()

    /** Cancels a search in progress or drops the connection to the ESP32. */
    fun disconnectSensor() = bleClient.disconnect()

    /** Asks the ESP32 to water once with the given level, if it is awake and connected. */
    fun waterNow(level: WaterLevel) = bleClient.waterNow(level.code)

    /** Closes the valve straight away, ending any watering in progress. */
    fun stopWatering() = bleClient.stopWatering()

    /**
     * Called when the ViewModel is destroyed for good. Drops the Bluetooth connection so it is not
     * left open.
     */
    override fun onCleared() {
        bleClient.disconnect()
    }
}