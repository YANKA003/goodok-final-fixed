package com.goodok.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import ru.rustore.sdk.pushclient.RuStorePushService
import ru.rustore.sdk.pushclient.messaging.model.RemoteMessage
import com.goodok.app.R
import com.goodok.app.ui.MainActivity

/**
 * RuStore Push Service for receiving push notifications on devices without Google Play Services.
 *
 * This service handles:
 * - New messages
 * - Incoming calls
 * - Channel updates
 * - System notifications
 */
class RuStorePushService : RuStorePushService() {

    companion object {
        private const val TAG = "RuStorePushService"
        private const val CHANNEL_ID_MESSAGES = "messages_channel"
        private const val CHANNEL_ID_CALLS = "calls_channel"
        private const val CHANNEL_ID_GENERAL = "general_channel"
    }

    override fun onNewToken(token: String) {
        Log.d(TAG, "New RuStore push token received: ${token.take(20)}...")

        // Save token to SharedPreferences
        val prefs = getSharedPreferences("goodok_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("rustore_push_token", token).apply()

        // Send token to server if user is logged in
        sendTokenToServer(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Log.d(TAG, "Received RuStore push message: ${message.messageId}")

        // Extract data from message
        val data = message.data
        val title = data["title"] ?: data["notification_title"] ?: getString(R.string.app_name)
        val body = data["body"] ?: data["notification_body"] ?: ""
        val type = data["type"] ?: "message"
        val senderId = data["senderId"] ?: data["sender_id"] ?: ""
        val chatId = data["chatId"] ?: data["chat_id"] ?: ""

        Log.d(TAG, "Push data: type=$type, title=$title, body=$body")

        // Handle different notification types
        when (type) {
            "message" -> showMessageNotification(title, body, senderId, chatId)
            "call" -> showCallNotification(title, body, senderId)
            "channel" -> showChannelNotification(title, body)
            else -> showGeneralNotification(title, body)
        }
    }

    override fun onDeletedMessages() {
        Log.d(TAG, "Some messages were deleted")
    }

    override fun onError(errors: List<Throwable>) {
        Log.e(TAG, "RuStore push errors: ${errors.map { it.message }}")
    }

    private fun sendTokenToServer(token: String) {
        // TODO: Send token to your backend server
        // This allows you to send targeted push notifications
        val prefs = getSharedPreferences("goodok_prefs", Context.MODE_PRIVATE)
        val userId = prefs.getString("user_id", null)

        if (userId != null) {
            Log.d(TAG, "Token will be sent to server for user: $userId")
            // Example: Save to Firebase Realtime Database
            // FirebaseDatabase.getInstance().reference
            //     .child("users").child(userId).child("rustoreToken")
            //     .setValue(token)
        }
    }

    private fun showMessageNotification(title: String, body: String, senderId: String, chatId: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_chat", true)
            putExtra("userId", senderId)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, (System.currentTimeMillis() % 10000).toInt(),
            intent, PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        createNotificationChannel(CHANNEL_ID_MESSAGES, "Messages", "New message notifications")

        val notification = NotificationCompat.Builder(this, CHANNEL_ID_MESSAGES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(getNotificationId(), notification)
    }

    private fun showCallNotification(title: String, body: String, senderId: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_call", true)
            putExtra("callerId", senderId)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, (System.currentTimeMillis() % 10000).toInt(),
            intent, PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        createNotificationChannel(CHANNEL_ID_CALLS, "Calls", "Incoming call notifications")

        val notification = NotificationCompat.Builder(this, CHANNEL_ID_CALLS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(getNotificationId(), notification)
    }

    private fun showChannelNotification(title: String, body: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open_channels", true)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, (System.currentTimeMillis() % 10000).toInt(),
            intent, PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        createNotificationChannel(CHANNEL_ID_GENERAL, "General", "General notifications")

        val notification = NotificationCompat.Builder(this, CHANNEL_ID_GENERAL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(getNotificationId(), notification)
    }

    private fun showGeneralNotification(title: String, body: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        createNotificationChannel(CHANNEL_ID_GENERAL, "General", "General notifications")

        val notification = NotificationCompat.Builder(this, CHANNEL_ID_GENERAL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(getNotificationId(), notification)
    }

    private fun createNotificationChannel(channelId: String, name: String, description: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, name, NotificationManager.IMPORTANCE_HIGH).apply {
                this.description = description
                enableVibration(true)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun getNotificationId(): Int {
        return (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    }
}
