package com.a7.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Item 27: the prediction hint is a small pure rule, so it can be checked without a phone. */
class FormTest {

    @Test
    fun noResultsMeansNoHint() {
        assertNull(formSuggestion(emptyList(), emptyList()))
    }

    @Test
    fun strongerHomeFormTipsHome() {
        assertEquals("1", formSuggestion(listOf('W', 'W', 'W', 'W', 'W'), listOf('L', 'L', 'L', 'L', 'L')))
    }

    @Test
    fun strongerAwayFormTipsAway() {
        assertEquals("2", formSuggestion(listOf('L', 'L', 'D', 'L', 'L'), listOf('W', 'W', 'D', 'W', 'W')))
    }

    @Test
    fun closeFormTipsADraw() {
        assertEquals("X", formSuggestion(listOf('W', 'D', 'L'), listOf('W', 'D', 'L')))
    }
}
