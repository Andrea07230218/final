package com.example.thelastone.data.repo

import com.example.thelastone.data.model.Alternative
import com.example.thelastone.data.model.Place
import com.example.thelastone.data.model.StartInfo

interface StartRepository {
    suspend fun getStartInfo(place: Place): StartInfo

    // 🔽 修正：參數改為 (Place, String, Int) 以配合後端需求
    suspend fun getAlternatives(place: Place, weatherCondition: String, limit: Int): List<Alternative>
}