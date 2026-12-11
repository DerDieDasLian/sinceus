package app.sinceus.ui

import androidx.compose.ui.window.DialogProperties

/** Dialog über den ganzen Bildschirm, auch hinter Status- und Navigationsleiste (Fotos ansehen) */
expect fun fullScreenDialog(): DialogProperties
