package com.labeler.models

import kotlinx.serialization.Serializable

@Serializable
data class Dataset(
    val items: List<DataItem>,
    val labels: List<Label>,
    val name: String = "dataset"
) {
    fun labeledCount(): Int = items.count { it.isLabeled() }

    fun unlabeledItems(): List<DataItem> = items.filter { !it.isLabeled() }

    fun progress(): Double = if (items.isEmpty()) 0.0 else labeledCount().toDouble() / items.size

    fun labelById(id: String): Label? = labels.find { it.id == id }

    fun updateItem(item: DataItem): Dataset {
        val idx = items.indexOfFirst { it.id == item.id }
        if (idx < 0) return this
        return copy(items = items.toMutableList().also { it[idx] = item })
    }

    fun statistics(): Map<String, Int> {
        val validIds = labels.map { it.id }.toSet()
        val counts = validIds.associateWith { 0 }.toMutableMap()
        for (item in items) {
            for (labelId in item.labels) {
                if (labelId in validIds) {
                    counts[labelId] = (counts[labelId] ?: 0) + 1
                }
            }
        }
        return counts
    }
}
