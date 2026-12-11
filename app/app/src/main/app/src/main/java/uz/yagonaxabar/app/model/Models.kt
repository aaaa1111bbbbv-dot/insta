package uz.yagonaxabar.app.model

import android.app.PendingIntent
import android.app.RemoteInput

data class AccountProfile(
    val id: String,
    val title: String,
    val platform: String,
    val url: String,
    val desktopMode: Boolean = false
)

data class IncomingMessage(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val sender: String,
    val text: String,
    val timestamp: Long,
    val replyAction: ReplyAction? = null
)

data class ReplyAction(
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput
)
