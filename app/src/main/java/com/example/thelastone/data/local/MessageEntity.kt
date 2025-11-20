// data/local/MessageEntity.kt
package com.example.thelastone.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.thelastone.data.model.Message
import com.example.thelastone.data.model.PlaceLite
import com.example.thelastone.data.model.User
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(
    tableName = "messages",
    indices = [Index("tripId"), Index("timestamp")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val senderId: String,
    val senderName: String?,
    val text: String,
    val timestamp: Long,
    val isAi: Boolean,
    val status: SendStatus,
    val suggestionsJson: String? = null
)

enum class SendStatus { SENDING, SENT, FAILED }

// ✅ 修正：Message 沒有 id 參數，id 是計算屬性
fun MessageEntity.toModel(json: Json): Message =
    Message(
        tripId = tripId,
        sender = User(
            id = senderId,
            name = senderName ?: "User",
            email = "",
            avatarUrl = null,
            friends = emptyList()
        ),
        text = text,
        timestamp = timestamp,
        isAi = isAi,
        suggestions = suggestionsJson?.let {
            json.decodeFromString<List<PlaceLite>>(it)
        },
        singleChoiceQuestion = null,
        buttons = null
    )
// ✅ Message 的 id 會自動生成，但如果需要保留舊 id，可以在這裡處理
// 但由於 id 是 val，無法修改，所以只能接受新生成的 id

// ✅ 修正：使用 Message 自動生成的 id
fun Message.toEntity(json: Json, status: SendStatus): MessageEntity =
    MessageEntity(
        id = id,  // ✅ 使用 Message 自動生成的 id
        tripId = tripId,
        senderId = sender.id,
        senderName = sender.name,
        text = text,
        timestamp = timestamp,
        isAi = isAi,
        status = status,
        suggestionsJson = suggestions?.let { json.encodeToString(it) }
    )