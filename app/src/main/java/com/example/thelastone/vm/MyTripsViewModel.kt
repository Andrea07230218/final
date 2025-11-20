// 檔案路徑：vm/MyTripsViewModel.kt
package com.example.thelastone.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.thelastone.data.model.Trip
import com.example.thelastone.data.repo.TripRepository
import com.example.thelastone.di.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface MyTripsUiState {
    data object Loading : MyTripsUiState
    data class Data(
        val createdByMe: List<Trip>,
        val joinedByMe: List<Trip>
    ) : MyTripsUiState
    data object Empty : MyTripsUiState
    data class Error(val message: String) : MyTripsUiState
}

@HiltViewModel
class MyTripsViewModel @Inject constructor(
    private val repo: TripRepository,
    private val session: SessionManager
) : ViewModel() {

    private val retry = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<MyTripsUiState> =
        retry.onStart { emit(Unit) }
            .flatMapLatest {
                // 1. 監聽資料庫中的所有行程
                repo.observeMyTrips()
                    // 2. 結合目前登入的使用者資訊 (User 物件，而不只是 ID)
                    .combine(session.auth.filterNotNull().map { it.user }) { trips, user ->

                        // 🔽🔽 3. 修正過濾邏輯：同時比對 ID 和 Name/Email 🔽🔽
                        // 因為後端存的 createdBy 是 email (user.name)，但 user.id 是 MongoID
                        val myIds = setOf(user.id, user.name, user.email)

                        val created = trips.filter { trip ->
                            trip.createdBy in myIds
                        }

                        val joined = trips.filter { trip ->
                            // 如果不是我建立的，且成員名單包含我
                            // trip.members 也是 List<String> (Email)，所以也要用 myIds 比對
                            trip.createdBy !in myIds && trip.members.any { it in myIds }
                        }
                        // 🔼🔼

                        created to joined
                    }
                    .map { (created, joined) ->
                        if (created.isEmpty() && joined.isEmpty()) MyTripsUiState.Empty
                        else MyTripsUiState.Data(createdByMe = created, joinedByMe = joined)
                    }
                    .onStart { emit(MyTripsUiState.Loading) }
            }
            .catch { emit(MyTripsUiState.Error(it.message ?: "Load failed")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyTripsUiState.Loading)

    fun retry() { retry.tryEmit(Unit) }
}