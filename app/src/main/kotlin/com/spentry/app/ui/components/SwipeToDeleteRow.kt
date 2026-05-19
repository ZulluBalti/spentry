package com.spentry.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Swipe-from-end gesture wrapper. The card-shaped reveal under the row uses
 * errorContainer so it sits naturally inside the app's tinted-surface language.
 * Requires ~40% drag to trigger so accidental brushes don't fire.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDeleteRow(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 16,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        },
        positionalThreshold = { distance -> distance * 0.4f },
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(cornerRadius.dp),
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) { content() }
}

/**
 * State holder that pairs a [SnackbarHostState] with an ephemeral "pending"
 * set. Use [pending] to filter your list, and [request] from a swipe handler.
 * If the user taps Undo, [onCommit] is not called; otherwise it runs after
 * the snackbar dismisses, performing the real deletion.
 */
@Stable
class PendingDeleteState internal constructor(
    private val snackHost: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    private var _pending by mutableStateOf(emptySet<Long>())
    val pending: Set<Long> get() = _pending

    fun request(id: Long, message: String, onCommit: () -> Unit) {
        _pending = _pending + id
        scope.launch {
            val result = snackHost.showSnackbar(
                message = message,
                actionLabel = "Undo",
                withDismissAction = true,
            )
            if (result == SnackbarResult.ActionPerformed) {
                _pending = _pending - id
            } else {
                onCommit()
                _pending = _pending - id
            }
        }
    }
}

@Composable
fun rememberPendingDelete(snackHost: SnackbarHostState): PendingDeleteState {
    val scope = rememberCoroutineScope()
    return remember(snackHost) { PendingDeleteState(snackHost, scope) }
}
