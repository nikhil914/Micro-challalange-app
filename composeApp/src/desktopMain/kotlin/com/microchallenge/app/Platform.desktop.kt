package com.microchallenge.app

actual fun platformName(): String = "Desktop (${System.getProperty("os.name")})"
