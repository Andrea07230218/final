package com.example.thelastone.data.repo.impl

import com.example.thelastone.data.model.Alternative
import com.example.thelastone.data.model.Place
import com.example.thelastone.data.model.StartInfo
import com.example.thelastone.data.model.WeatherInfo // 👈 1. 補上這個 Import
import com.example.thelastone.data.repo.StartRepository
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue
import kotlin.random.Random

class StartRepositoryFake : StartRepository {

    override suspend fun getStartInfo(place: Place): StartInfo {
        delay(450)
        val seed = place.placeId.hashCode().absoluteValue
        val rnd = Random(seed)
        val temp = 24 + rnd.nextInt(10)
        val rain = listOf(null, 10, 20, 30, 40, 50).random(rnd)
        val summary = if ((rain ?: 0) > 30) "雨天" else "晴朗"
        val openNow = listOf(true, false, null).random(rnd)
        val status = if (openNow == true) "營業中" else "已打烊"

        return StartInfo(
            placeId = place.placeId,
            weather = WeatherInfo(summary, temp, rain), // ✅ 這裡現在正確了
            openNow = openNow,
            openStatusText = status,
            openingHours = emptyList(),
            alternatives = emptyList(),
            page = 0
        )
    }

    override suspend fun getAlternatives(place: Place, weatherCondition: String, limit: Int): List<Alternative> {
        // (你的假資料邏輯，不需要變動)
        delay(350)
        val rnd = Random(place.placeId.hashCode().absoluteValue + limit)
        return (1..limit).map { i ->
            Alternative(
                placeId = "${place.placeId}_ALT_$i",
                name = "替代景點 #$i",
                lat = 22.0, lng = 120.0,
                rating = 4.5, userRatingsTotal = 100
            )
        }
    }
}