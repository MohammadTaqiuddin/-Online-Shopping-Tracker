package com.example.apptest2.ui.screens.shoppinglist

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.google.maps.android.compose.rememberMarkerState
import androidx.compose.ui.unit.dp
import com.example.apptest2.data.remote.dto.LocationData
import com.example.apptest2.viewmodel.LocationViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

/**
 * Inline Google Maps picker rendered by `ShoppingListScreen` when assigning a store address.
 * Waits for [LocationViewModel.fetchAddress] to resolve before invoking [onLocationConfirmed].
 */
@Composable
fun LocationSelectionScreen(
    initialLocation: LocationData,
    locationViewModel: LocationViewModel,
    onLocationConfirmed: (LocationData, String?) -> Unit,
    onCancel: () -> Unit
) {
    val userLocation = remember {
        mutableStateOf(
            LatLng(
                initialLocation.latitude,
                initialLocation.longitude
            )
        )
    }



    // Remember the MarkerState for the marker and update its position when userLocation changes
    val markerState = rememberMarkerState(position = userLocation.value)

    // Whenever userLocation.value changes, update markerState.position
    LaunchedEffect(userLocation.value) {
        markerState.position = userLocation.value
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(userLocation.value, 10f)
    }

    val isLoading by locationViewModel.isLoading.collectAsState()
    val address by locationViewModel.address.collectAsState()
    val error by locationViewModel.errorMessage.collectAsState()

    // Track whether user has clicked Confirm and we are waiting for an address result
    var confirmClicked by remember { mutableStateOf(false) }

    // When confirmClicked is true, wait for address to be updated by viewModel.
    LaunchedEffect(confirmClicked, address, isLoading, error) {
        if (!confirmClicked) return@LaunchedEffect

        // If an address is available, call the callback and reset state
        if (!isLoading && address != null) {
            val location = LocationData(userLocation.value.latitude, userLocation.value.longitude)
            onLocationConfirmed(location, address)
            confirmClicked = false
        }

        // If not loading and there is an error, reset the confirmClicked so user can retry
        if (!isLoading && error != null) {
            confirmClicked = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.weight(1f),
            cameraPositionState = cameraPositionState,
            onMapClick = { latLng ->
                userLocation.value = latLng
                locationViewModel.clearAddressState()
            }
        ) {
            Marker(state = markerState)
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        address?.let {
            Text(text = "Address: $it", modifier = Modifier.padding(16.dp))
        }

        error?.let {
            Text(
                text = "Error: $it",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    // Cancel: stop waiting for address and notify parent to close this screen
                    confirmClicked = false
                    onCancel()
                },
                modifier = Modifier.weight(1f),
                enabled = true // allow cancel even while loading
            ) {
                Text("Cancel")
            }

            Button(
                onClick = {
                    val location = LocationData(userLocation.value.latitude, userLocation.value.longitude)
                    // Start fetching the address and mark that we are waiting for the result
                    confirmClicked = true
                    locationViewModel.fetchAddress("${location.latitude},${location.longitude}")
                },
                modifier = Modifier.weight(1f),
                enabled = !isLoading // prevent re-click while loading
            ) {
                Text("Confirm Location")
            }
        }
    }
}