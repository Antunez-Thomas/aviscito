package com.example.aviscito.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.aviscito.theme.focusOutline
import compose.icons.FeatherIcons
import compose.icons.feathericons.Check

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MedicationCard(
    name: String,
    time: String,
    featured: Boolean = false,
    modifier: Modifier = Modifier,
    onTake: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = if (featured) MaterialTheme.shapes.large else MaterialTheme.shapes.medium,
        color = if (featured) colors.primaryContainer else colors.surfaceContainerLowest,
        border = if (featured) null else BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(if (featured) 20.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (featured) {
                Text("Next pending dose", Modifier.semantics { heading() }, color = colors.primary,
                    style = MaterialTheme.typography.labelLarge)
            }
            Text(time, style = if (featured) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge)
            Text(name, style = MaterialTheme.typography.titleLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Pending", color = colors.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
                Button(
                    onClick = onTake,
                    modifier = Modifier.focusOutline().semantics { contentDescription = "Take $name at $time" },
                    shape = MaterialTheme.shapes.small,
                ) {
                    Icon(FeatherIcons.Check, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Take")
                }
            }
        }
    }
}
