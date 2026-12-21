package app.sinceus.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector
import app.sinceus.data.Travel
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.travel_bike
import app.sinceus.ui.res.travel_boat
import app.sinceus.ui.res.travel_bus
import app.sinceus.ui.res.travel_car
import app.sinceus.ui.res.travel_luggage
import app.sinceus.ui.res.travel_motorcycle
import app.sinceus.ui.res.travel_plane
import app.sinceus.ui.res.travel_train
import org.jetbrains.compose.resources.StringResource

/** Name des Verkehrsmittels für die Auswahl, z. B. „Zug“ */
val Travel.title: StringResource
    get() = when (this) {
        Travel.PLANE -> Res.string.travel_plane
        Travel.TRAIN -> Res.string.travel_train
        Travel.CAR -> Res.string.travel_car
        Travel.BUS -> Res.string.travel_bus
        Travel.MOTORCYCLE -> Res.string.travel_motorcycle
        Travel.BIKE -> Res.string.travel_bike
        Travel.BOAT -> Res.string.travel_boat
        Travel.LUGGAGE -> Res.string.travel_luggage
    }

/** Symbol der Fernbeziehung auf der Startseite und in den Einstellungen */
val Travel.icon: ImageVector
    get() = when (this) {
        Travel.PLANE -> Icons.Rounded.Flight
        Travel.TRAIN -> Icons.Rounded.Train
        Travel.CAR -> Icons.Rounded.DirectionsCar
        Travel.BUS -> Icons.Rounded.DirectionsBus
        Travel.MOTORCYCLE -> Icons.Rounded.TwoWheeler
        Travel.BIKE -> Icons.Rounded.PedalBike
        Travel.BOAT -> Icons.Rounded.DirectionsBoat
        Travel.LUGGAGE -> Icons.Rounded.Luggage
    }
