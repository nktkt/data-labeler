package com.labeler.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import kotlin.test.assertFalse

class DatasetTest {

    @Test
    fun labeledCount_countsOnlyLabeled() {
        val dataset = Dataset(
            items = listOf(
                DataItem("1", "a", labels = listOf("pos")),
                DataItem("2", "b"),
                DataItem("3", "c", labels = listOf("neg"))
            ),
            labels = listOf(Label("pos", "Positive"), Label("neg", "Negative"))
        )
        assertEquals(2, dataset.labeledCount())
    }

    @Test
    fun progress_emptyDataset_isZero() {
        val dataset = Dataset(items = emptyList(), labels = emptyList())
        assertEquals(0.0, dataset.progress())
    }

    @Test
    fun progress_allUnlabeled_isZero() {
        val dataset = Dataset(
            items = listOf(DataItem("1", "a"), DataItem("2", "b")),
            labels = listOf(Label("pos", "Positive"))
        )
        assertEquals(0.0, dataset.progress())
    }

    @Test
    fun progress_halfLabeled_isHalf() {
        val dataset = Dataset(
            items = listOf(
                DataItem("1", "a", labels = listOf("pos")),
                DataItem("2", "b")
            ),
            labels = listOf(Label("pos", "Positive"))
        )
        assertEquals(0.5, dataset.progress())
    }

    @Test
    fun progress_allLabeled_isOne() {
        val dataset = Dataset(
            items = listOf(
                DataItem("1", "a", labels = listOf("pos")),
                DataItem("2", "b", labels = listOf("neg"))
            ),
            labels = listOf(Label("pos", "Positive"), Label("neg", "Negative"))
        )
        assertEquals(1.0, dataset.progress())
    }

    @Test
    fun unlabeledItems_returnsOnlyUnlabeled() {
        val a = DataItem("1", "a", labels = listOf("pos"))
        val b = DataItem("2", "b")
        val c = DataItem("3", "c")
        val dataset = Dataset(
            items = listOf(a, b, c),
            labels = listOf(Label("pos", "Positive"))
        )
        val unlabeled = dataset.unlabeledItems()
        assertEquals(2, unlabeled.size)
        assertEquals(listOf(b, c), unlabeled)
    }

    @Test
    fun labelById_hit_returnsLabel() {
        val pos = Label("pos", "Positive")
        val dataset = Dataset(
            items = emptyList(),
            labels = listOf(pos, Label("neg", "Negative"))
        )
        val found = dataset.labelById("pos")
        assertNotNull(found)
        assertEquals(pos, found)
    }

    @Test
    fun labelById_miss_returnsNull() {
        val dataset = Dataset(
            items = emptyList(),
            labels = listOf(Label("pos", "Positive"))
        )
        assertNull(dataset.labelById("missing"))
    }

    @Test
    fun updateItem_replacesExistingId() {
        val original = DataItem("1", "a")
        val other = DataItem("2", "b")
        val dataset = Dataset(
            items = listOf(original, other),
            labels = listOf(Label("pos", "Positive"))
        )
        val replacement = DataItem("1", "a", labels = listOf("pos"))
        val updated = dataset.updateItem(replacement)
        assertEquals(2, updated.items.size)
        assertEquals(replacement, updated.items[0])
        assertEquals(other, updated.items[1])
    }

    @Test
    fun updateItem_unknownId_returnsEqualDataset() {
        val a = DataItem("1", "a")
        val b = DataItem("2", "b")
        val dataset = Dataset(
            items = listOf(a, b),
            labels = listOf(Label("pos", "Positive"))
        )
        val ghost = DataItem("999", "ghost")
        val result = dataset.updateItem(ghost)
        assertEquals(dataset, result)
        assertEquals(listOf(a, b), result.items)
    }

    @Test
    fun statistics_includesAllDefinedLabelsAsKeys() {
        val dataset = Dataset(
            items = listOf(DataItem("1", "a", labels = listOf("pos"))),
            labels = listOf(
                Label("pos", "Positive"),
                Label("neg", "Negative"),
                Label("neu", "Neutral")
            )
        )
        val stats = dataset.statistics()
        assertEquals(setOf("pos", "neg", "neu"), stats.keys)
        assertEquals(1, stats["pos"])
        assertEquals(0, stats["neg"])
        assertEquals(0, stats["neu"])
    }

    @Test
    fun statistics_ignoresUndefinedLabelIdsOnItems() {
        val dataset = Dataset(
            items = listOf(
                DataItem("1", "a", labels = listOf("pos", "unknown")),
                DataItem("2", "b", labels = listOf("ghost"))
            ),
            labels = listOf(Label("pos", "Positive"))
        )
        val stats = dataset.statistics()
        assertEquals(setOf("pos"), stats.keys)
        assertEquals(1, stats["pos"])
        assertFalse(stats.containsKey("unknown"))
        assertFalse(stats.containsKey("ghost"))
    }

    @Test
    fun statistics_multiLabelItem_countsBothLabels() {
        val dataset = Dataset(
            items = listOf(
                DataItem("1", "a", labels = listOf("pos", "neg"))
            ),
            labels = listOf(Label("pos", "Positive"), Label("neg", "Negative"))
        )
        val stats = dataset.statistics()
        assertEquals(1, stats["pos"])
        assertEquals(1, stats["neg"])
    }
}
