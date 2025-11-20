// data/model/Message.kt
package com.example.thelastone.data.model

import java.util.UUID

data class Message(
    val tripId: String,
    val sender: User,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isAi: Boolean = false,
    val suggestions: List<PlaceLite>? = null,
    val singleChoiceQuestion: SingleChoiceQuestion? = null,
    val buttons: List<ButtonDto>? = null  // ✅ 使用 Dto.kt 中定義的 ButtonDto
) {
    // ✅ 生成唯一 ID（組合多個欄位 + UUID 後綴）
    val id: String = buildString {
        append(tripId)
        append("_")
        append(sender.id)
        append("_")
        append(timestamp)
        append("_")
        append(text.hashCode())
        append("_")
        if (isAi) append("ai_")
        append(UUID.randomUUID().toString().take(8)) // 加入隨機後綴確保唯一性
    }
}

// ❌ 刪除這個重複定義！
// data class ButtonDto(
//     val label: String,
//     val value: String
// )