package com.example.plantcare.model

/**
 * One possible match for a photographed plant, as returned by Plant.id: its scientific name, a
 * common name if there is one, how sure the service is (0 to 1), and the short care paragraphs
 * (in English) when the service has them.
 */
data class PlantSuggestion(
    val scientificName: String,
    val commonName: String?,
    val probability: Float,
    val bestWatering: String?,
    val bestLight: String?,
) {
    /** The name to show and to use for the plant: the common name with a capital letter, else the scientific name. */
    val displayName: String
        get() = commonName?.replaceFirstChar { it.uppercase() } ?: scientificName
}

/**
 * What the Identify dialog is showing: nothing, a request in progress, the matches that came back,
 * or an error message.
 */
sealed interface IdentifyState {
    /** No identification in progress; the dialog is closed. */
    data object Idle : IdentifyState

    /** The photo has been sent and the answer has not arrived yet. */
    data object Loading : IdentifyState

    /** The answer. [isPlant] is false if the service thinks the photo is not a plant, and null if it did not say. */
    data class Results(val isPlant: Boolean?, val suggestions: List<PlantSuggestion>) : IdentifyState

    /** Something went wrong; [message] explains it in plain words. */
    data class Error(val message: String) : IdentifyState
}