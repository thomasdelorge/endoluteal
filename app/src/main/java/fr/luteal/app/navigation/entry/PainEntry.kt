package fr.luteal.app.navigation.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import fr.luteal.app.R
import fr.luteal.core.data.repository.JournalEventRepository
import fr.luteal.core.designsystem.component.PainScale
import fr.luteal.core.designsystem.component.bodymap.BodyMap
import fr.luteal.core.designsystem.theme.LutealSpacing
import fr.luteal.core.model.EventPayload
import fr.luteal.core.model.JournalEvent
import fr.luteal.core.model.JournalEventType
import fr.luteal.core.model.PainMark
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

/** Marks placed on the body map, without the single mark that stores the slider value. */
internal fun List<PainMark>.placed(): List<PainMark> = filter { it.zone != PainMark.UNLOCALISED_ZONE }

/** Pain is either placed on the body map or, failing that, one unlocalised slider value. */
internal fun marksWith(intensity: Int?, placed: List<PainMark>): List<PainMark> {
    if (intensity == null || placed.isNotEmpty()) return placed
    return listOf(PainMark(UUID.randomUUID().toString(), PainMark.UNLOCALISED_ZONE, intensity, emptyList()))
}

@Composable
internal fun PainEntry(
    title: String,
    intensity: Int?,
    onIntensityChange: (Int?) -> Unit,
    placed: List<PainMark>,
    onPlacedChange: (List<PainMark>) -> Unit
) {
    var showMap by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(LutealSpacing.xs)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (placed.isEmpty()) {
            PainScale(value = intensity, onValueChange = onIntensityChange)
        } else {
            // The slider would silently lose against the placed marks: show their maximum instead.
            Text(stringResource(R.string.intake_pain_placed_max, placed.maxOf { it.intensity }))
        }
        TextButton(onClick = { showMap = !showMap }) {
            Text(stringResource(if (showMap) R.string.intake_body_map_hide else R.string.intake_body_map))
        }
        if (showMap) {
            BodyMap(marks = placed, onMarksChange = onPlacedChange)
        }
    }
}

/** Creates or updates the single pain check attached to [linkedEventId]. */
internal suspend fun JournalEventRepository.savePainCheck(
    linkedEventId: String,
    marks: List<PainMark>,
    now: Instant
) {
    val existing = getLinkedPainCheck(linkedEventId)
    upsert(
        JournalEvent(
            id = existing?.id ?: UUID.randomUUID().toString(),
            type = JournalEventType.PAIN_CHECK,
            startAt = existing?.startAt ?: now,
            endAt = null,
            zoneId = ZoneId.systemDefault().id,
            notes = "",
            linkedEventId = linkedEventId,
            payload = EventPayload.PainCheck,
            marks = marks,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
    )
}
