// data/repo/ChatRepository.kt
package com.example.thelastone.data.repo

import com.example.thelastone.data.model.Message
import com.example.thelastone.data.model.PlaceLite
import com.example.thelastone.data.remote.SocketEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

/**
 * 聊天功能的 Repository 介面
 *
 * 負責管理 WebSocket 連接、訊息收發、以及與後端的即時通訊
 */
interface ChatRepository {

    // ==================== WebSocket 連接管理 ====================

    /**
     * 連接到指定行程的聊天室
     *
     * @param tripId 行程 ID
     * @param userId 使用者 ID
     * @param username 使用者名稱
     *
     * 注意：如果已連接到其他 tripId，會先自動斷開舊連接
     */
    suspend fun connect(tripId: String, userId: String, username: String)

    /**
     * 監聽 WebSocket 連接事件
     *
     * @return Flow<SocketEvent> 包含連接、斷線、訊息等各種事件
     */
    fun connectToChat(): Flow<SocketEvent>

    /**
     * 加入指定的聊天室
     *
     * @param tripId 行程 ID
     * @param username 使用者名稱
     * @param userId 使用者 ID
     */
    fun joinRoom(tripId: String, username: String, userId: String)

    /**
     * 離開指定的聊天室
     *
     * @param tripId 行程 ID
     * @param username 使用者名稱
     */
    fun leaveRoom(tripId: String, username: String)

    /**
     * 發送打字狀態
     *
     * @param tripId 行程 ID
     * @param username 使用者名稱
     * @param isTyping true: 正在輸入, false: 停止輸入
     */
    fun sendTypingStatus(tripId: String, username: String, isTyping: Boolean)

    /**
     * 斷開 WebSocket 連接
     *
     * 會清空當前聊天室的訊息、重置狀態、移除所有監聽器
     */
    fun disconnect()

    // ==================== 訊息管理 ====================

    /**
     * 觀察指定行程的訊息列表
     *
     * @param tripId 行程 ID
     * @return Flow<List<Message>> 該行程的即時訊息流
     *
     * 注意：只會回傳當前連接的 tripId 的訊息，不同 tripId 的訊息是隔離的
     */
    fun observeMessages(tripId: String): Flow<List<Message>>

    /**
     * 發送聊天訊息
     *
     * @param userId 發送者 ID
     * @param tripId 行程 ID
     * @param message 訊息內容
     *
     * 注意：訊息會立即顯示在本地，同時透過 WebSocket 發送到伺服器
     */
    fun sendMessage(userId: String, tripId: String, message: String)

    // ==================== AI 互動 ====================

    /**
     * 請求 AI 分析當前行程
     *
     * @param tripId 行程 ID
     *
     * 實際上會轉換為發送一條特殊訊息 "分析" 到聊天室
     */
    suspend fun analyze(tripId: String)

    /**
     * 發送問題的答案給 AI
     *
     * @param tripId 行程 ID
     * @param questionId 問題 ID
     * @param value 答案值
     *
     * 用於回答 AI 的單選題或其他互動式問題
     */
    suspend fun sendQuestionAnswer(
        tripId: String,
        questionId: String,
        value: String
    )

    // ==================== 推薦系統（可選） ====================

    /**
     * 觀察 AI 推薦的地點列表
     *
     * @return SharedFlow<List<PlaceLite>> AI 推薦的地點流
     *
     * 注意：這是一個可選功能，如果不需要可以移除
     */
    val recommendationsFlow: SharedFlow<List<PlaceLite>>
        get() = throw NotImplementedError("推薦功能尚未實作")

    // ==================== 歷史訊息（待實作） ====================

    /**
     * 刷新指定行程的歷史訊息
     *
     * @param tripId 行程 ID
     *
     * TODO: 從後端 API 載入歷史訊息並合併到訊息流中
     */
    suspend fun refresh(tripId: String) {
        // 待實作：載入歷史訊息
        throw NotImplementedError("歷史訊息功能待實作")
    }
}