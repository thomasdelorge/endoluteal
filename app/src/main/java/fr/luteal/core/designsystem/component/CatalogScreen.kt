package fr.luteal.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fr.luteal.core.designsystem.theme.LutealSpacing

/** Frame of a settings page; [onAdd] turns it into a catalogue list with a « + » in the header. */
@Composable
fun CatalogScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    addText: String = "",
    onAdd: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = LutealSpacing.md)
            .padding(top = LutealSpacing.md)
    ) {
        ScreenTopBar(title = title, onBack = onBack) {
            if (onAdd != null) {
                IconButton(onClick = onAdd) {
                    Icon(Icons.Rounded.Add, contentDescription = addText)
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = LutealSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(LutealSpacing.sm),
            content = content
        )
    }
}
