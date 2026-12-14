package com.intellinote.app.ui.editor

import com.intellinote.engine.Engine
import com.intellinote.engine.Formatter
import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerLayoutTest {
    @Test fun inlineAnswersAndOverflowRowsPreserveEditablePositions() {
        val mapping = AnswerOffsets(listOf(4, 9, 14), listOf(" 42", "\n", " 11"))
        for (offset in 0..14) {
            assertEquals(offset, mapping.transformedToOriginal(mapping.originalToTransformed(offset)))
        }
        assertEquals(7, mapping.originalToTransformed(4))
        assertEquals(4, mapping.transformedToOriginal(5))
        assertEquals(12, mapping.originalToTransformed(9))
        assertEquals(21, mapping.originalToTransformed(14))
        assertEquals(14, mapping.transformedToOriginal(20))
    }

    @Test fun cursorRoundTripsAcrossMultipleDisplayRows() {
        val mapping = AnswerOffsets(listOf(4, 11))
        for (offset in 0..11) {
            assertEquals(offset, mapping.transformedToOriginal(mapping.originalToTransformed(offset)))
        }
        assertEquals(5, mapping.answerOffset(0, 4))
        assertEquals(6, mapping.answerOffset(5, 7))
        assertEquals(13, mapping.answerOffset(8, 11))
        assertEquals(4, mapping.transformedToOriginal(5))
        assertEquals(11, mapping.transformedToOriginal(13))
    }

    @Test fun exportedAnswersRespectPreferencesWithoutRepeatingLiteralValues() {
        val text = "Lunch: 12\n1 / 3 =\n2000 + 5"
        val engine = Engine(formatter = Formatter(2, false))
        assertEquals("Lunch: 12\n1 / 3 = 0.33\n2000 + 5 = 2005", withResults(text, engine.sideResults(text)))
    }
}
