// 檔案路徑：data/model/Trip.kt
package com.example.thelastone.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TripVisibility { PUBLIC, PRIVATE }

@Serializable
@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey val id: String,
    val createdBy: String,
    val name: String,
    val locations: String,

    // 👇 確認有這個欄位
    @SerialName("photoUrl")
    val photoUrl: String? = null,

    val totalBudget: Int?,
    val startDate: String?,
    val endDate: String?,
    val activityStart: String?,
    val activityEnd: String?,
    val avgAge: AgeBand,
    val transportPreferences: List<String>,
    val useGmapsRating: Boolean,
    val styles: List<String>,
    val visibility: TripVisibility = TripVisibility.PRIVATE,
    val members: List<String> = emptyList(),
    val days: List<DaySchedule> = emptyList()
)

@Serializable
data class DaySchedule(
    @SerialName("date")
    val date: String,

    @SerialName("city")
    val city: String? = null,

    @SerialName("slots")
    val slots: List<Slot> = emptyList()
)

@Serializable
data class Slot(
    @SerialName("label")
    val label: String,

    @SerialName("window")
    val window: List<String>,

    @SerialName("places")
    val places: List<Activity> = emptyList()
)

@Serializable
data class Activity(
    @SerialName("place_id")
    val id: String,

    @SerialName("name")
    val name: String,

    @SerialName("category")
    val category: String? = null,

    @SerialName("stay_minutes")
    val stayMinutes: Int? = null,

    @SerialName("rating")
    val rating: Double? = null,

    @SerialName("reviews")
    val reviews: Int? = null,

    @SerialName("address")
    val address: String? = null,

    @SerialName("map_url")
    val mapUrl: String? = null,

    @SerialName("open_text")
    val openText: String? = null,

    @SerialName("types")
    val types: List<String> = emptyList(),

    @SerialName("lat")
    val lat: Double,

    @SerialName("lng")
    val lng: Double,

    @SerialName("_from_prev_leg_min")
    val fromPrevLegMin: Int? = null,

    // 👇 加入這個欄位（從 API 接收）
    @SerialName("photo_url")
    val photoUrlFromApi: String? = null
) {
    // 👇 修改這個 getter，返回從 API 接收的值
    val photoUrl: String?
        get() = photoUrlFromApi

    val userRatingsTotal: Int?
        get() = reviews

    val openingHours: List<String>
        get() = openText?.let { listOf(it) } ?: emptyList()

    val openNow: Boolean?
        get() = null

    val openStatusText: String?
        get() = openText

    val startTime: String? get() = null
    val endTime: String? get() = null
    val note: String? get() = null
}

/**
 * ✅ 修正：優先使用 Trip 自己的 photoUrl
 */
fun Trip.coverPhotoUrl(): String? {
    // 1. 優先使用 Trip 本身的 photoUrl
    if (!photoUrl.isNullOrBlank()) {
        return photoUrl
    }

    // 2. 備用：從第一個有照片的 Activity 取得
    for (day in days) {
        for (slot in day.slots) {
            for (act in slot.places) {
                val url = act.photoUrl
                if (!url.isNullOrBlank()) return url
            }
        }
    }

    // 3. 都沒有就返回 null
    return null
}