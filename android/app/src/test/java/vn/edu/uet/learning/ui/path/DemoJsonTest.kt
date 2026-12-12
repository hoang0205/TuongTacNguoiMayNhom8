package vn.edu.uet.learning.ui.path

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DemoJsonTest {

    private fun packageFile(): File {
        val candidates = listOf(
            File("src/main/assets/path/demo.json"),
            File("app/src/main/assets/path/demo.json"),
            File("android/app/src/main/assets/path/demo.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Không tìm thấy demo.json từ thư mục ${File(".").absolutePath}")
    }

    @Test
    fun eachWordGridCanReachTheFourWordGoal() {
        val pkg = packageFile().bufferedReader().use { PathContentLoader.parse(it) }
        for (unit in pkg.units) {
            val grid = unit.grid
            val buildableWords = grid.onsets.flatMap { onset ->
                grid.tones.map { tone -> combineVietnameseWord(onset, unit.rhyme, tone, grid.real) }
            }.filter { it in grid.real }.toSet()

            assertTrue("Không đủ 4 tiếng ở ${grid.id}", buildableWords.size >= 4)
            assertEquals("Có tiếng không ghép được ở ${grid.id}", grid.real.toSet(), buildableWords)
        }
    }

    @Test
    fun validateStructureAndIdsAndForbiddenWords() {
        val file = packageFile()
        val pkg = file.bufferedReader().use { PathContentLoader.parse(it) }
        val drawables = file.resolveSibling("../../res/drawable-nodpi").normalize()

        assertEquals(1, pkg.version)
        assertEquals("6-7", pkg.ageGroup)
        assertEquals(1, pkg.level)
        assertEquals("Chặng 1", pkg.chapterTitle)
        assertEquals("Họ vần an, at, om, op", pkg.chapterSubtitle)

        // H01..H16 and K01..K05
        assertEquals(16, pkg.instructions.size)
        for (i in 1..16) {
            val key = "H%02d".format(i)
            assertTrue("Thiếu $key", !pkg.instructions[key].isNullOrBlank())
        }
        assertEquals(5, pkg.praise.size)
        for (i in 1..5) {
            val key = "K%02d".format(i)
            assertTrue("Thiếu $key", !pkg.praise[key].isNullOrBlank())
        }

        // 4 họ vần, 4 bộ câu, 4 bài đọc, 8 buổi
        assertEquals(listOf("an", "at", "om", "op"), pkg.units.map { it.id })
        assertEquals(listOf("f1", "f2", "f3", "f4"), pkg.fluency.map { it.id })
        assertEquals(listOf("khan-len", "chiec-o", "be-ca", "vuon-rau"), pkg.stories.map { it.id })
        assertEquals(8, pkg.sessions.size)

        // Kiểm tra mọi id là duy nhất
        val ids = mutableListOf<String>()
        pkg.units.forEach { u ->
            ids += u.id
            u.samples.forEach { ids += it.id }
            u.boxes.forEach { ids += it.id }
            u.newWords.forEach { ids += it.id }
            ids += u.spare.id
            ids += u.count.id
            u.listenSets.forEach { ids += it.id }
            ids += u.chain.id
            ids += u.grid.id
        }
        pkg.fluency.forEach { ids += it.id }
        pkg.stories.forEach { s ->
            ids += s.id
            s.listenQuestions.forEach { ids += it.id }
            s.readQuestions.forEach { ids += it.id }
        }
        val duplicates = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue("Có id bị trùng: $duplicates", duplicates.isEmpty())

        // Kiểm tra answer và evidence nằm trong phạm vi
        pkg.units.forEach { u ->
            assertEquals(3, u.samples.size)
            assertEquals(2, u.boxes.size)
            assertEquals(2, u.newWords.size)
            assertEquals(2, u.listenSets.size)
            u.listenSets.forEach { ls ->
                assertEquals(3, ls.options.size)
                assertTrue("answer ngoài phạm vi tại ${ls.id}", ls.answer in ls.options.indices)
            }
        }
        pkg.fluency.forEach { f ->
            assertTrue(f.chunks.isNotEmpty())
            f.sentenceBreaks.forEach { br ->
                assertTrue("sentenceBreaks ngoài phạm vi tại ${f.id}", br in f.chunks.indices)
            }
        }
        pkg.stories.forEach { s ->
            assertEquals(2, s.keyWords.size)
            assertEquals(3, s.pictures.size)
            s.pictures.forEach { picture ->
                assertTrue("Thiếu tranh ${picture.picture}", drawables.resolve("path_img_${picture.picture}.webp").isFile)
            }
            assertEquals(3, s.listenQuestions.size)
            assertEquals(3, s.readQuestions.size)
            (s.listenQuestions + s.readQuestions).forEach { q ->
                assertEquals(3, q.options.size)
                assertTrue("answer ngoài phạm vi tại ${q.id}", q.answer in q.options.indices)
                assertTrue("evidence ngoài phạm vi tại ${q.id}", q.evidence in s.sentences.indices)
                assertTrue("explain trống tại ${q.id}", q.explain.isNotBlank())
            }
        }

        // Kiểm tra sessions[i] trỏ tới unit, fluency, story có thật
        val unitIds = pkg.units.map { it.id }.toSet()
        val fluencyIds = pkg.fluency.map { it.id }.toSet()
        val storyIds = pkg.stories.map { it.id }.toSet()
        pkg.sessions.forEachIndexed { index, session ->
            assertEquals(index + 1, session.number)
            assertTrue("unit không tồn tại ở buổi ${session.number}", session.unit in unitIds)
            assertTrue("fluency không tồn tại ở buổi ${session.number}", session.fluency in fluencyIds)
            assertTrue("story không tồn tại ở buổi ${session.number}", session.story in storyIds)
            assertTrue(session.mode == "LISTEN" || session.mode == "READ")
        }

        // Kiểm tra không tiếng mục tiêu nào (samples, newWords, spare) nằm trong danh sách cấm
        val forbidden = setOf(
            "cơm", "bếp", "nghé", "thuyền", "tổ", "mũ", "phênh", "gớp",
            "nem", "lạc", "quét", "giường", "chảo", "sữa", "nhoát", "doáp",
            "mát", "bạn"
        )
        val targetWords = pkg.units.flatMap { u ->
            u.samples.map { it.word } + u.newWords.map { it.word } + u.spare.word
        }
        val violated = targetWords.filter { it in forbidden }
        assertTrue("Tiếng mục tiêu nằm trong danh sách cấm: $violated", violated.isEmpty())
    }
}
