package com.example.thelastone.data.remote

import com.example.thelastone.data.model.Alternative
import com.example.thelastone.data.model.StartInfo
import com.example.thelastone.data.model.Trip
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// ... (GeneralRecommendationResponse 保持不變) ...
@Serializable
data class GeneralRecommendationResponse(
    val top3: List<Trip>,
    val more: List<Trip>,
    val user_id: String,
    val generated_at: String
)

// ... (ReplaceActivityRequest 保持不變) ...
@Serializable
data class ReplaceActivityRequest(
    val old_activity_id: String,
    val new_activity_data: Alternative
)

@Serializable
data class StartInfoRequest(
    val placeId: String,
    val lat: Double,
    val lng: Double
)

// 🔽🔽 修正：把被註解掉的欄位加回來！ 🔽🔽
@Serializable
data class AlternativesRequest(
    @SerialName("current_place_id") val currentPlaceId: String,
    // ‼️ 這些欄位必須存在，Repository 才能傳送資料 ‼️
    val lat: Double,
    val lng: Double,
    val weather: String? = null,
    @SerialName("max_results") val maxResults: Int = 10,
    // page 參數後端沒用到，可以拿掉，或是留著但不傳
    val page: Int = 0
)
// 🔼🔼

interface ApiService {
    @POST("/")
    suspend fun getRecommendations(@Body requestWrapper: ApiRecommendRequest): Trip

    @GET("api/recommendations")
    suspend fun getGeneralRecommendations(
        @Query("top_k") topK: Int = 5,
        @Query("more_k") moreK: Int = 10
    ): GeneralRecommendationResponse

    @POST("trips/{tripId}/replace")
    suspend fun replaceActivity(
        @Path("tripId") tripId: String,
        @Body request: ReplaceActivityRequest
    ): Trip

    // Start 流程
    @POST("startInfo")
    suspend fun getStartInfo(@Body request: StartInfoRequest): StartInfo

    @POST("alternatives")
    suspend fun getAlternatives(@Body request: AlternativesRequest): List<Alternative>
}