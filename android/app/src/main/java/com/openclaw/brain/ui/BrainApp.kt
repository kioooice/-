package com.openclaw.brain.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openclaw.brain.data.ItemEntity
import com.openclaw.brain.data.ItemKind
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun BrainApp(viewModel: BrainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        if (state.message.isNotBlank()) {
            snackbarHostState.showSnackbar(state.message)
            viewModel.clearMessage()
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xff2563eb),
            secondary = androidx.compose.ui.graphics.Color(0xff16a34a),
            surface = androidx.compose.ui.graphics.Color(0xfff8fafc),
        ),
    ) {
        BrainHome(
            state = state,
            snackbarHostState = snackbarHostState,
            onSelectBox = viewModel::selectBox,
            onCreateBox = viewModel::createBox,
            onCaptureText = viewModel::captureText,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrainHome(
    state: BrainUiState,
    snackbarHostState: SnackbarHostState,
    onSelectBox: (Long) -> Unit,
    onCreateBox: (String) -> Unit,
    onCaptureText: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Brain", fontWeight = FontWeight.Bold)
                        Text("手机收集", style = MaterialTheme.typography.labelMedium)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                BoxPicker(
                    state = state,
                    onSelectBox = onSelectBox,
                    onCreateBox = onCreateBox,
                )
            }
            item {
                QuickCapture(onCaptureText = onCaptureText)
            }
            if (state.items.isEmpty()) {
                item {
                    EmptyState()
                }
            } else {
                items(state.items, key = { it.id }) { item ->
                    ItemCard(item = item)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoxPicker(
    state: BrainUiState,
    onSelectBox: (Long) -> Unit,
    onCreateBox: (String) -> Unit,
) {
    var boxName by remember { mutableStateOf("") }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("盒子", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.boxes.forEach { box ->
                    FilterChip(
                        selected = box.id == state.selectedBoxId,
                        onClick = { onSelectBox(box.id) },
                        label = { Text(box.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = boxName,
                    onValueChange = { boxName = it },
                    label = { Text("新盒子") },
                    singleLine = true,
                )
                Button(
                    onClick = {
                        onCreateBox(boxName)
                        boxName = ""
                    },
                    enabled = boxName.isNotBlank(),
                ) {
                    Text("新建")
                }
            }
        }
    }
}

@Composable
private fun QuickCapture(onCaptureText: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("快速记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = text,
                onValueChange = { text = it },
                minLines = 2,
                label = { Text("文字或链接") },
            )
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onCaptureText(text)
                    text = ""
                },
                enabled = text.isNotBlank(),
            ) {
                Text("收集到当前盒子")
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("当前盒子还没有内容", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("从浏览器、相册或文件管理器分享内容到 Brain。", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ItemCard(item: ItemEntity) {
    val context = LocalContext.current
    val kind = item.itemKind
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(kind.label) })
                Text(
                    modifier = Modifier.weight(1f),
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = previewText(item),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            if (kind == ItemKind.Link || kind == ItemKind.Image || kind == ItemKind.File) {
                OutlinedButton(onClick = { openItem(context, item) }) {
                    Text(if (kind == ItemKind.Link) "打开链接" else "打开文件")
                }
            }
        }
    }
}

private fun previewText(item: ItemEntity): String {
    return when (item.itemKind) {
        ItemKind.Link -> item.sourceUrl.ifBlank { item.content }
        ItemKind.Image, ItemKind.File -> item.sourcePath.ifBlank { item.content }
        ItemKind.Text -> item.content
    }
}

private fun openItem(context: Context, item: ItemEntity) {
    try {
        if (item.itemKind == ItemKind.Link && item.sourceUrl.isNotBlank()) {
            context.startActivity(Intent(Intent.ACTION_VIEW, item.sourceUrl.toUri()))
            return
        }
        val path = item.sourcePath.ifBlank { item.content }
        val file = File(path)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val mimeType = MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase())
            ?: if (item.itemKind == ItemKind.Image) "image/*" else "*/*"
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mimeType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    } catch (_: ActivityNotFoundException) {
    } catch (_: IllegalArgumentException) {
    }
}
