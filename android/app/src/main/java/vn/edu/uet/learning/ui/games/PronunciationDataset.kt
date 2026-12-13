package vn.edu.uet.learning.ui.games

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import java.io.Reader
import java.text.Normalizer
import kotlin.random.Random

internal enum class PronunciationMode(val label: String, val sampleType: String) {
    WORD("Từng từ", "single_syllable"),
    PHRASE("Cụm từ", "multi_syllable")
}

internal data class PronunciationSample(
    val id: String,
    val text: String,
    @SerializedName("target_group") val targetGroup: String,
    val difficulty: Int,
    @SerializedName("syllable_count") val syllableCount: Int,
    @SerializedName("sample_type") val sampleType: String,
    @SerializedName("label_status") val labelStatus: String
)

internal object PronunciationDataset {
    const val ASSET_PATH = "games/vietnamese_pronunciation_200.json"
    private const val ROUND_SIZE = 5

    fun parse(reader: Reader): List<PronunciationSample> =
        Gson().fromJson(reader, Array<PronunciationSample>::class.java)?.toList()
            ?: throw JsonParseException("Bộ từ luyện đọc bị thiếu nội dung.")

    fun round(
        samples: List<PronunciationSample>,
        mode: PronunciationMode,
        random: Random = Random.Default
    ): List<PronunciationSample> {
        val pool = samples.filter { it.sampleType == mode.sampleType }.shuffled(random)
        val varied = pool.distinctBy { it.targetGroup }.take(ROUND_SIZE)
        val extras = pool.filterNot { it in varied }.take(ROUND_SIZE - varied.size)
        return (varied + extras).sortedBy { it.difficulty }
    }
}

private val Separators = Regex("[^\\p{L}\\p{M}]+")

private fun normalizePronunciation(text: String): String =
    Separators.replace(Normalizer.normalize(text, Normalizer.Form.NFC).lowercase(), " ").trim()

internal fun matchesPronunciation(target: String, alternatives: List<String>): Boolean {
    val expected = normalizePronunciation(target)
    return expected.isNotEmpty() && alternatives.any { normalizePronunciation(it) == expected }
}
