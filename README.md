# KODA — Kids Online Defense Application

KODA is an Android parental control application that helps parents monitor and manage their children's device usage. It combines a keyword/site content filter, a custom safe browser, app-locking with screen-time limits, and account management, all synced in real time through Firebase.

This repository contains the Android Studio project for KODA, developed as a capstone thesis project.

## Features

- **Parent & Child Accounts** — parents register and manage one or more linked child profiles.
- **AI-Powered Content Filtering** — a custom keyword-filtering browser checks searches and site visits against an on-device LSTM (TensorFlow Lite) model trained to detect explicit/inappropriate content, alongside a deterministic keyword blocklist and a parent-managed keyword/site list.
- **Site Blocking** — parents can block specific websites by domain, and toggle categories of restricted keywords on or off.
- **App Locking** — parents can lock specific apps on the child's device, either immediately or after a set time limit.
- **Real-time Sync** — filtering rules, blocked lists, and app-lock status all update live via Firebase Firestore, without requiring an app restart on the child's device.

## Tech Stack

- **Language:** Kotlin
- **Platform:** Android (min SDK 21)
- **Backend:** Firebase (Authentication, Firestore, Realtime Database, Storage)
- **Machine Learning:** TensorFlow Lite (LSTM-based text classification model)
- **Build tools:** Android Gradle Plugin, Kotlin Gradle Plugin

## Getting Started

### Prerequisites
- Android Studio (recent stable version)
- A Firebase project of your own, with:
  - Authentication (Email/Password) enabled
  - Firestore Database created
  - Your own `google-services.json` file (see below)

### Setup
1. Clone this repository:
   ```bash
   git clone https://github.com/YOUR_USERNAME/YOUR_REPO_NAME.git
   ```
2. Open the project in Android Studio.
3. Add your own `google-services.json` file to the `app/` directory (this file is specific to your own Firebase project and is required for the app to build and connect to your backend).
4. Let Gradle sync, then build and run.

### Firestore Structure
The app expects the following top-level collections in Firestore:
- `ParentAccounts` — parent user profiles
- `ChildAccounts` — child profiles, including per-app lock status
- `blocked_Keywords` — categories of keywords, each with a `blocked` boolean and a `words` array
- `blocked_Sites` — individually blocked site domains

## Known Limitations

- **Device scheduling** (restricting whole-device usage during set time windows) is present in the interface but is not yet fully implemented — the remote lock/unlock actions are placeholders. A working implementation would require the child's device to listen for a lock command via Firestore and act on it locally, similar to the existing app-locking mechanism.
- The content-filtering LSTM model's accuracy depends on its training data; it is most reliable on longer, multi-word queries, and is supplemented by a deterministic keyword blocklist for short or single-word queries.

## Building an Installable APK

To generate a release APK for distribution:
1. In Android Studio: **Build → Generate Signed Bundle / APK**
2. Choose **APK**, select or create a signing key, and choose the **release** build variant.
3. The finished APK will be output to `app/release/` (or `app/build/outputs/apk/release/`).

A pre-built APK may also be available under this repository's [Releases](../../releases) page.

## License

*(Add your preferred license here — e.g., MIT, or "All rights reserved" if this is meant to stay unlicensed for now.)*

## Acknowledgments

Developed as a capstone thesis project. See the full thesis paper for detailed methodology, system design, and testing results.
