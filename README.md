# GoodOK Messenger

A modern Android messenger application with real-time messaging, multiple design themes, and premium features.

## Features

- **Real-time messaging** via Firebase Realtime Database
- **4 design themes**: Classic, Modern, Neon, Childish
- **Dynamic app icons** based on selected theme
- **10 languages support**: English (US/UK), French, Spanish, Portuguese, Chinese, Belarusian, Ukrainian, Russian, German
- **Premium subscriptions** via Google Play Billing
- **Channels** - create and subscribe to channels
- **Contacts sync** - find friends from your contacts
- **Call history**
- **Dual Push Notifications**: Firebase FCM + RuStore Push

## Push Notifications

GoodOK supports push notifications on all devices:

- **Firebase Cloud Messaging (FCM)** - For devices with Google Play Services
- **RuStore Push** - For devices without Google Play (Huawei, Russian devices, etc.)

The app automatically detects the device capabilities and uses the appropriate push service.

## Tech Stack

- Kotlin
- Firebase (Auth, Realtime Database, Cloud Messaging)
- RuStore Push SDK
- Room Database
- Google Play Billing 6.x
- Material Design Components
- ViewBinding
- Coroutines & Flow
- MVVM Architecture

## Build Requirements

- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Android SDK 34
- Gradle 8.x

## Setup

### 1. Firebase Setup

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project or use existing one
3. Enable **Authentication** (Email/Password)
4. Enable **Realtime Database**
5. Download `google-services.json` from Project Settings
6. Place it in `app/google-services.json`

### 2. RuStore Push Setup

1. Go to [RuStore Developer Console](https://console.rustore.ru/)
2. Create a new project or select existing
3. Navigate to **Push-уведомления** section
4. Copy your **Project ID** (looks like: `a1b2c3d4e5f6g7h8`)
5. Update `PushManager.kt`:

```kotlin
const val RUSTORE_PROJECT_ID = "your_actual_project_id_here"
```

**Or use BuildConfig (recommended for security):**

Add to `app/build.gradle`:
```gradle
android {
    defaultConfig {
        buildConfigField "String", "RUSTORE_PROJECT_ID", "\"your_project_id\""
    }
}
```

Then use in code:
```kotlin
const val RUSTORE_PROJECT_ID = BuildConfig.RUSTORE_PROJECT_ID
```

### 3. Build the Project

```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease
```

### 4. GitHub Actions CI/CD

Add secrets to your GitHub repository:

1. **GOOGLE_SERVICES_JSON**:
   ```bash
   base64 -i google-services.json | pbcopy
   ```
   Go to Repository → Settings → Secrets → Actions → Add secret

2. **RUSTORE_PROJECT_ID** (optional):
   Add your RuStore project ID as a secret

## Sending Push Notifications

### Firebase Cloud Messaging

From your backend server:

```javascript
// Node.js example with firebase-admin
const admin = require('firebase-admin');
admin.initializeApp();

const message = {
  token: 'user_fcm_token',
  notification: {
    title: 'New Message',
    body: 'You have a new message from John'
  },
  data: {
    type: 'message',
    senderId: 'user123',
    chatId: 'chat456'
  }
};

admin.messaging().send(message);
```

### RuStore Push

From your backend server:

```bash
curl -X POST "https://push.rustore.ru/api/v1/projects/{projectId}/messages:send" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "message": {
      "token": "user_rustore_token",
      "notification": {
        "title": "New Message",
        "body": "You have a new message"
      },
      "data": {
        "type": "message",
        "senderId": "user123"
      }
    }
  }'
```

## Premium Plans

### BASIC ($2/month or $6 forever)
- No ads
- Larger file uploads
- Priority support

### GOODPLAN ($5/month or $15 forever)
- All BASIC features
- Call recording
- Auto-translate messages
- VPN detection for calls

## Project Structure

```
app/src/main/java/com/goodok/app/
├── billing/           # Google Play Billing
├── data/
│   ├── local/         # Room database, Preferences
│   ├── model/         # Data models
│   └── remote/        # Firebase service
├── services/          # Firebase Messaging, RuStore Push
│   ├── GoodokMessagingService.kt  # FCM handler
│   ├── RuStorePushService.kt      # RuStore Push handler
│   └── PushManager.kt             # Unified push manager
├── ui/
│   ├── auth/          # Login/Register
│   ├── calls/         # Call history
│   ├── channels/      # Channels
│   ├── chats/         # Chat
│   ├── contacts/      # Contacts
│   ├── premium/       # Premium subscription
│   └── settings/      # Settings
└── util/              # Utilities (Language, Icon helper)
```

## RuStore Push Features

- **Automatic fallback**: Works on devices with or without Google Play Services
- **Token management**: Automatic token refresh and storage
- **Topic subscriptions**: Subscribe to specific notification topics
- **Rich notifications**: Support for different notification types (messages, calls, channels)
- **Notification channels**: Separate channels for different notification types

## Publishing to RuStore

1. Create developer account at [RuStore Developer Console](https://console.rustore.ru/)
2. Create new application
3. Upload signed APK/AAB
4. Configure push notifications in the console
5. Submit for review

## Testing Push Notifications

### Testing FCM
```bash
# Using Firebase Console
Go to Cloud Messaging → Send test message
Enter device FCM token
```

### Testing RuStore Push
```bash
# Using RuStore Console
Go to Push-уведомления → Send test
Enter device token
```

## License

MIT License
