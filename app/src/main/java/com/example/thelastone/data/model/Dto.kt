// data/model/Dto.kt
package com.example.thelastone.data.model

import kotlinx.serialization.Serializable

// ========== 按鈕 DTO ==========
@Serializable
data class ButtonDto(
    val label: String,
    val value: String
)

// ========== 行程節點相關 DTO ==========
@Serializable
data class TripNodePlaceDto(
    val place_id: String,
    val name: String,
    val rating: Double? = null,
    val reviews: Int? = null,
    val address: String? = null,
    val lat: Double,
    val lng: Double,
    val open_text: String? = null
)

@Serializable
data class TripNodeDto(
    val node_id: String,
    val day: Int,
    val places: List<TripNodePlaceDto>
)

@Serializable
data class SocketTripInner(
    val nodes: List<TripNodeDto>
)

// ========== AI 回應 DTO ==========
@Serializable
data class AiResponsePayload(
    val message: String? = null,
    val recommendation: AiRecommendationData? = null,
    val buttons: List<ButtonDto>? = null
)

