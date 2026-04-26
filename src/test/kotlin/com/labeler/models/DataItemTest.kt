package com.labeler.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class DataItemTest {

    @Test
    fun withLabel_addsNewLabel() {
        val item = DataItem(id = "1", text = "hello")
        val updated = item.withLabel("positive")
        assertEquals(listOf("positive"), updated.labels)
    }

    @Test
    fun withLabel_doesNotDuplicate() {
        val item = DataItem(id = "1", text = "hello", labels = listOf("positive"))
        val updated = item.withLabel("positive")
        assertEquals(1, updated.labels.size)
        assertEquals(listOf("positive"), updated.labels)
    }

    @Test
    fun withLabel_twiceFromEmpty_isDistinct() {
        val item = DataItem(id = "1", text = "hello")
        val updated = item.withLabel("a").withLabel("a")
        assertEquals(1, updated.labels.size)
    }

    @Test
    fun withoutLabel_removesLabel() {
        val item = DataItem(id = "1", text = "hello", labels = listOf("a", "b"))
        val updated = item.withoutLabel("a")
        assertEquals(listOf("b"), updated.labels)
    }

    @Test
    fun withoutLabel_missingLabel_isNoop() {
        val item = DataItem(id = "1", text = "hello", labels = listOf("a"))
        val updated = item.withoutLabel("z")
        assertEquals(listOf("a"), updated.labels)
    }

    @Test
    fun isLabeled_returnsFalseWhenEmpty() {
        val item = DataItem(id = "1", text = "hello")
        assertFalse(item.isLabeled())
    }

    @Test
    fun isLabeled_returnsTrueWhenNonEmpty() {
        val item = DataItem(id = "1", text = "hello", labels = listOf("x"))
        assertTrue(item.isLabeled())
    }

    @Test
    fun metadata_defaultsToEmptyMap() {
        val item = DataItem(id = "1", text = "hello")
        assertEquals(emptyMap(), item.metadata)
        assertTrue(item.metadata.isEmpty())
    }
}
