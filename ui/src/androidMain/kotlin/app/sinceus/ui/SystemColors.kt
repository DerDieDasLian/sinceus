package app.sinceus.ui

import android.os.Build

internal actual fun systemColorsAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
