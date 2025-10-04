package com.example.cw4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cw4.ui.theme.Cw4Theme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Cw4Theme {
                MessageApp()
            }
        }
    }
}

data class Message(val id: String, val text: String)

sealed class Feedback {
    object Added : Feedback()
    object Deleted : Feedback()
}

sealed class MessageEvent {
    data class AddMessage(val text: String) : MessageEvent()
    data class DeleteMessage(val id: String) : MessageEvent()
    object ToggleComposer : MessageEvent()
    object ClearFeedback : MessageEvent()
}

data class MessageUiState(
    val messages: List<Message> = emptyList(),
    val isComposerVisible: Boolean = false,
    val feedback: Feedback? = null
)

class MessageViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MessageUiState())
    val uiState: StateFlow<MessageUiState> = _uiState.asStateFlow()

    fun handleEvent(event: MessageEvent) = when (event) {
        is MessageEvent.AddMessage -> {
            if (event.text.isNotBlank()) {
                _uiState.update { state ->
                    state.copy(
                        messages = listOf(Message(UUID.randomUUID().toString(), event.text)) + state.messages,
                        feedback = Feedback.Added
                    )
                }
            }
            Unit
        }
        is MessageEvent.DeleteMessage -> _uiState.update { state ->
            state.copy(
                messages = state.messages.filter { it.id != event.id },
                feedback = Feedback.Deleted
            )
        }
        MessageEvent.ToggleComposer -> _uiState.update {
            it.copy(isComposerVisible = !it.isComposerVisible)
        }
        MessageEvent.ClearFeedback -> _uiState.update {
            it.copy(feedback = null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageApp(viewModel: MessageViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val clearFeedback = { viewModel.handleEvent(MessageEvent.ClearFeedback) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Message App") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                viewModel.handleEvent(MessageEvent.ToggleComposer)
                clearFeedback()
            }) {
                Icon(Icons.Default.Add, contentDescription = "Toggle composer")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            uiState.feedback?.let {
                Text(
                    text = if (it is Feedback.Added) "Message added" else "Message deleted",
                    color = Color.Green,
                    modifier = Modifier
                        .padding(8.dp)
                        .align(Alignment.CenterHorizontally)
                )
            }

            MessagesList(
                messages = uiState.messages,
                onDelete = { id ->
                    viewModel.handleEvent(MessageEvent.DeleteMessage(id))
                },
                onScroll = clearFeedback,
                modifier = Modifier.weight(1f)
            )

            if (uiState.isComposerVisible) {
                MessageComposer(
                    onAddMessage = { text ->
                        viewModel.handleEvent(MessageEvent.AddMessage(text))
                    },
                    onTextChange = clearFeedback,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@Composable
fun MessageComposer(
    onAddMessage: (String) -> Unit,
    onTextChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    var messageText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Card(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            TextField(
                value = messageText,
                onValueChange = {
                    messageText = it
                    onTextChange()
                },
                label = { Text("Enter message") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (messageText.isNotBlank()) {
                        onAddMessage(messageText)
                        messageText = ""
                        focusManager.clearFocus()
                    }
                })
            )
            Button(
                onClick = {
                    if (messageText.isNotBlank()) {
                        onAddMessage(messageText)
                        messageText = ""
                        focusManager.clearFocus()
                    }
                },
                enabled = messageText.isNotBlank(),
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp)
            ) {
                Text("Add")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessagesList(
    messages: List<Message>,
    onDelete: (String) -> Unit,
    onScroll: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier) {
        items(messages, key = { it.id }) { message ->
            MessageItem(
                message = message,
                onDelete = onDelete,
                modifier = Modifier
                    .padding(8.dp)
                    .animateItem()
            )
        }
    }
}

@Composable
fun MessageItem(
    message: Message,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onDelete(message.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete message")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    Cw4Theme {
        MessageApp()
    }
}