package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.db.PalmDatabase
import com.example.data.db.PalmReadingEntity
import com.example.data.db.PalmReadingRepository
import com.example.data.gemini.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.InputStream

sealed class ReadingUiState {
    object Idle : ReadingUiState()
    data class Scanning(val progress: Float, val phase: String) : ReadingUiState()
    data class Success(val reading: PalmReadingResult, val isMock: Boolean, val savedId: Int? = null) : ReadingUiState()
    data class Error(val message: String) : ReadingUiState()
}

data class PresetHand(
    val id: String,
    val name: String,
    val element: String,
    val description: String,
    val keyLinesText: String,
    val iconName: String
)

class PalmViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PalmReadingRepository
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    // UI state for database readings
    private val _historyFlow = MutableStateFlow<List<PalmReadingEntity>>(emptyList())
    val historyFlow: StateFlow<List<PalmReadingEntity>> = _historyFlow.asStateFlow()

    private val _favoritesFlow = MutableStateFlow<List<PalmReadingEntity>>(emptyList())
    val favoritesFlow: StateFlow<List<PalmReadingEntity>> = _favoritesFlow.asStateFlow()

    // UI state for active scan/reading
    private val _readingState = MutableStateFlow<ReadingUiState>(ReadingUiState.Idle)
    val readingState: StateFlow<ReadingUiState> = _readingState.asStateFlow()

    // Currently selected preset or uploaded custom image
    private val _selectedPresetId = MutableStateFlow<String?>("creative_water")
    val selectedPresetId: StateFlow<String?> = _selectedPresetId.asStateFlow()

    private val _customImageUri = MutableStateFlow<Uri?>(null)
    val customImageUri: StateFlow<Uri?> = _customImageUri.asStateFlow()

    private val _customBitmap = MutableStateFlow<Bitmap?>(null)
    val customBitmap: StateFlow<Bitmap?> = _customBitmap.asStateFlow()

    val presets = listOf(
        PresetHand(
            id = "creative_water",
            name = "The Creative",
            element = "Water Hand",
            description = "Long palm, long slender fingers, numerous fine lines. Highly empathetic, intuitive, and artistic.",
            keyLinesText = "Highly curved emotional heart line branching into Mt. Jupiter. Deep, sweeping head line sloping down toward Mt. Luna.",
            iconName = "water"
        ),
        PresetHand(
            id = "pioneer_fire",
            name = "The Pioneer",
            element = "Fire Hand",
            description = "Square or rectangular palm with short fingers, vibrant reddish tone. High energy, charismatic, action-oriented.",
            keyLinesText = "Straight, bold head line indicating razor focus. Prominent destiny line rising cleanly to Mt. Saturn.",
            iconName = "fire"
        ),
        PresetHand(
            id = "healer_earth",
            name = "The Grounded",
            element = "Earth Hand",
            description = "Square palm, short fingers, deep clear lines. Practical, highly reliable, deeply connected to material reality.",
            keyLinesText = "Strong, flawless life line wrapping far around the thumb. Simplified, deep, and heavy major lines.",
            iconName = "earth"
        ),
        PresetHand(
            id = "thinker_air",
            name = "The Visionary",
            element = "Air Hand",
            description = "Square palm with long fingers, thin clear lines. Intellectual, analytical, expressive, thrives in mental fields.",
            keyLinesText = "Exceptionally long, straight head line spanning the hand. High, active Mount of Mercury indicating eloquence.",
            iconName = "air"
        )
    )

    init {
        val database = PalmDatabase.getDatabase(application)
        repository = PalmReadingRepository(database.palmReadingDao())

        // Collect history reactively
        viewModelScope.launch {
            repository.allReadings.collectLatest {
                _historyFlow.value = it
            }
        }
        viewModelScope.launch {
            repository.favoriteReadings.collectLatest {
                _favoritesFlow.value = it
            }
        }
    }

    fun selectPreset(id: String) {
        _selectedPresetId.value = id
        _customImageUri.value = null
        _customBitmap.value = null
    }

    fun setCustomImage(uri: Uri?, contentResolver: android.content.ContentResolver) {
        _selectedPresetId.value = null
        _customImageUri.value = uri
        if (uri != null) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val inputStream: InputStream? = contentResolver.openInputStream(uri)
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    if (bitmap != null) {
                        val scaledBitmap = scaleBitmapDown(bitmap, 800)
                        _customBitmap.value = scaledBitmap
                    } else {
                        Log.e("PalmViewModel", "Decoded bitmap was null")
                    }
                } catch (e: Exception) {
                    Log.e("PalmViewModel", "Error loading bitmap", e)
                }
            }
        } else {
            _customBitmap.value = null
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val originalWidth = bitmap.width
        val originalHeight = bitmap.height
        if (originalWidth <= 0 || originalHeight <= 0) return bitmap

        var newWidth = originalWidth
        var newHeight = originalHeight

        if (originalWidth > originalHeight) {
            if (originalWidth > maxDimension) {
                newHeight = (originalHeight * maxDimension) / originalWidth
                newWidth = maxDimension
            }
        } else if (originalHeight > maxDimension) {
            newWidth = (originalWidth * maxDimension) / originalHeight
            newHeight = maxDimension
        }

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    fun startScan() {
        val preset = presets.find { it.id == _selectedPresetId.value }
        val bitmap = _customBitmap.value

        viewModelScope.launch {
            _readingState.value = ReadingUiState.Scanning(0f, "Initializing optical alignment...")

            val scanPhases = listOf(
                "Detecting skin elasticity and mounting nodes..." to 0.15f,
                "Tracing heart line curvature and branches..." to 0.35f,
                "Measuring intelligence head line angles..." to 0.55f,
                "Analyzing life line vitality depth indexes..." to 0.75f,
                "Interpreting Minor mount elevations (Saturn, Apollo)..." to 0.90f,
                "Synthesizing cosmic reports..." to 0.98f
            )

            for (phase in scanPhases) {
                var currentProgress = _readingState.value.let { state ->
                    if (state is ReadingUiState.Scanning) state.progress else 0f
                }
                while (currentProgress < phase.second) {
                    currentProgress += 0.05f
                    _readingState.value = ReadingUiState.Scanning(currentProgress.coerceAtMost(1f), phase.first)
                    delay(80)
                }
            }

            _readingState.value = ReadingUiState.Scanning(1.0f, "Aligning planetary variables...")
            delay(300)

            // Trigger actual analysis
            runAnalysis(preset, bitmap)
        }
    }

    private suspend fun runAnalysis(preset: PresetHand?, bitmap: Bitmap?) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val isKeyPlaceholder = apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)

        if (isKeyPlaceholder) {
            // Missing AI Studio Secret - Trigger Beautiful Offline Fallback
            Log.d("PalmViewModel", "No valid API key. Falling back to poetic local oracle presets.")
            val mockResult = generateMockReading(preset)
            saveReadingToDb(mockResult, preset?.id, isMock = true)
        } else {
            // We have an API key! Run Gemini analysis
            try {
                val promptText = constructPrompt(preset)
                val request = if (bitmap != null) {
                    val base64 = bitmapToBase64(bitmap)
                    GenerateContentRequest(
                        contents = listOf(
                            Content(
                                parts = listOf(
                                    Part(text = promptText),
                                    Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64))
                                )
                            )
                        ),
                        generationConfig = GenerationConfig(
                            responseMimeType = "application/json",
                            temperature = 0.85
                        ),
                        systemInstruction = Content(
                            parts = listOf(Part(text = "You are PalmAI, an expert mystical palm reader. Analyze palms and ALWAYS generate your output in strict JSON format matching the schema rules requested."))
                        )
                    )
                } else {
                    GenerateContentRequest(
                        contents = listOf(
                            Content(
                                parts = listOf(
                                    Part(text = promptText)
                                )
                            )
                        ),
                        generationConfig = GenerationConfig(
                            responseMimeType = "application/json",
                            temperature = 0.85
                        ),
                        systemInstruction = Content(
                            parts = listOf(Part(text = "You are PalmAI, an expert mystical palm reader. Analyze palms and ALWAYS generate your output in strict JSON format matching the schema rules requested."))
                        )
                    )
                }

                val response = RetrofitClient.service.generateContent(apiKey, request)
                val rawJsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawJsonText != null) {
                    val cleanJson = cleanJsonString(rawJsonText)
                    val resultAdapter = moshi.adapter(PalmReadingResult::class.java)
                    val readingResult = resultAdapter.fromJson(cleanJson)
                    if (readingResult != null) {
                        saveReadingToDb(readingResult, preset?.id, isMock = false)
                    } else {
                        throw Exception("Failed to parse response JSON schema.")
                    }
                } else {
                    throw Exception("Empty response candidate content.")
                }
            } catch (e: Exception) {
                Log.e("PalmViewModel", "Gemini API failed, using failover oracle", e)
                // Fallback gracefully on exceptions
                val mockResult = generateMockReading(preset ?: presets[0])
                saveReadingToDb(mockResult, preset?.id, isMock = true)
            }
        }
    }

    private fun cleanJsonString(raw: String): String {
        // Strip markdown backticks if returned despite instruction
        var text = raw.trim()
        if (text.startsWith("```json")) {
            text = text.substringAfter("```json").substringBeforeLast("```")
        } else if (text.startsWith("```")) {
            text = text.substringAfter("```").substringBeforeLast("```")
        }
        return text.trim()
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    private fun constructPrompt(preset: PresetHand?): String {
        val basePrompt = "You are PalmAI, an ancient master palmist combined with an empathetic somatic coach. " +
                "Generate a deeply insightful, beautiful, poetic, and encouraging palm reading report." +
                "You must output STRICTLY a raw JSON object string with no markdown backticks, so that it is parsed directly using Moshi in Kotlin." +
                "The JSON schema must contain exactly these keys:\n" +
                "- 'headline' (String): A poetic cosmic name for this reading, e.g., 'The Intuitive Dreamweaver'\n" +
                "- 'handType' (String): Classify their hand element with explanation (e.g. Earth, Air, Fire, Water, or Cosmic Stellar)\n" +
                "- 'personality' (String): Detailed assessment of their inner strengths, unique traits, and shadow areas\n" +
                "- 'relationships' (String): Heart line evaluation focusing on attachment styles, vulnerability, and love flows\n" +
                "- 'career' (String): Head line / intelligence, destiny potential, leadership capacities, challenges and vocational fits\n" +
                "- 'dailyGuidance' (String): A highly engaging Oracle instruction or aligned action for today\n" +
                "- 'luckyElements' (List of String): 3 or 4 lucky items, celestial alignments, numbers, or colors\n\n"

        return if (preset != null) {
            basePrompt + "Analyze this specific hand template:\n" +
                    "Name: ${preset.name} (${preset.element})\n" +
                    "Hand Characteristics: ${preset.description}\n" +
                    "Key Line Markings: ${preset.keyLinesText}\n" +
                    "Synthesize these markings in an individualized way, writing in the second person ('You...'). Make it sound extremely personal, precise, and empowering."
        } else {
            basePrompt + "Analyze the provided image of a palm. Look at the key markings (Heart line high or low, Head line straight or sloped, Life line strong or broken, Mount elevations, finger ratios if visible). " +
                    "If details are slightly fuzzy or unclear, draw from your high palmistry intuition. Write in the second person ('You...'). " +
                    "Acknowledge their unique palm structure with cosmic warmth and deep psychological validation."
        }
    }

    private fun generateMockReading(preset: PresetHand?): PalmReadingResult {
        // High quality fallback readings that look amazing
        return when (preset?.id ?: "custom_upload") {
            "creative_water" -> PalmReadingResult(
                headline = "The Star of Celestial Resonance",
                handType = "Water Hand - Deeply Intuitive & Mystic",
                personality = "Your slender, luminous water palm reveals an extraordinarily rich interior world. You possess an innate sense of empathy that makes you highly absorbent to the emotions around you. While this allows you to create art, write poetic narratives, and understand hearts without spoken words, your chief life lesson is establishing firm energetic boundaries so you do not dilute your own mystical flame.",
                relationships = "Your emotional heart line sweeps gracefully from the outer rim of your hand, curving upwards to terminate beautifully in a feather-like branch near the Mount of Jupiter. This signals that in love, you do not merely seek a partner; you seek a soul-merging connection. You are incredibly generous, always seeing the highest celestial potential in others.",
                career = "Your head line curves deeply downward toward the lunar mount, indicating a brilliant, imaginative mind that thrives in non-linear thinking. Standard cubicle constraints will stifle you. You are destined to align with research, arts, therapeutic counseling, spiritual pathways, or creative design where deep intuition is your primary currency.",
                dailyGuidance = "The tides of your inner sea are shifting. Trust the quiet nudge you received early this morning. Today, you are advised to let go of a logical argument and step fully into intuitive surrender.",
                luckyElements = listOf("Amethyst", "Thursday", "Silver", "Number 9", "Evening Rain")
            )
            "pioneer_fire" -> PalmReadingResult(
                headline = "The Radiant Architect of Change",
                handType = "Fire Hand - Visionary & Leader",
                personality = "Your bright, robust palm is charged with active solar spark. You are a natural force of motivation, thriving when starting new projects and moving mountains. You inspire others through immediate, direct presence. However, your immense fire can sometimes burn out if you don't incorporate grounding cycles of stillness.",
                relationships = "Your straight, sharp heart line extends cleanly to the gap between Saturn and Jupiter mounts. Your approach to love is electric, intense, and passionate, but you value absolute independence and transparency. You demand a partner who stands tall alongside your flame, not someone who relies on you to stay alight.",
                career = "With a rare, crisp destiny line climbing with uninterrupted power from your wrist to the Mount of Apollo, you are designed for massive influence. You make an exceptional entrepreneur, director, cosmic motivator, or public figure. You turn concepts into empires within record time.",
                dailyGuidance = "A bold action is favored over careful planning today. Do not wait for permissions; step forward, speak your truth, and watch the celestial grid bend to accommodate your initiative.",
                luckyElements = listOf("Tiger's Eye", "Tuesday", "Copper", "Number 3", "Dawn Sun")
            )
            "healer_earth" -> PalmReadingResult(
                headline = "The Guardian of the Hearth",
                handType = "Earth Hand - Grounded & Master Builder",
                personality = "Strong, square, and highly reliable, your hand points straight to Earth's nourishing forces. You are the rock upon whom families and ventures are built. You appreciate material reality, tactile arts, nature, and systemic logic. You bring chaos into structure and instill tranquility wherever you plant your feet.",
                relationships = "Your heart line is deep, quiet, and exceptionally stable. You demonstrate affection through acts of service, loyal presence, and cultivating shared physical security. You do not care for dramatic displays of emotion; you build lasting partnerships based on mutual respect and unwavering safety.",
                career = "A deep, powerful life line wraps entirely around the thumb mount, showing incredible physical constitution and deep rootedness. Your head line is pragmatic and analytical. You are exceptionally suited for physical construction, organic agriculture, finance systems, healthcare management, or master craft trades.",
                dailyGuidance = "Slow down and ground your bare feet onto the earth today. Dig your hands into soil, or sit quietly near wood. The solid answers you seek are contained in the silence of nature.",
                luckyElements = listOf("Jasper", "Saturday", "Bronze", "Number 8", "Pine Aroma")
            )
            "thinker_air" -> PalmReadingResult(
                headline = "The Sovereign of the Upper Winds",
                handType = "Air Hand - Intellectual Luminary",
                personality = "Your square hand paired with elongated, elegant fingers suggests a brain that is permanently humming at cosmic frequencies. You process information like a supercomputer, spotting links, structures, and systems that escape average sight. You are a communicator, counselor, investigator, and scribe of truths.",
                relationships = "A high-set, intellectual heart line signals that your heart is unlocked first through intellectual conversation. Seduce your mind, and you surrender your heart. You need logical communication, clarity of plans, and healthy mental playgrounds to feel safe and aligned.",
                career = "Your exceptionally long head line spans almost entirely across your palm with analytical precision. You thrive in complex domains like engineering, writing, digital systems, philosophical studies, or legal strategy where language, details, and structures rule the land.",
                dailyGuidance = "Release the circular thoughts in your mind by journaling them down onto paper. The simple act of ink meeting paper will discharge your analytical static, leaving room for stellar clarity.",
                luckyElements = listOf("Aquamarine", "Wednesday", "Platinum", "Number 5", "High Winds")
            )
            else -> PalmReadingResult(
                headline = "The Mystic Path of Synthesis",
                handType = "Stellar Hand - Hybrid Cosmic Profile",
                personality = "This unique hand shows a highly customized matrix of overlapping elements. You carry the emotional insight of Water, the logical clarity of Air, and the grounded perseverance of Earth. You are a hybrid soul, highly adaptive, capable of speaking to any person on their own terms. Your life's path is integrating these beautiful contrasting keys.",
                relationships = "Your complex heart line exhibits subtle branch structures indicating multiple deep developmental relationships that have built monumental wisdom in your soul. You love with both intellectual curiosity and emotional devotion.",
                career = "A branched, multi-forked headline indicates that you are a highly versatile multi-hyphenate. You will likely walk 2 or 3 distinct career paths simultaneously during your life, excelling at each because of your extreme adaptability and diverse talents.",
                dailyGuidance = "You stand at a fascinating celestial crossroad. Do not attempt to choose just one path; allow yourself to be multifaceted. You have the cosmic capacity to carry both.",
                luckyElements = listOf("Opal", "Mondays", "White Gold", "Number 22", "Twilight Mist")
            )
        }
    }

    private suspend fun saveReadingToDb(reading: PalmReadingResult, presetId: String?, isMock: Boolean) {
        val entity = PalmReadingEntity(
            headline = reading.headline,
            handType = reading.handType,
            personality = reading.personality,
            relationships = reading.relationships,
            career = reading.career,
            dailyGuidance = reading.dailyGuidance,
            luckyElementsJoined = reading.luckyElements.joinToString(","),
            presetId = presetId ?: "custom_upload"
        )
        val savedId = repository.insert(entity)
        Log.d("PalmViewModel", "Successfully saved reading with id=$savedId to local Room database.")

        _readingState.value = ReadingUiState.Success(
            reading = reading,
            isMock = isMock,
            savedId = savedId.toInt()
        )
    }

    fun toggleFavorite(reading: PalmReadingEntity) {
        viewModelScope.launch {
            repository.update(reading.copy(isFavorite = !reading.isFavorite))
        }
    }

    fun deleteReading(reading: PalmReadingEntity) {
        viewModelScope.launch {
            repository.delete(reading)
        }
    }

    fun resetState() {
        _readingState.value = ReadingUiState.Idle
    }
}

class ViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PalmViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PalmViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
