package com.example.thelastone.utils

import com.example.thelastone.data.model.Trip

// TripPermissions.kt
data class TripPerms(
    val isOwner: Boolean,
    val isMember: Boolean
) {
    val canChat get() = isOwner || isMember
    val canEditTrip get() = isOwner
    val readOnly get() = !canChat
}

fun Trip.computePerms(currentUid: String): TripPerms {
    // 🔽🔽 修正：this.members 已經是 List<String> 了，直接使用即可 🔽🔽
    val memberIds = this.members
    // 🔼🔼 (移除了 .map { it.id })

    return TripPerms(
        isOwner = (this.createdBy == currentUid),
        isMember = currentUid in memberIds
    )
}