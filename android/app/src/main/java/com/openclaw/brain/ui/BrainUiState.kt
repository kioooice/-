package com.openclaw.brain.ui

import com.openclaw.brain.data.BoxEntity
import com.openclaw.brain.data.ItemEntity

data class BrainUiState(
    val boxes: List<BoxEntity> = emptyList(),
    val selectedBoxId: Long? = null,
    val items: List<ItemEntity> = emptyList(),
    val message: String = "",
    val loading: Boolean = true,
)
