package com.wayfarer.app.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.wayfarer.app.WayFarerApp
import com.wayfarer.app.data.repository.WayFarerRepository
import com.wayfarer.app.utils.Resource
import kotlinx.coroutines.launch

class DetailViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WayFarerApp
    private val repo = WayFarerRepository(app.localDatabase)

    private val _bookingState = MutableLiveData<Resource<Boolean>>()
    val bookingState: LiveData<Resource<Boolean>> = _bookingState

    fun bookTour(tourId: String, price: Double) {
        val userId = app.sessionManager.getUser()?.id
        if (userId.isNullOrEmpty()) {
            _bookingState.value = Resource.Error("Please sign in to book a tour")
            return
        }
        _bookingState.value = Resource.Loading
        viewModelScope.launch {
            _bookingState.value = repo.createBooking(tourId, price, userId)
        }
    }
}
