package com.rork.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.OrderChatMessage
import com.rork.app.model.Role
import com.rork.app.ui.theme.Brand

/**
 * Per-order chat between the sender and the assigned courier.
 * @param readOnly when true the input bar is hidden (used in the archive view).
 */
@Composable
fun OrderChatScreen(
    vm: AppViewModel,
    orderId: String,
    title: String,
    readOnly: Boolean = false,
) {
    val t = LocalTranslator.current
    val chat by vm.orderChat.collectAsStateSafe()
    val user by vm.currentUser.collectAsStateSafe()
    val thread = chat.filter { it.orderId == orderId }.sortedBy { it.timestamp }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(thread.size) {
        if (thread.isNotEmpty()) listState.animateScrollToItem(thread.size - 1)
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(t["write_message"], style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (thread.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                        Text(t["no_orders"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
                    }
                }
            }
            items(thread, key = { it.id }) { msg ->
                val mine = msg.fromUserId == user?.id
                ChatBubble(msg, mine)
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        if (!readOnly) {
            Row(
                Modifier.fillMaxWidth().background(Brand.Surface).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(t["write_message"]) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true,
                    maxLines = 1,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Brand.SurfaceElevated, unfocusedContainerColor = Brand.SurfaceElevated,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
                Spacer(Modifier.size(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brand.Navy)
                            .clickable {
                                if (input.isNotBlank()) {
                                    vm.sendOrderChatMessage(input, orderId)
                                    input = ""
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, t["send"], tint = Brand.Amber, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brand.Success)
                            .clickable { focusManager.clearFocus() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, t["done"], tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: OrderChatMessage, mine: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Box(
            Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp, topEnd = 18.dp,
                        bottomStart = if (mine) 18.dp else 4.dp, bottomEnd = if (mine) 4.dp else 18.dp,
                    ),
                )
                .background(if (mine) Brand.Navy else Brand.Surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column {
                if (!mine) {
                    Text(
                        if (msg.fromRole == Role.COURIER) "🚗" else "👤",
                        style = MaterialTheme.typography.labelSmall,
                        color = Brand.InkMuted,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = if (mine) Color.White else Brand.Ink)
            }
        }
    }
}
