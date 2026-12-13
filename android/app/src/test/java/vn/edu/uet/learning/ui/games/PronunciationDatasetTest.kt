package vn.edu.uet.learning.ui.games

import java.io.File
import java.text.Normalizer
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationDatasetTest {
    private val samples by lazy {
        assetFile(PronunciationDataset.ASSET_PATH).bufferedReader().use(PronunciationDataset::parse)
    }

    private fun assetFile(path: String): File {
        val asset = "src/main/assets/$path"
        return listOf(File(asset), File("app/$asset"), File("android/app/$asset")).first(File::isFile)
    }

    @Test
    fun everyGameWordHasAContextWithExactlyOneHighlightedOccurrence() {
        val contexts = assetFile(PronunciationDataset.REVIEW_ASSET_PATH).bufferedReader()
            .use(PronunciationDataset::parseReviewContexts)
        assertEquals(samples.map { it.id }.toSet(), contexts.keys)
        for (sample in samples) {
            val sentence = contexts.getValue(sample.id)
            val prompt = requireNotNull(PronunciationDataset.reviewPrompt(sample, sentence)) { sample.id }
            assertTrue(sentence.endsWith("."))
            assertTrue(sentence != sample.text)
            assertTrue(prompt.sentence.substring(prompt.highlight).equals(sample.text, ignoreCase = true))
        }
    }

    @Test
    fun reviewAcceptsTheHighlightedTermOrFullSentenceButNotAnUnrelatedFragment() {
        val sample = samples.first { it.text == "lúa" }
        val prompt = requireNotNull(PronunciationDataset.reviewPrompt(sample, "Bà gặt lúa."))
        assertTrue(prompt.matches(listOf("Lúa")))
        assertTrue(prompt.matches(listOf("Bà gặt lúa!")))
        assertFalse(prompt.matches(listOf("Bà gặt")))
        assertEquals(null, PronunciationDataset.reviewPrompt(sample, "Lúa ruộng này là lúa thơm."))
        assertEquals(null, PronunciationDataset.reviewPrompt(sample, "Bà lùa vịt về chuồng."))
    }

    @Test
    fun reviewSelectionNeverExceedsTwoAndCanBeChanged() {
        val first = toggleReviewWord(emptyList(), "VI001")
        val two = toggleReviewWord(first, "VI002")
        assertEquals(listOf("VI001", "VI002"), two)
        assertEquals(two, toggleReviewWord(two, "VI003"))
        assertEquals(listOf("VI002"), toggleReviewWord(two, "VI001"))
    }

    @Test
    fun packagedDatasetContainsOneThousandDistinctTargets() {
        assertEquals(1000, samples.size)
        assertEquals((1..1000).map { "VI" + it.toString().padStart(3, '0') }, samples.map { it.id })
        assertEquals(
            1000,
            samples.map { Normalizer.normalize(it.text.trim(), Normalizer.Form.NFC).lowercase() }.toSet().size
        )
        assertEquals(setOf("unvalidated"), samples.map { it.labelStatus }.toSet())
        assertEquals(305, samples.count { it.sampleType == PronunciationMode.WORD.sampleType })
        assertEquals(695, samples.count { it.sampleType == PronunciationMode.PHRASE.sampleType })
        assertTrue(samples.all { it.text.split(Regex("\\s+")).size == it.syllableCount })
    }

    @Test
    fun seededRoundsRestoreTenDistinctPrompts() {
        for (mode in PronunciationMode.entries) {
            val items = PronunciationDataset.round(samples, mode, Random(156))
            assertEquals(items, PronunciationDataset.round(samples, mode, Random(156)))
            assertEquals(10, items.size)
            assertEquals(items.size, items.map { it.id }.toSet().size)
            val availableGroups = samples.filter { it.sampleType == mode.sampleType }.map { it.targetGroup }.toSet()
            assertEquals(availableGroups, items.map { it.targetGroup }.toSet())
            assertTrue(items.all { it.sampleType == mode.sampleType })
            assertEquals(items.sortedBy { it.difficulty }, items)
        }
    }

    @Test
    fun recognitionIgnoresFormattingButKeepsVietnameseToneMarks() {
        val decomposed = Normalizer.normalize("LÚA NẾP", Normalizer.Form.NFD)
        assertTrue(matchesPronunciation("lúa nếp", listOf("lúa tẻ", " ${decomposed.replace(" ", " - ")}! ")))
        assertFalse(matchesPronunciation("lúa nếp", listOf("lúa", "lua nep", "lúa nệp", "cây lúa nếp")))
        assertFalse(matchesPronunciation("", listOf("   ")))
    }
}
