package com.example.thelastone.data.model

import kotlinx.serialization.Serializable // ⬅️ 1. 一定要 import

// ===== 使用者資訊 =====
@Serializable // ⬅️ 2. 加上這個 (這解決了 Trip.kt 的錯誤)
data class User(
    val id: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
    val friends: List<String> = emptyList()
)

// ===== API 請求 (Request) =====
@Serializable // ⬅️ 3. 也要加
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable // ⬅️ 4. 也要加
data class RegisterRequest(
    val email: String,
    val password: String
)

// ===== API 回應 (Response) =====
@Serializable // ⬅️ 5. 也要加
data class LoginResponse(
    val message: String?,
    val redirect: String?,
    val token: String,
    val user: UserDto // ⬅️ 7. 確保 UserDto 也加上了 @Serializable
)

@Serializable // ⬅️ 6. 也要加
data class RegisterResponse(
    val message: String,
    val detail: String? = null
)

// ===== MongoDB 使用者格式 (DTO) =====
@Serializable // ⬅️ 7. 也要加 (LoginResponse 會用到)
data class UserDto(
    val _id: String?,
    val email: String,
    val username: String,
    val password: String? = null
)