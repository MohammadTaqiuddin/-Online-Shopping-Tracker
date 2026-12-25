package com.example.apptest2.viewmodel

import com.example.apptest2.data.remote.GeocodingApiService
import com.example.apptest2.data.remote.dto.GeocodingResponse
import com.example.apptest2.data.remote.dto.GeocodingResult
import com.example.apptest2.data.remote.dto.LocationData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocationViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun updateLocation_updatesCurrentLocation() {
        val vm = LocationViewModel(FakeGeocodingApiService(), geocodingApiKeyOverride = "test-key")
        val location = LocationData(17.385, 78.4867)

        vm.updateLocation(location)

        assertEquals(location, vm.currentLocation.value)
    }

    @Test
    fun fetchAddress_withBlankApiKey_setsErrorWithoutCallingApi() = runTest(testDispatcher) {
        val api = FakeGeocodingApiService()
        val vm = LocationViewModel(api, geocodingApiKeyOverride = "")

        vm.fetchAddress("17.385,78.4867")
        advanceUntilIdle()

        assertFalse(api.wasCalled)
        assertNull(vm.address.value)
        assertEquals(
            "GEOCODING_API_KEY is not configured in local.properties.",
            vm.errorMessage.value
        )
    }

    @Test
    fun fetchAddress_withOkStatus_setsAddressAndClearsLoading() = runTest(testDispatcher) {
        val api = FakeGeocodingApiService(
            response = GeocodingResponse(
                status = "OK",
                results = listOf(GeocodingResult("Hyderabad, Telangana, India"))
            )
        )
        val vm = LocationViewModel(api, geocodingApiKeyOverride = "test-key")

        vm.fetchAddress("17.385,78.4867")
        advanceUntilIdle()

        assertFalse(vm.isLoading.value)
        assertEquals("Hyderabad, Telangana, India", vm.address.value)
        assertNull(vm.errorMessage.value)

        vm.clearAddressState()
        assertNull(vm.address.value)
        assertNull(vm.errorMessage.value)
    }

    @Test
    fun fetchAddress_withNonOkStatus_setsError() = runTest(testDispatcher) {
        val api = FakeGeocodingApiService(
            response = GeocodingResponse(status = "ZERO_RESULTS", results = emptyList())
        )
        val vm = LocationViewModel(api, geocodingApiKeyOverride = "test-key")

        vm.fetchAddress("0.0,0.0")
        advanceUntilIdle()

        assertFalse(vm.isLoading.value)
        assertNull(vm.address.value)
        assertEquals("Geocoding failed: ZERO_RESULTS", vm.errorMessage.value)
    }

    @Test
    fun fetchAddress_whenServiceThrows_setsErrorMessage() = runTest(testDispatcher) {
        val api = FakeGeocodingApiService(errorMessage = "Network down")
        val vm = LocationViewModel(api, geocodingApiKeyOverride = "test-key")

        vm.fetchAddress("17.385,78.4867")
        advanceUntilIdle()

        assertFalse(vm.isLoading.value)
        assertNull(vm.address.value)
        assertEquals("Network down", vm.errorMessage.value)
    }

    private class FakeGeocodingApiService(
        private val response: GeocodingResponse = GeocodingResponse(emptyList(), "OK"),
        private val errorMessage: String? = null
    ) : GeocodingApiService {
        var wasCalled = false

        override suspend fun getAddressFromCoordinates(
            latLng: String,
            apiKey: String
        ): GeocodingResponse {
            wasCalled = true
            if (errorMessage != null) error(errorMessage)
            return response
        }
    }
}
