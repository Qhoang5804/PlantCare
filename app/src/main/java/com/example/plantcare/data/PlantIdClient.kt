package com.example.plantcare.data

import android.graphics.Bitmap
import android.util.Base64
import com.example.plantcare.model.IdentifyState
import com.example.plantcare.model.PlantSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Sends a photo to the Plant.id service and turns the answer into a short list of matches. Each
 * identification costs one credit on your Plant.id account. The key comes from [ApiKeys].
 */
object PlantIdClient {
    // details= chooses the extra fields to get back for each match
    private const val ENDPOINT =
        "https://api.plant.id/v3/identification?details=common_names,best_watering,best_light_condition&language=en"
    private const val MAX_SUGGESTIONS = 3

    /**
     * Identifies the plant in [photo]. The photo is compressed to a JPEG and sent as base64 text in
     * a JSON request, with the key in the Api-Key header. Returns [IdentifyState.Results] with up to
     * three matches, or [IdentifyState.Error] with a plain-words explanation (no key, no internet,
     * key rejected and so on). Runs on a background thread, so it is safe to call from the main one.
     */
    suspend fun identify(photo: Bitmap): IdentifyState = withContext(Dispatchers.IO) {
        val key = ApiKeys.PLANT_ID
        if (key.isBlank() || key.startsWith("PASTE")) {
            return@withContext IdentifyState.Error("No Plant.id API key yet. Paste your key into ApiKeys.kt and rebuild the app.")
        }
        try {
            val jpeg = ByteArrayOutputStream().also { photo.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
            val body = JSONObject()
                .put("images", JSONArray().put(Base64.encodeToString(jpeg, Base64.NO_WRAP)))
                .toString()

            val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Api-Key", key)
            }
            try {
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code in 200..299) {
                    parse(connection.inputStream.bufferedReader().use { it.readText() })
                } else {
                    val text = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    IdentifyState.Error(describeError(code, text))
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            IdentifyState.Error("Could not reach Plant.id. Check the tablet's internet connection.")
        } catch (e: JSONException) {
            IdentifyState.Error("Plant.id sent an answer the app could not read.")
        }
    }

    /** Turns an HTTP error code from Plant.id into a sentence for the user. */
    private fun describeError(code: Int, body: String): String = when (code) {
        401, 403 -> "Plant.id did not accept the API key (code $code). Check the key in ApiKeys.kt."
        429 -> "Plant.id says there have been too many requests. Try again in a moment."
        else -> "Plant.id returned error $code. ${body.take(150)}".trim()
    }

    /**
     * Reads the JSON answer: whether it looks like a plant, and the top matches with their common
     * names and care paragraphs. Fields the service leaves out come out as null.
     */
    private fun parse(text: String): IdentifyState {
        val result = JSONObject(text).optJSONObject("result")
            ?: return IdentifyState.Error("Plant.id sent an answer without a result.")

        val isPlant = result.optJSONObject("is_plant")?.let { if (it.isNull("binary")) null else it.optBoolean("binary") }
        val array = result.optJSONObject("classification")?.optJSONArray("suggestions") ?: JSONArray()

        val suggestions = (0 until minOf(array.length(), MAX_SUGGESTIONS)).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            val details = item.optJSONObject("details")
            val commonNames = details?.optJSONArray("common_names")
            PlantSuggestion(
                scientificName = item.optString("name"),
                commonName = commonNames?.takeIf { it.length() > 0 }?.optString(0)?.takeIf { it.isNotBlank() },
                probability = item.optDouble("probability", 0.0).toFloat(),
                bestWatering = details?.stringOrNull("best_watering"),
                bestLight = details?.stringOrNull("best_light_condition"),
            )
        }
        return IdentifyState.Results(isPlant, suggestions)
    }

    /** The text under [key], or null if it is missing, null or blank. */
    private fun JSONObject.stringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}