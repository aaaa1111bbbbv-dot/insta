package uz.yagonaxabar.app.service

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import uz.yagonaxabar.app.model.IncomingMessage
import uz.yagonaxabar.app.model.ReplyAction

class UnifiedNotificationListener : NotificationListenerService() {

    companion object {
        private val SUPPORTED_PACKAGES = mapOf(
            "org.telegram.messenger" to "Telegram",
            "org.telegram.messenger.web" to "Telegram",
            "org.thunderdog.challegram" to "Telegram X",
            "com.instagram.android" to "Instagram",
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WhatsApp Business",
            "com.facebook.orca" to "Messenger",
            "com.zhiliaoapp.musically" to "TikTok",
            "com.ss.android.ugc.trill" to "TikTok"
        )

        private val _messages = MutableStateFlow<List<IncomingMessage>>(emptyList())
        val messages: StateFlow<List<IncomingMessage>> = _messages.asStateFlow()

        fun loadSaved(context: Context) {
            if (_messages.value.isNotEmpty()) return
            val raw = context.getSharedPreferences("yagona_inbox", Context.MODE_PRIVATE)
                .getString("msgs_json", null) ?: return
            try {
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    IncomingMessage(
                        id = o.getString("id"),
                        packageName = o.getString("packageName"),
                        appLabel = o.getString("appLabel"),
                        sender = o.getString("sender"),
                        text = o.getString("text"),
                        timestamp = o.getLong("timestamp"),
                        replyAction = null
                    )
                }
                _messages.value = list
            } catch (_: Exception) {}
        }

        private fun persist(context: Context, list: List<IncomingMessage>) {
            val arr = JSONArray()
            list.take(100).forEach { m ->
                arr.put(JSONObject().apply {
                    put("id", m.id)
                    put("packageName", m.packageName)
                    put("appLabel", m.appLabel)
                    put("sender", m.sender)
                    put("text", m.text)
                    put("timestamp", m.timestamp)
                })
            }
            context.getSharedPreferences("yagona_inbox", Context.MODE_PRIVATE).edit()
                .putString("msgs_json", arr.toString())
                .apply()
        }

        fun clearAll(context: Context) {
            _messages.value = emptyList()
            context.getSharedPreferences("yagona_inbox", Context.MODE_PRIVATE).edit()
                .remove("msgs_json")
                .apply()
        }

        fun sendQuickReply(context: Context, message: IncomingMessage, replyText: String): Boolean {
            val action = message.replyAction ?: return false
            return try {
                val intent = Intent()
                val bundle = Bundle()
                bundle.putCharSequence(action.remoteInput.resultKey, replyText)
                RemoteInput.addResultsToIntent(arrayOf(action.remoteInput), intent, bundle)
                action.pendingIntent.send(context, 0, intent)
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        loadSaved(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        val appLabel = SUPPORTED_PACKAGES[pkg] ?: return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        if (title.isEmpty() || text.isEmpty()) return

        val replyAction = extractReplyAction(notification)
        val item = IncomingMessage(
            id = "${sbn.key}_${sbn.postTime}",
            packageName = pkg,
            appLabel = appLabel,
            sender = title,
            text = text,
            timestamp = sbn.postTime,
            replyAction = replyAction
        )

        _messages.update { current ->
            val updated = (listOf(item) + current).distinctBy { it.id }.take(100)
            persist(applicationContext, updated)
            updated
        }
    }

    private fun extractReplyAction(notification: Notification): ReplyAction? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            for (ri in remoteInputs) {
                if (ri.allowFreeFormInput) {
                    return ReplyAction(action.actionIntent, ri)
                }
            }
        }
        return null
    }
}
