package binary.seals.amc26.ui.passed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import binary.seals.amc26.model.Event

@Composable
fun PassedScreen(
    state: PassedUiState,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.events.isEmpty() -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No passed events yet")
        }
        else -> LazyColumn(modifier.fillMaxSize()) {
            items(state.events, key = { it.id }) { event ->
                EventRow(event)
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun EventRow(event: Event) {
    ListItem(
        headlineContent = { Text(event.title) },
        supportingContent = { Text(event.description) },
        overlineContent = { Text(event.address) },
    )
}
