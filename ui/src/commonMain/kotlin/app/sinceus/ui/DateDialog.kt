package app.sinceus.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.sinceus.data.ofUtcMillis
import app.sinceus.data.plusDays
import app.sinceus.data.toUtcMillis
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.save
import app.sinceus.ui.res.together_since_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Datumsauswahl, auf jeder Plattform gleich. Der DatePicker rechnet in UTC-Millisekunden.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    current: LocalDate,
    onDismiss: () -> Unit,
    title: StringResource = Res.string.together_since_title,
    /** Nur Tage nach diesem wählbar, null = alle */
    after: LocalDate? = null,
    onSave: (LocalDate) -> Unit,
) {
    // Der DatePicker rechnet in UTC-Millisekunden
    val minYear = after?.year ?: Int.MIN_VALUE
    val firstAllowed = after?.plusDays(1)?.toUtcMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = current.toUtcMillis(),
        selectableDates = if (firstAllowed == null) {
            DatePickerDefaults.AllDates
        } else {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= firstAllowed
                override fun isSelectableYear(year: Int) = year >= minYear
            }
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onSave(LocalDate.ofUtcMillis(it))
                }
            }) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    ) {
        DatePicker(state = state, title = { Text(stringResource(title), Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}
