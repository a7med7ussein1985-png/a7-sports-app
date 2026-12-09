package com.a7.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Screen-state mapping and favourites persistence, tested without a phone. */
class StateTest {
    @Test
    fun contentWinsWhenThereIsSomethingToShow() {
        assertEquals(UiState.CONTENT, uiState(hasContent = true, loading = true, failed = true))
        assertEquals(UiState.CONTENT, uiState(hasContent = true, loading = false, failed = false))
    }

    @Test
    fun loadingComesBeforeErrorAndEmpty() {
        assertEquals(UiState.LOADING, uiState(hasContent = false, loading = true, failed = false))
        assertEquals(UiState.LOADING, uiState(hasContent = false, loading = true, failed = true))
    }

    @Test
    fun failureShowsRetryAndSilenceShowsEmpty() {
        assertEquals(UiState.ERROR, uiState(hasContent = false, loading = false, failed = true))
        assertEquals(UiState.EMPTY, uiState(hasContent = false, loading = false, failed = false))
    }

    @Test
    fun favouritesKeepTheSavedOrderAndPutNewOnesLast() {
        val saved = listOf(30, 10)
        val ids = setOf(10, 20, 30, 40)
        assertEquals(listOf(30, 10, 20, 40), favOrder(saved, ids))
    }

    @Test
    fun favouritesSurviveAStorageRoundTrip() {
        val ids = setOf(7, 12, 99)
        assertEquals(ids, favParse(favSerialize(ids)))
    }

    @Test
    fun junkInStorageIsDropped() {
        assertEquals(setOf(5), favParse(setOf("5", "abc", "", "-")))
        assertTrue(favParse(null).isEmpty())
        assertTrue(favParse(emptySet()).isEmpty())
    }
}
