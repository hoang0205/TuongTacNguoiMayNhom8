package vn.edu.uet.learning.ui

import vn.edu.uet.learning.data.Choice
import vn.edu.uet.learning.data.Lesson
import vn.edu.uet.learning.data.PracticeStatus
import vn.edu.uet.learning.data.Question

/** Hints are attached to an assigned question by the server after adult review. */
internal fun Lesson.approvedHints(question: Question): List<String> {
    if (!aiGenerated || status != PracticeStatus.ASSIGNED) return emptyList()
    return question.hints.orEmpty().takeIf { it.size == 3 && it.all(String::isNotBlank) }.orEmpty()
}

/** Only explicit requests reveal a new hint. Reopening, listening and rotating do not. */
internal data class QuestionSupport(
    val version: Int,
    val firstSelectedIndex: Int? = null,
    val hintLevel: Int = 0
) {
    fun choose(index: Int) = if (firstSelectedIndex == null) copy(firstSelectedIndex = index) else this

    fun revealNext(hints: List<String>): QuestionSupport =
        if (hintLevel < hints.size) copy(hintLevel = hintLevel + 1) else this
}

internal data class LessonSupport(val items: Map<String, QuestionSupport> = emptyMap()) {
    operator fun get(question: Question): QuestionSupport =
        items[question.id]?.takeIf { it.version == question.version } ?: QuestionSupport(question.version)

    fun update(question: Question, support: QuestionSupport) =
        copy(items = items + (question.id to support))

    fun answers(lesson: Lesson, choices: Map<String, Int>): List<Choice> = lesson.questions.map { question ->
        val evidence = if (lesson.aiGenerated) this[question] else null
        Choice(
            question.id, question.version, choices.getValue(question.id),
            evidence?.hintLevel, evidence?.firstSelectedIndex
        )
    }
}
