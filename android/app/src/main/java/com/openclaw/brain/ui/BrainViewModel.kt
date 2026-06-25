package com.openclaw.brain.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.openclaw.brain.data.BrainDatabase
import com.openclaw.brain.data.BrainRepository
import com.openclaw.brain.data.CaptureClassifier
import com.openclaw.brain.data.SharedCaptureHandler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BrainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BrainRepository(BrainDatabase.get(application).dao())
    private val selectedBoxId = MutableStateFlow<Long?>(null)
    private val message = MutableStateFlow("")

    private val boxes = repository.observeBoxes()
    private val items = selectedBoxId.flatMapLatest { boxId ->
        if (boxId == null) flowOf(emptyList()) else repository.observeItemsInBox(boxId)
    }

    val state = combine(boxes, selectedBoxId, items, message) { boxList, selectedId, itemList, nextMessage ->
        val resolvedSelectedId = selectedId ?: boxList.firstOrNull()?.id
        BrainUiState(
            boxes = boxList,
            selectedBoxId = resolvedSelectedId,
            items = itemList,
            message = nextMessage,
            loading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BrainUiState(),
    )

    init {
        viewModelScope.launch {
            selectedBoxId.value = repository.ensureDefaultBox()
        }
    }

    fun selectBox(boxId: Long) {
        selectedBoxId.value = boxId
    }

    fun createBox(name: String) {
        viewModelScope.launch {
            val boxId = repository.createBox(name)
            selectedBoxId.value = boxId
            message.value = "已创建盒子"
        }
    }

    fun captureText(text: String) {
        viewModelScope.launch {
            val boxId = selectedBoxId.value ?: repository.ensureDefaultBox().also { selectedBoxId.value = it }
            val created = repository.capture(boxId, CaptureClassifier.fromText(text))
            message.value = if (created) "已收集到当前盒子" else "已跳过重复内容"
        }
    }

    fun captureSharedIntent(intent: Intent) {
        viewModelScope.launch {
            val boxId = selectedBoxId.value ?: repository.ensureDefaultBox().also { selectedBoxId.value = it }
            val count = SharedCaptureHandler.captureIntent(getApplication(), intent, repository, boxId)
            message.value = when (count) {
                0 -> "没有新增内容"
                1 -> "已收集 1 条分享"
                else -> "已收集 $count 条分享"
            }
        }
    }

    fun clearMessage() {
        message.value = ""
    }
}
