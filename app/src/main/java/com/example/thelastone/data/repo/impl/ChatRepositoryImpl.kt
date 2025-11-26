// data/repo/impl/ChatRepositoryImpl.kt
package com.example.thelastone.data.repo.impl

import android.util.Log
import com.example.thelastone.data.local.MessageDao
import com.example.thelastone.data.mapper.QuestionMapper
import com.example.thelastone.data.model.*
import com.example.thelastone.data.remote.ChatMessage
import com.example.thelastone.data.remote.ChatService
import com.example.thelastone.data.remote.ChatWebSocketService
import com.example.thelastone.data.remote.SocketEvent
import com.example.thelastone.data.repo.ChatRepository
import com.example.thelastone.di.SessionManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val service: ChatService,
    private val dao: MessageDao,
    private val json: Json,
    private val session: SessionManager,
    private val webSocketService: ChatWebSocketService,
) : ChatRepository {

    companion object {
        private const val TAG = "ChatRepository"
    }

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ✅ 當前連接的 tripId
    private var currentTripId: String? = null

    // ✅ 連接狀態
    private val _isConnected = MutableStateFlow(false)

    // ✅ 使用 Map 隔離不同 tripId 的訊息
    private val _messagesMap = MutableStateFlow<Map<String, List<Message>>>(emptyMap())

    // ✅ 追蹤已收到的訊息 ID（防止重複）
    private val receivedMessageIds = mutableSetOf<String>()

    // ✅ 追蹤監聽任務
    private var listeningJob: Job? = null

    // ✅ 推薦地點 Flow
    private val _recommendations = MutableSharedFlow<List<PlaceLite>>(extraBufferCapacity = 1)
    override val recommendationsFlow: SharedFlow<List<PlaceLite>> = _recommendations.asSharedFlow()

    // ✅ AI 問題封包
    @Serializable
    data class AiQuestionEnvelope(
        @SerialName("user_id") val userId: String? = null,
        val message: QuestionV2Dto? = null
    )

    // ✅ 定義 SocketTripInner 的結構
    @Serializable
    data class SocketTripInner(
        val message: String? = null,
        val places: List<PlaceDto>? = null
    )

    @Serializable
    data class PlaceDto(
        @SerialName("place_id") val placeId: String? = null,
        val name: String? = null,
        val address: String? = null,
        val rating: Double? = null,
        val lat: Double? = null,
        val lng: Double? = null
    )

    init {
        Log.d(TAG, "===== ChatRepositoryImpl 初始化 =====")
        // ❌ 不要在 init 中啟動監聽，改為在 connect() 時啟動
    }

    override suspend fun connect(tripId: String, userId: String, username: String) {
        Log.d(TAG, "🔌 connect() 被調用")
        Log.d(TAG, "  tripId: $tripId")
        Log.d(TAG, "  userId: $userId")
        Log.d(TAG, "  username: $username")

        // ✅ 如果是不同的 tripId，先清理舊連接
        if (currentTripId != null && currentTripId != tripId) {
            Log.d(TAG, "🔄 切換聊天室: $currentTripId -> $tripId")
            disconnect()
        }

        currentTripId = tripId

        // ✅ 重新啟動監聽（如果尚未啟動或已停止）
        if (listeningJob == null || listeningJob?.isActive != true) {
            Log.d(TAG, "🎧 重新啟動事件監聽")
            startListeningToSocketEvents()
        }

        // 等待連線成功後加入房間
        _isConnected
            .filter { it }
            .take(1)
            .collect {
                Log.d(TAG, "✅ 連線成功，加入房間")
                joinRoom(tripId, username, userId)
            }
    }

    private fun startListeningToSocketEvents() {
        // ✅ 取消舊的監聽任務
        listeningJob?.cancel()

        listeningJob = repositoryScope.launch {
            Log.d(TAG, "🎧 開始監聽 WebSocket 事件")
            connectToChat().collect { event ->
                Log.d(TAG, "📨 收到事件: ${event::class.simpleName}")

                when (event) {
                    is SocketEvent.Connected -> {
                        Log.d(TAG, "✅ WebSocket 連接成功")
                        _isConnected.value = true
                    }

                    is SocketEvent.Disconnected -> {
                        Log.d(TAG, "❌ WebSocket 斷線")
                        _isConnected.value = false
                    }

                    is SocketEvent.NewMessage -> {
                        handleNewMessage(event)
                    }

                    is SocketEvent.AiQuestionV2 -> {
                        handleAiQuestion(event)
                    }

                    is SocketEvent.SystemMessage -> {
                        handleSystemMessage(event)
                    }

                    is SocketEvent.AiResponse -> {
                        handleAiResponse(event)
                    }

                    else -> {
                        Log.d(TAG, "ℹ️ 忽略事件: ${event::class.simpleName}")
                    }
                }
            }
        }
    }

    // ✅ 處理新訊息
    private fun handleNewMessage(event: SocketEvent.NewMessage) {
        val messageText: String = event.message.content
        val senderId: String = event.message.userId
        Log.d(TAG, "💬 收到新訊息: $messageText (from: $senderId)")

        val tripId: String = currentTripId ?: return
        val currentUserId: String = session.currentUserId

        // 如果是用戶自己的訊息
        if (senderId == currentUserId && currentUserId.isNotBlank()) {
            addMessageToList(
                socketMessage = event.message,
                tripId = tripId,
                isAi = false,
                textToShow = messageText,
                suggestions = null,
                buttons = null
            )
            Log.d(TAG, "✅ 用戶自己的訊息已加入列表")
            return
        }

        // 嘗試解析 AI 結構化回覆（包含按鈕）
        val aiResponsePayload: AiResponsePayload? = try {
            json.decodeFromString<AiResponsePayload>(messageText)
        } catch (_: Exception) {
            null
        }

        if (aiResponsePayload != null) {
            addMessageToList(
                socketMessage = event.message,
                tripId = tripId,
                isAi = true,
                textToShow = aiResponsePayload.message.orEmpty().ifEmpty { "AI 訊息" },
                suggestions = null,
                buttons = aiResponsePayload.buttons
            )
            Log.d(TAG, "✅ AI 結構化訊息 (含按鈕) 已加入列表")
            return
        }

        // 嘗試解析行程建議
        val tripResponse: SocketTripInner? = try {
            json.decodeFromString<SocketTripInner>(messageText)
        } catch (_: Exception) {
            null
        }

        val suggestions: List<PlaceLite>? = tripResponse?.places
            ?.mapNotNull { place ->
                // 必須有 placeId、lat、lng 才建立
                val id = place.placeId ?: return@mapNotNull null
                val latitude = place.lat ?: return@mapNotNull null
                val longitude = place.lng ?: return@mapNotNull null

                PlaceLite(
                    name = place.name ?: "未命名地點",
                    lat = latitude,
                    lng = longitude,
                    placeId = id,
                    address = place.address,
                    rating = place.rating
                )
            }
            ?.takeIf { it.isNotEmpty() }

        // 加入為 AI 訊息
        addMessageToList(
            socketMessage = event.message,
            tripId = tripId,
            isAi = true,
            textToShow = if (!suggestions.isNullOrEmpty()) "AI 已生成分析結果..." else messageText,
            suggestions = suggestions,
            buttons = null
        )
    }

    // ✅ 處理 AI 問題
    private fun handleAiQuestion(event: SocketEvent.AiQuestionV2) {
        val rawJson: String = event.rawJson
        Log.d(TAG, "🧩 收到 ai_question_v2: $rawJson")

        val tripId: String = currentTripId ?: return

        val questionDto: QuestionV2Dto? = try {
            val envelope = json.decodeFromString<AiQuestionEnvelope>(rawJson)
            envelope.message
        } catch (e: Exception) {
            Log.e(TAG, "❌ AiQuestionV2 JSON 解析失敗", e)
            null
        }

        val domainQuestion = questionDto?.let(QuestionMapper::fromV2)

        if (domainQuestion != null) {
            val newMessage = Message(
                tripId = tripId,
                sender = User("ai", "Trip AI", "", null, emptyList()),
                text = domainQuestion.text,
                timestamp = System.currentTimeMillis(),
                isAi = true,
                singleChoiceQuestion = domainQuestion,
                suggestions = null,
                buttons = null
            )

            // ✅ 去重檢查
            if (receivedMessageIds.add(newMessage.id)) {
                addMessage(tripId, newMessage)
                Log.d(TAG, "✅ 題目訊息已加入")
            }
        }
    }

    // ✅ 處理系統訊息
    private fun handleSystemMessage(event: SocketEvent.SystemMessage) {
        Log.d(TAG, "📢 收到系統訊息: ${event.message}")

        val tripId: String = currentTripId ?: return

        val msg = Message(
            tripId = tripId,
            sender = User("system", "Trip AI", "", null, emptyList()),
            text = event.message,
            timestamp = System.currentTimeMillis(),
            isAi = true,
            suggestions = null,
            buttons = null
        )

        // ✅ 去重檢查
        if (receivedMessageIds.add(msg.id)) {
            addMessage(tripId, msg)
            Log.d(TAG, "✅ 系統訊息已加入")
        }
    }

    // ✅ 處理 AI 回應（建議卡片）
    private fun handleAiResponse(event: SocketEvent.AiResponse) {
        val rawJson: String = event.rawJson
        Log.d(TAG, "🤖 收到 AI 建議 (ai_response): $rawJson")

        val tripId: String = currentTripId ?: return

        try {
            val payload: AiResponsePayload = json.decodeFromString<AiResponsePayload>(rawJson)

            // 加入文本訊息（包含按鈕）
            val messageTextToShow: String = payload.message.orEmpty().ifEmpty { "AI 已完成分析" }

            val aiMessage = Message(
                tripId = tripId,
                sender = User("ai", "Trip AI", "", null, emptyList()),
                text = messageTextToShow,
                timestamp = System.currentTimeMillis(),
                isAi = true,
                suggestions = null,
                buttons = payload.buttons
            )

            // ✅ 去重檢查
            if (receivedMessageIds.add(aiMessage.id)) {
                addMessage(tripId, aiMessage)
                Log.d(TAG, "✅ AI 文本及按鈕已加入列表。按鈕數: ${payload.buttons?.size ?: 0}")
            }

            // 處理結構化建議
            if (payload.recommendation != null) {
                Log.d(TAG, "✅ 結構化 AI 建議已儲存 (Type: ${payload.recommendation.type})")
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ AI 建議 JSON 解析失敗", e)
        }
    }

    // ✅ 添加訊息到列表（輔助函數）
    private fun addMessageToList(
        socketMessage: ChatMessage,
        tripId: String,
        isAi: Boolean,
        textToShow: String,
        suggestions: List<PlaceLite>?,
        buttons: List<ButtonDto>?
    ) {
        val msg = Message(
            tripId = tripId,
            sender = User(
                id = socketMessage.userId,
                name = socketMessage.username,
                email = "",
                avatarUrl = null,
                friends = emptyList()
            ),
            text = textToShow,
            timestamp = socketMessage.timestamp,
            isAi = isAi,
            suggestions = suggestions,
            buttons = buttons
        )

        // ✅ 去重檢查
        if (receivedMessageIds.add(msg.id)) {
            addMessage(tripId, msg)
            Log.d(TAG, "✅ 訊息已透過輔助函式加入列表")
        }
    }

    // ✅ 添加訊息到特定 tripId 的列表
    private fun addMessage(tripId: String, message: Message) {
        _messagesMap.update { map: Map<String, List<Message>> ->
            val currentList: List<Message> = map[tripId] ?: emptyList()
            map + (tripId to (currentList + message))
        }
    }

    override fun connectToChat(): Flow<SocketEvent> {
        return webSocketService.connect()
    }

    override fun joinRoom(tripId: String, username: String, userId: String) {
        Log.d(TAG, "===== joinRoom =====")
        currentTripId = tripId

        if (_isConnected.value) {
            webSocketService.joinRoom(tripId, username, userId)
            Log.d(TAG, "✅ joinRoom 已呼叫")
        } else {
            Log.w(TAG, "⚠️ WebSocket 未連線，無法加入房間")
        }
    }

    override fun leaveRoom(tripId: String, username: String) {
        Log.d(TAG, "===== leaveRoom =====")
        if (currentTripId == tripId) {
            currentTripId = null
        }
        webSocketService.leaveRoom(tripId, username)
    }

    override fun sendTypingStatus(tripId: String, username: String, isTyping: Boolean) {
        webSocketService.sendTypingStatus(tripId, username, isTyping)
    }

    override fun disconnect() {
        Log.d(TAG, "===== disconnect =====")

        // 清理當前 tripId 的訊息
        if (currentTripId != null) {
            _messagesMap.update { map: Map<String, List<Message>> ->
                map - currentTripId!!
            }
        }

        // 清空已收到訊息 ID
        receivedMessageIds.clear()

        // ✅ 取消監聽任務
        listeningJob?.cancel()
        listeningJob = null

        // 斷開 WebSocket
        webSocketService.disconnect()

        // 重置狀態
        currentTripId = null
        _isConnected.value = false

        Log.d(TAG, "✅ 已清理所有訊息和連接")
    }

    override fun observeMessages(tripId: String): Flow<List<Message>> {
        Log.d(TAG, "===== observeMessages =====")
        Log.d(TAG, "  tripId: $tripId")

        // 返回該 tripId 的訊息流
        return _messagesMap.map { map: Map<String, List<Message>> ->
            map[tripId] ?: emptyList()
        }
    }

    override fun sendMessage(userId: String, tripId: String, message: String) {
        Log.d(TAG, "📤 準備發送訊息: $message")

        if (_isConnected.value) {
            webSocketService.sendMessage(tripId, userId, message)

            // ✅ 立即顯示使用者自己的訊息
            val userMessage = Message(
                tripId = tripId,
                sender = User(
                    id = userId,
                    name = "You",
                    email = "",
                    avatarUrl = null,
                    friends = emptyList()
                ),
                text = message,
                timestamp = System.currentTimeMillis(),
                isAi = false,
                suggestions = null,
                buttons = null
            )

            // ✅ 去重檢查
            if (receivedMessageIds.add(userMessage.id)) {
                addMessage(tripId, userMessage)
                Log.d(TAG, "✅ 訊息已發送並顯示")
            }

        } else {
            Log.e(TAG, "❌ WebSocket 未連線，無法發送訊息")
        }
    }

    override suspend fun sendQuestionAnswer(
        tripId: String,
        questionId: String,
        value: String
    ) {
        val answerPayload: String = json.encodeToString(
            QuestionAnswerDto(
                questionId = questionId,
                answer = value
            )
        )
        webSocketService.emit("send_answer", answerPayload, tripId)
    }

    override suspend fun analyze(tripId: String) {
        try {
            val currentUserId: String = session.currentUserId

            if (currentUserId.isBlank()) {
                Log.e(TAG, "❌ 使用者 ID 為空，無法發送分析請求")
                return
            }

            // 將 analyze 轉換為發送一條普通聊天訊息
            sendMessage(
                userId = currentUserId,
                tripId = tripId,
                message = "分析" // 後端 Socket 期望的特殊指令
            )

            Log.d(TAG, "✅ 成功將 Analyze 請求轉換為 Socket 訊息發送")
        } catch (e: Exception) {
            Log.e(TAG, "❌ 發送 '分析' 命令失敗", e)
            throw e
        }
    }
}