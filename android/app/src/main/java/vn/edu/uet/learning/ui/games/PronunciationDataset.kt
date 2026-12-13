package vn.edu.uet.learning.ui.games

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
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

internal const val MAX_REVIEW_WORDS = 2

internal data class PronunciationReviewPrompt(
    val sample: PronunciationSample,
    val sentence: String,
    val highlight: IntRange
) {
    fun matches(alternatives: List<String>): Boolean =
        matchesPronunciation(sample.text, alternatives) || matchesPronunciation(sentence, alternatives)
}

internal fun toggleReviewWord(selected: List<String>, id: String): List<String> = when {
    id in selected -> selected - id
    selected.size < MAX_REVIEW_WORDS -> selected + id
    else -> selected
}

internal object PronunciationDataset {
    const val ASSET_PATH = "games/vietnamese_pronunciation_1000.json"
    const val REVIEW_ASSET_PATH = "games/non_la_review_contexts.json"
    private const val ROUND_SIZE = 10

    fun parse(reader: Reader): List<PronunciationSample> =
        Gson().fromJson(reader, Array<PronunciationSample>::class.java)?.toList()
            ?: throw JsonParseException("Bộ từ luyện đọc bị thiếu nội dung.")

    fun parseReviewContexts(reader: Reader): Map<String, String> {
        val json = JsonParser.parseReader(reader)
        if (!json.isJsonObject) throw JsonParseException("Thiếu câu luyện lại.")
        return json.asJsonObject.entrySet().associate { (id, value) ->
            if (!value.isJsonPrimitive || !value.asJsonPrimitive.isString) {
                throw JsonParseException("Câu luyện lại không hợp lệ: $id")
            }
            id to value.asString
        }
    }

    fun reviewPrompt(sample: PronunciationSample, sentence: String): PronunciationReviewPrompt? {
        val target = Regex.escape(sample.text)
        val matches = Regex("(?<![\\p{L}\\p{M}])$target(?![\\p{L}\\p{M}])", RegexOption.IGNORE_CASE)
            .findAll(sentence).toList()
        return matches.singleOrNull()?.let { PronunciationReviewPrompt(sample, sentence, it.range) }
    }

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
