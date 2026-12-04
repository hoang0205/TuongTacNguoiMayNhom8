package vn.edu.uet.learning.ui.path

import android.content.Context
import com.google.gson.Gson
import java.io.Reader

internal data class PathPackage(
    val version: Int,
    val ageGroup: String,
    val level: Int,
    val chapterTitle: String,
    val chapterSubtitle: String,
    val instructions: Map<String, String>,
    val praise: Map<String, String>,
    val units: List<RhymeUnit>,
    val fluency: List<FluencyUnit>,
    val stories: List<PathStory>,
    val sessions: List<PathSessionSpec>,
    val pet: Map<String, String> = emptyMap()
) {
    fun unit(id: String): RhymeUnit = units.first { it.id == id }
    fun fluencyUnit(id: String): FluencyUnit = fluency.first { it.id == id }
    fun story(id: String): PathStory = stories.first { it.id == id }
}

internal data class RhymeUnit(
    val id: String,
    val rhyme: String,
    val samples: List<SampleWord>,
    val boxes: List<SoundBoxItem>,
    val newWords: List<TransferWord>,
    val spare: TransferWord,
    val count: SyllableCountItem,
    val listenSets: List<ListenSetItem>,
    val chain: WordChainItem,
    val grid: WordGridItem
)

internal data class SampleWord(
    val id: String,
    val word: String,
    val spelling: String,
    val picture: String?
)

internal data class SoundBoxItem(
    val id: String,
    val word: String,
    val onset: String,
    val rhyme: String,
    val tone: String
)

internal data class TransferWord(
    val id: String,
    val word: String,
    val sentence: String,
    val picture: String?
)

internal data class SyllableCountItem(
    val id: String,
    val sentence: String,
    val syllables: Int
)

internal data class ListenSetItem(
    val id: String,
    val kind: String,
    val options: List<String>,
    val answer: Int
)

internal data class WordChainItem(
    val id: String,
    val steps: List<String>
)

internal data class WordGridItem(
    val id: String,
    val onsets: List<String>,
    val tones: List<String>,
    val real: List<String>
)

internal data class FluencyUnit(
    val id: String,
    val hardWords: List<String>,
    val chunks: List<String>,
    val sentenceBreaks: List<Int>,
    val fresh: String
)

internal data class PathStory(
    val id: String,
    val title: String,
    val sentences: List<String>,
    val keyWords: List<StoryKeyWord>,
    val pictures: List<StoryPicture>,
    val listenQuestions: List<StoryQuestion>,
    val readQuestions: List<StoryQuestion>,
    val dialogic: List<String>
)

internal data class StoryKeyWord(
    val word: String,
    val meaning: String,
    val example: String,
    val ask: String
)

internal data class StoryPicture(
    val word: String,
    val picture: String
)

internal data class StoryQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val evidence: Int,
    val explain: String
)

internal data class PathSessionSpec(
    val number: Int,
    val unit: String,
    val pass: Int,
    val fluency: String,
    val fluencyPass: Int,
    val story: String,
    val mode: String
)

internal object PathContentLoader {
    private val gson = Gson()
    @Volatile
    private var cached: PathPackage? = null

    val isLoaded: Boolean get() = cached != null

    fun load(context: Context): PathPackage {
        cached?.let { return it }
        return synchronized(this) {
            cached ?: context.assets.open("path/demo.json").bufferedReader().use { reader ->
                parse(reader).also { cached = it }
            }
        }
    }

    fun parse(reader: Reader): PathPackage = gson.fromJson(reader, PathPackage::class.java)
}
