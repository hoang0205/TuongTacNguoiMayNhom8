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
        val asset = "src/main/assets/${PronunciationDataset.ASSET_PATH}"
        val file = listOf(File(asset), File("app/$asset"), File("android/app/$asset")).first(File::isFile)
        file.bufferedReader().use(PronunciationDataset::parse)
    }

    @Test
    fun packagedDatasetPreservesTheSuppliedRowsAndLabels() {
        assertEquals(200, samples.size)
        assertEquals(200, samples.map { it.id }.toSet().size)
        assertEquals(200, samples.map { it.text }.toSet().size)
        assertEquals(setOf("unvalidated"), samples.map { it.labelStatus }.toSet())
        assertEquals(89, samples.count { it.sampleType == PronunciationMode.WORD.sampleType })
        assertEquals(111, samples.count { it.sampleType == PronunciationMode.PHRASE.sampleType })
        assertTrue(samples.all { it.text.split(Regex("\\s+")).size == it.syllableCount })
    }

    @Test
    fun seededRoundsRestoreTheSameMixOfFivePrompts() {
        for (mode in PronunciationMode.entries) {
            val items = PronunciationDataset.round(samples, mode, Random(156))
            assertEquals(items, PronunciationDataset.round(samples, mode, Random(156)))
            assertEquals(5, items.size)
            assertEquals(5, items.map { it.targetGroup }.toSet().size)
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
