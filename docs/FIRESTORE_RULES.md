# Smaran — Firestore Security Rules

Smaran stores each user's tasks under `users/{userId}/tasks/{taskId}` and enforces strict per-user ownership and default-deny on all other paths.
## Production Rules (`firestore.rules`)

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/tasks/{taskId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }

    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

## Firebase Console Setup (3 Steps)

1. **Disable Anonymous Auth**: Open **Firebase Console -> Authentication -> Sign-in method**, click **Anonymous**, and toggle it **Disabled** (save).
2. **Keep Email/Password Enabled (Invite-Only)**: Ensure **Email/Password** is **Enabled**, then manually add authorized user accounts under **Authentication -> Users -> Add user** (Smaran has no public Sign-Up UI).
3. **Publish Security Rules**: Open **Firestore Database -> Rules**, replace the rules with the `firestore.rules` block above, and click **Publish**.
