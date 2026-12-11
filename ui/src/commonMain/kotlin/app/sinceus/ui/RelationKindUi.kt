package app.sinceus.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.ui.graphics.vector.ImageVector
import app.sinceus.data.RelationKind
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.before_family_long
import app.sinceus.ui.res.before_friends_long
import app.sinceus.ui.res.before_together_long
import app.sinceus.ui.res.family_for
import app.sinceus.ui.res.family_since_long
import app.sinceus.ui.res.friends_for
import app.sinceus.ui.res.friends_since_long
import app.sinceus.ui.res.kind_family
import app.sinceus.ui.res.kind_friends
import app.sinceus.ui.res.kind_love
import app.sinceus.ui.res.together_for
import app.sinceus.ui.res.together_since_long
import org.jetbrains.compose.resources.StringResource

/** Name der Art für die Auswahl, z. B. „Freundschaft“ */
val RelationKind.title: StringResource
    get() = when (this) {
        RelationKind.LOVE -> Res.string.kind_love
        RelationKind.FRIENDS -> Res.string.kind_friends
        RelationKind.FAMILY -> Res.string.kind_family
    }

/** Überschrift über dem Tageszähler, z. B. „Together for“ oder „Friends for“ */
val RelationKind.forLabel: StringResource
    get() = when (this) {
        RelationKind.LOVE -> Res.string.together_for
        RelationKind.FRIENDS -> Res.string.friends_for
        RelationKind.FAMILY -> Res.string.family_for
    }

/** „Together since %1$s“ und die Gegenstücke für Freundschaft und Familie */
val RelationKind.sinceLong: StringResource
    get() = when (this) {
        RelationKind.LOVE -> Res.string.together_since_long
        RelationKind.FRIENDS -> Res.string.friends_since_long
        RelationKind.FAMILY -> Res.string.family_since_long
    }

/** „Before that, friends since %1$s“ für die frühere Phase einer Beziehung */
val RelationKind.beforeLong: StringResource
    get() = when (this) {
        RelationKind.LOVE -> Res.string.before_together_long
        RelationKind.FRIENDS -> Res.string.before_friends_long
        RelationKind.FAMILY -> Res.string.before_family_long
    }

/** Symbol zwischen den Namen: Herz, Menschen oder Haus (wie im Widget) */
val RelationKind.icon: ImageVector
    get() = when (this) {
        RelationKind.LOVE -> Icons.Rounded.Favorite
        RelationKind.FRIENDS -> Icons.Rounded.People
        RelationKind.FAMILY -> Icons.Rounded.Home
    }
