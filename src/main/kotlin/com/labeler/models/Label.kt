package com.labeler.models

import kotlinx.serialization.Serializable

@Serializable
data class Label(
    val id: String,
    val name: String,
    val description: String = "",
    val shortcut: Char? = null
)
