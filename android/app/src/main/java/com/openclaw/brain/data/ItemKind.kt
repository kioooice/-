package com.openclaw.brain.data

enum class ItemKind(val storageValue: String, val label: String) {
    Text("text", "文本"),
    Link("link", "链接"),
    Image("image", "图片"),
    File("file", "文件");

    companion object {
        fun fromStorageValue(value: String): ItemKind {
            return entries.firstOrNull { it.storageValue == value } ?: Text
        }
    }
}
