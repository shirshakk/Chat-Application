# Chat Application - Android

A fully-featured real-time chat application built with Kotlin, Firebase, and Material Design 3.

## Features

### Authentication
- User registration with email and password
- Secure login system
- Firebase Authentication integration

### User Profile
- Profile creation with custom details
- Profile picture upload to Firebase Storage
- Phone number and personal information
- Real-time online/offline status

### One-to-One Chat
- Real-time messaging between users
- View all registered users
- Click on any user to start chatting
- Message timestamp display
- Sent/Received message distinction
- Auto-scroll to latest messages

### Group Chat
- Create custom groups with multiple members
- Add group profile pictures
- Select members from user list
- Real-time group messaging
- Sender name display in group messages
- Group message history
- Last message preview in group list

### User Interface
- Modern Material Design 3
- Clean and intuitive navigation
- Tab-based interface (Users/Groups)
- Custom circular profile images
- Floating Action Button for group creation
- Smooth animations and transitions
- Responsive layouts

## Tech Stack

- **Language**: Kotlin
- **Architecture**: MVVM-inspired with Repository pattern
- **UI**: Material Design 3, View Binding
- **Backend**: Firebase
  - Authentication (Email/Password)
  - Cloud Firestore (Real-time Database)
  - Firebase Storage (Image uploads)
- **Image Loading**: Glide
- **Minimum SDK**: 24 (Android 7.0)
- **Target SDK**: 36

## Project Structure

```
app/
├── src/main/java/com/example/chatapplication/
│   ├── activities/
│   │   ├── LoginActivity.kt
│   │   ├── RegisterActivity.kt
│   │   ├── ProfileSetupActivity.kt
│   │   ├── ChatActivity.kt
│   │   ├── CreateGroupActivity.kt
│   │   └── GroupChatActivity.kt
│   ├── adapters/
│   │   ├── UsersAdapter.kt
│   │   ├── MessagesAdapter.kt
│   │   ├── GroupsAdapter.kt
│   │   ├── GroupMessagesAdapter.kt
│   │   └── UserSelectionAdapter.kt
│   ├── models/
│   │   ├── User.kt
│   │   ├── Message.kt
│   │   ├── Group.kt
│   │   └── GroupMessage.kt
│   └── MainActivity.kt
└── src/main/res/
    ├── layout/
    │   ├── activity_login.xml
    │   ├── activity_register.xml
    │   ├── activity_profile_setup.xml
    │   ├── activity_main.xml
    │   ├── activity_chat.xml
    │   ├── activity_create_group.xml
    │   ├── activity_group_chat.xml
    │   ├── item_user.xml
    │   ├── item_group.xml
    │   ├── item_message_sent.xml
    │   ├── item_message_received.xml
    │   ├── item_group_message_sent.xml
    │   ├── item_group_message_received.xml
    │   └── item_user_selection.xml
    └── menu/
        └── menu_main.xml
```

## Data Models

### User
- uid: Unique user identifier
- name: User's full name
- email: User's email address
- phoneNumber: User's phone number
- profileImageUrl: URL to profile picture
- status: Online/Offline status
- lastSeen: Last seen timestamp

### Message
- messageId: Unique message identifier
- senderId: Sender's user ID
- receiverId: Receiver's user ID
- message: Message content
- timestamp: Message timestamp
- imageUrl: Optional image URL
- isRead: Read status

### Group
- groupId: Unique group identifier
- groupName: Group name
- groupImageUrl: Group profile picture URL
- adminId: Group admin's user ID
- members: List of member user IDs
- createdAt: Group creation timestamp
- lastMessage: Preview of last message
- lastMessageTime: Last message timestamp

### GroupMessage
- messageId: Unique message identifier
- groupId: Associated group ID
- senderId: Sender's user ID
- senderName: Sender's display name
- message: Message content
- timestamp: Message timestamp
- imageUrl: Optional image URL

## Firebase Collections Structure

```
Firestore:
├── users/
│   └── {userId}/
│       └── User data
├── chats/
│   └── {chatId}/
│       └── messages/
│           └── {messageId}/
│               └── Message data
└── groups/
    └── {groupId}/
        ├── Group data
        └── messages/
            └── {messageId}/
                └── GroupMessage data

Storage:
├── profile_images/
│   └── {userId}_{uuid}.jpg
└── group_images/
    └── {uuid}.jpg
```

## Setup Instructions

1. Clone the repository
2. Follow the instructions in [FIREBASE_SETUP.md](FIREBASE_SETUP.md)
3. Place your `google-services.json` file in the `app/` directory
4. Sync Gradle and build the project
5. Run the app

## Key Features Implementation

### Real-time Updates
- Uses Firestore `addSnapshotListener` for real-time data synchronization
- Automatic UI updates when new messages arrive
- Live user status updates

### Image Upload
- Uses Firebase Storage for efficient image storage
- Image compression and optimization
- Glide for smooth image loading and caching

### Chat ID Generation
- Deterministic chat ID based on user IDs
- Format: `{smallerUserId}_{largerUserId}`
- Ensures consistent chat rooms between any two users

### Security
- Firebase Authentication for user management
- Firestore security rules for data protection
- Storage rules for image access control

## Permissions Required

- `INTERNET`: For network communication
- `ACCESS_NETWORK_STATE`: To check connectivity
- `READ_MEDIA_IMAGES`: To select images (Android 13+)
- `READ_EXTERNAL_STORAGE`: To select images (Android 12 and below)

## Future Enhancements

Potential features to add:
- Push notifications
- Message search functionality
- Voice messages
- Video calls
- Message deletion
- Edit messages
- Message reactions
- User blocking
- Read receipts
- Typing indicators
- Message forwarding
- Dark mode
- Custom themes

## License

This project is open source and available for educational purposes.

## Credits

Built with ❤️ using Kotlin and Firebase
