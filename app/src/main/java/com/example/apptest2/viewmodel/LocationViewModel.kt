package com.example.apptest2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apptest2.BuildConfig
import com.example.apptest2.data.remote.GeocodingApiService
import com.example.apptest2.data.remote.dto.LocationData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Manages the selected map pin coordinates and reverse-geocoding requests via [GeocodingApiService].
 * Provides an internal constructor override so JVM unit tests can supply a fake API key.
 */
@HiltViewModel
class LocationViewModel private constructor(
    private val geocodingApiService: GeocodingApiService,
    private val geocodingApiKeyProvider: () -> String
) : ViewModel() {

    @Inject
    constructor(
        geocodingApiService: GeocodingApiService
    ) : this(geocodingApiService, { BuildConfig.GEOCODING_API_KEY })

    internal constructor(
        geocodingApiService: GeocodingApiService,
        geocodingApiKeyOverride: String
    ) : this(geocodingApiService, { geocodingApiKeyOverride })

    private val _currentLocation = MutableStateFlow<LocationData?>(null)
    val currentLocation: StateFlow<LocationData?> = _currentLocation.asStateFlow()

    fun updateLocation(location: LocationData) {
        _currentLocation.value = location
    }

    private val _address = MutableStateFlow<String?>(null)
    val address: StateFlow<String?> = _address.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearAddressState() {
        _address.value = null
        _errorMessage.value = null
    }

    fun fetchAddress(latLng: String) {
        val apiKey = geocodingApiKeyProvider()
        if (apiKey.isBlank()) {
            _address.value = null
            _errorMessage.value = "GEOCODING_API_KEY is not configured in local.properties."
            return
        }

        _isLoading.value = true
        _errorMessage.value = null
        _address.value = null
        viewModelScope.launch {
            try {
                val result = geocodingApiService.getAddressFromCoordinates(
                    latLng,
                    apiKey
                )
                if (result.status == "OK") {
                    _address.value =
                        result.results.firstOrNull()?.formatted_address ?: "No address found"
                } else {
                    _errorMessage.value = "Geocoding failed: ${result.status}"
                }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Error fetching address"
                Timber.tag("LocationViewModel").e(e, "Error: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
}