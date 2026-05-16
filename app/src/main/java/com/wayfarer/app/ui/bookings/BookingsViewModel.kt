package com.wayfarer.app.ui.bookings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.wayfarer.app.WayFarerApp
import com.wayfarer.app.data.models.Booking
import com.wayfarer.app.data.repository.WayFarerRepository
import com.wayfarer.app.utils.Resource
import kotlinx.coroutines.launch

class BookingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WayFarerApp
    private val repo = WayFarerRepository(app.localDatabase)

    private val _bookingsState = MutableLiveData<Resource<List<Booking>>>()
    val bookingsState: LiveData<Resource<List<Booking>>> = _bookingsState

    fun loadBookings() {
        val userId = app.sessionManager.getUser()?.id
        if (userId.isNullOrEmpty()) {
            _bookingsState.value = Resource.Success(emptyList())
            return
        }
        _bookingsState.value = Resource.Loading
        viewModelScope.launch {
            _bookingsState.value = repo.getMyBookings(userId)
        }
    }
}
