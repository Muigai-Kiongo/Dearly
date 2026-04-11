package com.mkon.dearly

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DearlyApplication : Application() {
    // You don't actually need to put any code in here right now.
    // The @HiltAndroidApp annotation does all the heavy lifting.
}