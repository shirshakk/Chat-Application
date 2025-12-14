# Firebase Setup Instructions

This chat application requires Firebase to function. Follow these steps to set up Firebase:

## Step 1: Create a Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click "Add Project" or select an existing project
3. Follow the setup wizard to create your project

## Step 2: Register Your Android App

1. In the Firebase Console, click on the Android icon to add an Android app
2. Enter your package name: `com.example.chatapplication`
3. Enter an app nickname (optional): "Chat Application"
4. Click "Register app"

## Step 3: Download google-services.json

1. Download the `google-services.json` file from Firebase Console
2. Place it in the `app/` directory of your project:
   ```
   ChatApplication/
   └── app/
       └── google-services.json  <-- Place it here
   ```

## Step 4: Enable Firebase Services

In the Firebase Console, enable the following services:

### Authentication
1. Go to "Authentication" in the left sidebar
2. Click "Get Started"
3. Enable "Email/Password" sign-in method

### Cloud Firestore
1. Go to "Firestore Database" in the left sidebar
2. Click "Create Database"
3. Start in **Test Mode** (for development)
4. Choose a location close to your users
5. Click "Enable"

### Storage
1. Go to "Storage" in the left sidebar
2. Click "Get Started"
3. Start in **Test Mode** (for development)
4. Click "Done"

## Step 5: Firestore Security Rules (For Production)

When you're ready for production, update your Firestore rules:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }

    match /chats/{chatId}/messages/{messageId} {
      allow read, write: if request.auth != null;
    }

    match /groups/{groupId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null;

      match /messages/{messageId} {
        allow read, write: if request.auth != null;
      }
    }
  }
}
```

## Step 6: Storage Security Rules (For Production)

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /profile_images/{userId}/{fileName} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }

    match /group_images/{fileName} {
      allow read: if request.auth != null;
      allow write: if request.auth != null;
    }
  }
}
```

## Step 7: Sync and Build

1. Sync your project with Gradle files
2. Build and run your app

## Important Notes

- **Test Mode**: The rules above start in test mode for easy development
- **Production**: Before launching, update the security rules to be more restrictive
- **API Keys**: The `google-services.json` file contains your Firebase configuration
- **Git**: Add `google-services.json` to `.gitignore` if sharing code publicly

## Troubleshooting

If you encounter issues:
1. Make sure `google-services.json` is in the correct location
2. Sync Gradle files
3. Clean and rebuild the project
4. Check that all Firebase services are enabled
5. Verify your package name matches in Firebase Console

## Features Included

✅ User Authentication (Email/Password)
✅ Profile Creation with Image Upload
✅ View All Registered Users
✅ One-to-One Real-time Chat
✅ Group Creation and Management
✅ Group Chat with Real-time Messaging
✅ Online/Offline Status
✅ Material Design UI

Enjoy your chat application!
