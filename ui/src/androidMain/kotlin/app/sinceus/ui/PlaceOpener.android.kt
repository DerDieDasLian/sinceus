package app.sinceus.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.moment_no_maps
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun rememberPlaceOpener(): (String) -> Unit {
    val context = LocalContext.current
    val noMaps = stringResource(Res.string.moment_no_maps)
    return remember(context, noMaps) {
        { place ->
            val uri = Uri.parse("geo:0,0?q=" + Uri.encode(place))
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noMaps, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
