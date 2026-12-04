package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.di.DefaultAppContainer

/**
 * Custom Application class holding the singleton [AppContainer] for manual DI
 * across Activities, Composables, and ViewModels.
 */
class HumanagotchiApplication : Application() {

    val container: AppContainer by lazy {
        DefaultAppContainer(this)
    }
}
