package io.github.mobdev

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.mobdev.data.ChatMessage
import io.github.mobdev.data.Repository
import ru.mobraz.lab3.ui.theme.MobdevTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MobdevTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MessagesScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun MessagesScreen(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var channel by remember { mutableStateOf("general") }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("GET /channel/{name}?limit=20&lastKnownId=0&reverse=false") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun fetchMessages(loadMore: Boolean) {
        if (channel.isBlank() || isLoading) return

        scope.launch {
            isLoading = true
            errorText = null
            try {
                val lastKnownId = if (loadMore) messages.lastOrNull()?.id ?: 0L else 0L
                statusText = "GET /channel/${channel.trim()}?limit=20&lastKnownId=$lastKnownId&reverse=false"
                val loaded = Repository.messages(
                    channel = channel.trim(),
                    lastKnownId = lastKnownId,
                    reverse = false
                )
                messages = if (loadMore) {
                    (messages + loaded).distinctBy { it.id }
                } else {
                    loaded
                }
            } catch (throwable: Throwable) {
                errorText = throwable.message ?: throwable::class.simpleName ?: "Unknown error"
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = "Messages", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = channel,
                    onValueChange = { channel = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = "Channel") },
                    singleLine = true
                )
                Button(
                    onClick = { fetchMessages(loadMore = false) },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Load messages")
                }
                Text(text = statusText)
                errorText?.let { Text(text = it) }
                if (isLoading) {
                    CircularProgressIndicator()
                }
            }
        },
        bottomBar = {
            Button(
                onClick = { fetchMessages(loadMore = true) },
                enabled = messages.isNotEmpty() && !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(text = "Load more")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                Column {
                    Text(text = "#${message.id} ${message.from.orEmpty()} -> ${message.to.orEmpty()}")
                    Text(text = message.text.ifBlank { "<empty>" })
                }
                HorizontalDivider()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MobdevTheme {
        MessagesScreen()
    }
}