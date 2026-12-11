package uz.yagonaxabar.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.yagonaxabar.app.model.IncomingMessage
import uz.yagonaxabar.app.service.UnifiedNotificationListener
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun UnifiedInboxScreen() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        UnifiedNotificationListener.loadSaved(context)
    }
    val messages by UnifiedNotificationListener.messages.collectAsState()
    var selectedFilter by remember { mutableStateOf("Barchasi") }
    var replyTarget by remember { mutableStateOf<IncomingMessage?>(null) }
    val hasPermission = remember(messages) { isNotificationServiceEnabled(context) }

    val filters = listOf("Barchasi", "Telegram", "Instagram", "WhatsApp", "Messenger", "TikTok")
    val filtered = if (selectedFilter == "Barchasi") {
        messages
    } else {
        messages.filter { it.appLabel.contains(selectedFilter, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
            .padding(12.dp)
    ) {
        if (!hasPermission) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2218)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFFFFB74D))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Bildirishnomalarga ruxsat kerak",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Telefondagi Telegram, Instagram va boshqa ilovalardan kelgan xabarlarni bitta lentada ko'rish uchun ruxsat bering.",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }) {
                        Text("Ruxsat berish")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kelgan xabarlar (${filtered.size})",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (messages.isNotEmpty()) {
                IconButton(onClick = { UnifiedNotificationListener.clearAll(context) }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Tozalash", tint = Color.LightGray)
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            items(filters) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Hozircha yangi xabarlar yo'q.\nKelgan xabarlar shu yerda ko'rinadi.",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { msg ->
                    MessageCard(
                        message = msg,
                        onReplyClick = { replyTarget = msg }
                    )
                }
            }
        }
    }

    replyTarget?.let { target ->
        QuickReplyDialog(
            message = target,
            onDismiss = { replyTarget = null },
            onSend = { text ->
                UnifiedNotificationListener.sendQuickReply(context, target, text)
                replyTarget = null
            }
        )
    }
}

@Composable
private fun MessageCard(
    message: IncomingMessage,
    onReplyClick: () -> Unit
) {
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1D24)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(message.appLabel, fontSize = 11.sp) }
                )
                Text(timeText, color = Color.Gray, fontSize = 12.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(message.sender, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.height(2.dp))
            Text(message.text, color = Color(0xFFD0D5DD), fontSize = 14.sp)
            if (message.replyAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onReplyClick) {
                        Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Javob yozish")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickReplyDialog(
    message: IncomingMessage,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var replyText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${message.sender} (${message.appLabel})") },
        text = {
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                label = { Text("Javob matni") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (replyText.isNotBlank()) onSend(replyText.trim()) }) {
                Text("Yuborish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish")
            }
        }
    )
}

private fun isNotificationServiceEnabled(context: Context): Boolean {
    val pkgName = context.packageName
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    val names = flat.split(":")
    for (name in names) {
        val cn = ComponentName.unflattenFromString(name)
        if (cn != null && cn.packageName == pkgName) return true
    }
    return false
}
