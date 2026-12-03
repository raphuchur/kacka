package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.KackaDatabase
import com.example.data.repository.KackaRepository
import com.example.service.AppUpdateService
import com.example.service.LocationService
import com.example.service.SmsDispatchService
import com.example.ui.KackaApp
import com.example.ui.KackaViewModel
import com.example.ui.theme.KackaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = KackaDatabase.getInstance(applicationContext)
        val repository = KackaRepository(database.kackaDao())
        val locationService = LocationService(applicationContext)
        val smsDispatchService = SmsDispatchService(applicationContext)
        val appUpdateService = AppUpdateService(applicationContext)
        val factory = KackaViewModel.Factory(
            repository = repository,
            locationService = locationService,
            smsDispatchService = smsDispatchService,
            appUpdateService = appUpdateService
        )

        setContent {
            KackaTheme {
                val viewModel: KackaViewModel = viewModel(factory = factory)
                KackaApp(viewModel = viewModel)
            }
        }
    }
}
