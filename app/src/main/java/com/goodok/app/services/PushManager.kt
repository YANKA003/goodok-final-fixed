package com.goodok.app.services

import android.content.Context
import android.util.Log
import com.goodok.app.BuildConfig
import com.google.firebase.ktx.Firebase
import com.google.firebase.messaging.ktx.messaging
import com.google.firebase.ktx.initialize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.rustore.sdk.pushclient.RuStorePushClient

/**
 * Unified Push Manager that handles both Firebase Cloud Messaging and RuStore Push.
 *
 * This manager automatically selects the appropriate push service:
 * - Uses Firebase FCM on devices with Google Play Services
 * - Uses RuStore Push on devices without Google Play (e.g., Huawei, Russian devices)
 *
 * Setup:
 * 1. Firebase Console - create project and get google-services.json
 * 2. RuStore Developer Console - create project and get project ID
 * 3. Add google-services.json to app/
 * 4. RUSTORE_PROJECT_ID is configured in build.gradle
 */
class PushManager(private val context: Context) {

    companion object {
        private const val TAG = "PushManager"
        private const val PREFS_NAME = "goodok_prefs"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_RUSTORE_TOKEN = "rustore_push_token"

        // RuStore Project ID from build.gradle (BuildConfig)
        private val RUSTORE_PROJECT_ID: String = BuildConfig.RUSTORE_PROJECT_ID

        @Volatile
        private var instance: PushManager? = null

        fun getInstance(context: Context): PushManager {
            return instance ?: synchronized(this) {
                instance ?: PushManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(Dispatchers.IO)

    /**
     * Initialize push services based on device capabilities.
     * Call this in your Application class onCreate()
     */
    fun initialize() {
        Log.d(TAG, "Initializing Push Manager...")
        Log.d(TAG, "RuStore Project ID: ${RUSTORE_PROJECT_ID.take(20)}...")

        // Initialize RuStore Push
        initRuStorePush()

        // Initialize Firebase FCM (if available)
        initFirebasePush()
    }

    private fun initRuStorePush() {
        try {
            Log.d(TAG, "Initializing RuStore Push SDK...")

            // Initialize RuStore Push Client
            RuStorePushClient.init(
                context = context,
                projectId = RUSTORE_PROJECT_ID,
                // Internal prefix for preferences (optional)
                internalPrefix = "goodok_"
            )

            // Get current token
            RuStorePushClient.getToken()
                .addOnSuccessListener { token ->
                    if (token != null) {
                        Log.d(TAG, "RuStore token received: ${token.take(20)}...")
                        saveRuStoreToken(token)
                    } else {
                        Log.d(TAG, "RuStore token is null, requesting new token...")
                    }
                }
                .addOnFailureListener { error ->
                    Log.e(TAG, "Failed to get RuStore token: ${error.message}")
                }

            Log.d(TAG, "RuStore Push SDK initialized successfully")

        } catch (e: Exception) {
            Log.e(TAG, "Error initializing RuStore Push: ${e.message}", e)
        }
    }

    private fun initFirebasePush() {
        try {
            // Check if Firebase is available
            try {
                Firebase.initialize(context)
            } catch (e: Exception) {
                Log.w(TAG, "Firebase not available on this device: ${e.message}")
                return
            }

            Log.d(TAG, "Initializing Firebase Cloud Messaging...")

            // Get FCM token
            Firebase.messaging.token.addOnSuccessListener { token ->
                Log.d(TAG, "FCM token received: ${token.take(20)}...")
                saveFcmToken(token)
            }.addOnFailureListener { error ->
                Log.e(TAG, "Failed to get FCM token: ${error.message}")
            }

            // Subscribe to general topic
            Firebase.messaging.subscribeToTopic("all")
                .addOnSuccessListener {
                    Log.d(TAG, "Subscribed to FCM topic: all")
                }
                .addOnFailureListener { error ->
                    Log.e(TAG, "Failed to subscribe to FCM topic: ${error.message}")
                }

            Log.d(TAG, "Firebase Cloud Messaging initialized successfully")

        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Firebase Push: ${e.message}", e)
        }
    }

    /**
     * Subscribe to a specific topic for push notifications.
     * Works with both FCM and RuStore (if supported).
     */
    fun subscribeToTopic(topic: String) {
        // Subscribe via FCM
        try {
            Firebase.messaging.subscribeToTopic(topic)
                .addOnSuccessListener {
                    Log.d(TAG, "Subscribed to FCM topic: $topic")
                }
        } catch (e: Exception) {
            Log.e(TAG, "FCM topic subscription failed: ${e.message}")
        }

        // Note: RuStore Push doesn't support topic subscriptions the same way
        // You would need to handle this on your backend server
    }

    /**
     * Unsubscribe from a topic.
     */
    fun unsubscribeFromTopic(topic: String) {
        try {
            Firebase.messaging.unsubscribeFromTopic(topic)
                .addOnSuccessListener {
                    Log.d(TAG, "Unsubscribed from FCM topic: $topic")
                }
        } catch (e: Exception) {
            Log.e(TAG, "FCM topic unsubscription failed: ${e.message}")
        }
    }

    /**
     * Get the current push token (FCM or RuStore).
     * Returns FCM token if available, otherwise RuStore token.
     */
    fun getCurrentToken(): String? {
        val fcmToken = prefs.getString(KEY_FCM_TOKEN, null)
        val rustoreToken = prefs.getString(KEY_RUSTORE_TOKEN, null)

        return fcmToken ?: rustoreToken
    }

    /**
     * Get both tokens (useful for backend registration).
     */
    fun getAllTokens(): Map<String, String?> {
        return mapOf(
            "fcm" to prefs.getString(KEY_FCM_TOKEN, null),
            "rustore" to prefs.getString(KEY_RUSTORE_TOKEN, null)
        )
    }

    private fun saveFcmToken(token: String) {
        prefs.edit().putString(KEY_FCM_TOKEN, token).apply()

        // Send to backend if user is logged in
        sendTokenToBackend("fcm", token)
    }

    private fun saveRuStoreToken(token: String) {
        prefs.edit().putString(KEY_RUSTORE_TOKEN, token).apply()

        // Send to backend if user is logged in
        sendTokenToBackend("rustore", token)
    }

    private fun sendTokenToBackend(tokenType: String, token: String) {
        scope.launch {
            try {
                // TODO: Send token to your backend server
                // Example with Firebase Realtime Database:
                //
                // val userId = getCurrentUserId()
                // if (userId != null) {
                //     val db = FirebaseDatabase.getInstance().reference
                //     db.child("users").child(userId).child("pushTokens").child(tokenType).setValue(token)
                // }

                Log.d(TAG, "Token ($tokenType) ready to be sent to backend")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send token to backend: ${e.message}")
            }
        }
    }

    /**
     * Delete all push tokens (for logout).
     */
    fun deleteTokens() {
        prefs.edit()
            .remove(KEY_FCM_TOKEN)
            .remove(KEY_RUSTORE_TOKEN)
            .apply()

        // Delete FCM token
        try {
            Firebase.messaging.deleteToken()
                .addOnSuccessListener {
                    Log.d(TAG, "FCM token deleted")
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete FCM token: ${e.message}")
        }

        // Delete RuStore token
        try {
            RuStorePushClient.deleteToken()
                .addOnSuccessListener {
                    Log.d(TAG, "RuStore token deleted")
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete RuStore token: ${e.message}")
        }
    }
}
