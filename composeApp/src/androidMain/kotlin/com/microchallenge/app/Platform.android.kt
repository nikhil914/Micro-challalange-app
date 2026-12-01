package com.microchallenge.app

import android.os.Build

actual fun platformName(): String = "Android ${Build.VERSION.RELEASE}"
