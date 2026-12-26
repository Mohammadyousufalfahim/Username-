# Email & Password Login Setup Guide (Android Studio + Firebase Console)

This guide explains how to enable real **Email & Password** login and Admin-side user creation with passwords after exporting **Eidgah Blood Bank** to Android Studio.

- **Firebase Project ID:** `gen-lang-client-0385872471`
- **Firestore Database ID:** `ai-studio-android-eidgahbl-f70d1a0e-d7a2-4af0-adbd-82330dfa6aa2`
- **Package Name (`applicationId`):** `com.aistudio.eidgahbloodbank.krvpmt`
- **Bootstrapped Admin Email:** `mohammadyousufalfahim@gmail.com`

---

## Step 1: Enable Email/Password in Firebase Console

1. Open [Firebase Console](https://console.firebase.google.com/project/gen-lang-client-0385872471/authentication/providers).
2. Go to **Build → Authentication → Sign-in method**.
3. Click **Email/Password**, toggle **Enable**, and click **Save**.
4. (Optional) To create an Admin password account right away, go to **Authentication → Users → Add user** and add `mohammadyousufalfahim@gmail.com` with your chosen password.

---

## Step 2: Update `firestore.rules` (if you want Admin login via Email/Password too)

Currently `isBootstrappedAdmin()` checks `request.auth.token.email_verified == true`.
When signing in with Email/Password, either:
- Verify the Admin email once via Firebase Console / `sendEmailVerification()`, OR
- Add your Admin UID explicitly into the `roles/{uid}` collection with `role: "ADMIN"` in Firestore.

---

## Step 3: Add Email/Password Login in `GoogleAuthHelper.kt`

```kotlin
fun signInWithEmailPassword(
    email: String,
    password: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(email.trim(), password).awaitResult()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("ইউজার অথবা পাসওয়ার্ড ভুল")
        }
    }
}
```

Then wire `signInWithEmailPassword(...)` inside `AuthTab.LOGIN -> LoginFormCard(...)` in `app/src/main/java/com/example/ui/screens/AuthAndOnboardingScreens.kt`.

---

## Step 4: Admin Creates Users with Password (Without Signing Admin Out)

The safest production approach is a **Cloud Function / Firebase Admin SDK** endpoint (`admin.auth().createUser({ email, password, displayName })`).

For a client-side alternative (once Email/Password is enabled in Firebase Console), create a secondary `FirebaseApp` instance inside `BloodBankRepository.kt` so the Admin stays logged in:

```kotlin
val secondaryOptions = FirebaseApp.getInstance().options
val secondaryApp = try {
    FirebaseApp.getInstance("admin_user_creator")
} catch (_: IllegalStateException) {
    FirebaseApp.initializeApp(context, secondaryOptions, "admin_user_creator")
}
val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
val result = secondaryAuth.createUserWithEmailAndPassword(email.trim(), password).awaitResult()
val newUid = result.user?.uid ?: error("Failed to create auth user")
secondaryAuth.signOut()
// Now save users/{newUid} and users_private/{newUid} under newUid (NEVER store password in Firestore!)
```

> **Security Rule:** Never store plaintext passwords in Firestore, DataStore, or Kotlin source code.
