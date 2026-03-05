package com.example.apptest2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apptest2.data.remote.dto.LocationData
import com.example.apptest2.di.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

class LocationViewModel() : ViewModel() {

    private val _currentLocation = MutableStateFlow<LocationData?>(null)
    val currentLocation: StateFlow<LocationData?> = _currentLocation

    fun updateLocation(location: LocationData) {
        _currentLocation.value = location
    }

    private val _address = MutableStateFlow<String?>(null)
    val address: StateFlow<String?> = _address

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    companion object {
        private const val API_KEY = "your geo coding key google"
    }

    fun fetchAddress(latLng: String) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val result = RetrofitClient.create().getAddressFromCoordinates(
                    latLng,
                    API_KEY
                )
                _address.value =
                    result.results.firstOrNull()?.formatted_address ?: "No address found"
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Error fetching address"
                Timber.tag("LocationViewModel").e(e, "Error: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
}