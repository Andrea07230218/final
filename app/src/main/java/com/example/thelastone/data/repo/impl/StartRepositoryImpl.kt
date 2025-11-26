package com.example.thelastone.data.repo.impl

import com.example.thelastone.data.model.Alternative
import com.example.thelastone.data.model.Place
import com.example.thelastone.data.model.StartInfo
import com.example.thelastone.data.remote.ApiService
import com.example.thelastone.data.remote.AlternativesRequest
import com.example.thelastone.data.remote.StartInfoRequest
import com.example.thelastone.data.repo.StartRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StartRepositoryImpl @Inject constructor(
    private val apiService: ApiService
) : StartRepository {

    override suspend fun getStartInfo(place: Place): StartInfo {
        return withContext(Dispatchers.IO) {
            val req = StartInfoRequest(
                placeId = place.placeId,
                lat = place.lat,
                lng = place.lng
            )
            // 後端回傳的 JSON 會自動對應到你的 StartInfo (含 WeatherInfo)
            apiService.getStartInfo(req)
        }
    }

    override suspend fun getAlternatives(place: Place, weatherCondition: String, limit: Int): List<Alternative> {
        return withContext(Dispatchers.IO) {
            // 🔽 修正：填入後端需要的經緯度和天氣
            val req = AlternativesRequest(
                currentPlaceId = place.placeId,
                lat = place.lat,
                lng = place.lng,
                weather = weatherCondition.lowercase(),
                maxResults = limit
            )
            apiService.getAlternatives(req)
        }
    }
}