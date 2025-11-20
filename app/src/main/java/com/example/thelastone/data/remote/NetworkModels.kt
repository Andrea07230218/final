package com.example.thelastone.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- 請求 (Request) 資料模型 ---

@Serializable
data class ApiRecommendRequest(
    @SerialName("user_id") // 確保 JSON key 和 Python 一致
    val userId: String,

    val form: RecommendationForm // 把 API 專用模型包在這裡
)

/**
 * 這是 API (FastAPI) 實際接收的表單內容。
 * ✅ 已加入所有遺失的欄位
 */
@Serializable
data class RecommendationForm(
    // --- 你原本就有的欄位 ---
    @SerialName("locations") val locations: List<String>,
    @SerialName("days") val days: Int,
    @SerialName("preferences") val preferences: List<String>,
    @SerialName("exclude") val exclude: List<String>,
    @SerialName("transportation") val transportation: String,
    @SerialName("notes") val notes: String? = null,

    // --- 🔽🔽 ‼️ 這是最終修正版 ‼️ 🔽🔽 ---

    @SerialName("trip_name")
    val tripName: String? = null,

    @SerialName("start_date")
    val startDate: String? = null,

    @SerialName("end_date")
    val endDate: String? = null,

    @SerialName("activity_start")
    val activityStart: String? = null, // 👈 這裡加上 = null

    @SerialName("activity_end")
    val activityEnd: String? = null, // 👈 這裡加上 = null

    @SerialName("total_budget")
    val totalBudget: Int? = null, // 👈 這裡加上 = null

    @SerialName("avg_age")
    val avgAge: String? = null,

    @SerialName("use_gmaps_rating")
    val useGmapsRating: Boolean? = null,

    @SerialName("visibility")
    val visibility: String? = null
)
/**
 * 這是你原檔案中的舊模型，先保留不動，
 * 雖然 ApiRecommendRequest 已經取代了它的功能。
 */
@Serializable
data class RecommendRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("form") val form: RecommendationForm
)


// --- 回應 (Response) 資料模型 (保持不變) ---

@Serializable
data class Place(
    @SerialName("name") val name: String? = "Unknown Place",
    @SerialName("place_id") val placeId: String? = null
)

@Serializable
data class RecommendationResponse(
    @SerialName("trip_id") val tripId: String,
    @SerialName("trip_name") val tripName: String,
    @SerialName("html") val itineraryHtml: String,
    @SerialName("markdown") val markdown: String,
    @SerialName("summary") val summary: String,
    @SerialName("days") val days: Int,
    @SerialName("used_places") val usedPlaces: List<Place>,
    @SerialName("locations_text") val locationsText: String,
    @SerialName("error") val error: Boolean,
    @SerialName("error_message") val errorMessage: String? = null
)