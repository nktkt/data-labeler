package com.labeler.models

import kotlinx.serialization.Serializable

@Serializable
data class DataItem(
    val id: String,
    val text: String,
    val labels: List<String> = emptyList(),
    val metadata: Map<String, String> = emptyMap()
) {
    fun withLabel(labelId: String): DataItem = copy(labels = (labels + labelId).distinct())
    fun withoutLabel(labelId: String): DataItem = copy(labels = labels - labelId)
    fun isLabeled(): Boolean = labels.isNotEmpty()
}
