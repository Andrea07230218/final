package com.example.thelastone.data.model

import kotlinx.serialization.Serializable

@Serializable
data class StartInfo(
    val placeId: String,
    val weather: WeatherInfo,        // ✅ 必須是物件
    val openNow: Boolean?,
    val openStatusText: String?,
    val openingHours: List<String> = emptyList(),
    val alternatives: List<Alternative> = emptyList(),
    val page: Int = 0
)

@Serializable
data class WeatherInfo(
    val summary: String,
    val temperatureC: Int,
    val rainProbability: Int? = null
)

// (Alternative 保持不變)
@Serializable
data class Alternative(
    val placeId: String,
    val name: String,
    val address: String? = null,
    val rating: Double? = null,
    val userRatingsTotal: Int? = null,
    val lat: Double,
    val lng: Double,
    val openStatusText: String? = null,
    val photoUrl: String? = null
)