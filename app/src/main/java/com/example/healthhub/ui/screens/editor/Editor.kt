package com.example.healthhub.ui.screens.editor

import com.example.healthhub.domain.EntryType
import com.example.healthhub.domain.HealthEntry

data class Editor(
    val type: EntryType,
    val entry: HealthEntry?,
    val session: Int
)
