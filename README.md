# BarberShop 💈

A dual-app Android solution for managing barbershop bookings and operations, built with **Android Studio** and structured as a multi-module project with dedicated **Barber** and **Customer** applications.

---

## 📱 Applications

| Module | App | Description |
| :--- | :--- | :--- |
| `customer-app` | **BarberShop Customer** | Allows customers to browse services, view barbers, and book or manage appointments. |
| `barber-app` | **BarberShop Barber** | Allows barbers to view schedules, manage incoming bookings, and update appointment statuses. |

---

## ⬇️ Download & Install (APK)

Download the latest signed Android APKs directly:

| App | Download |
| :--- | :--- |
| **BarberShop Customer** | [📲 Download Customer APK](https://github.com/NATIOPIA10/BarberShop/releases/latest/download/customer-app-release.apk) |
| **BarberShop Barber** | [📲 Download Barber APK](https://github.com/NATIOPIA10/BarberShop/releases/latest/download/barber-app-release.apk) |

> **All releases:** [View on GitHub Releases](https://github.com/NATIOPIA10/BarberShop/releases)

### Installation Steps
1. Tap the download link for the app you need on your Android phone.
2. When prompted, allow **"Install unknown apps"** for your browser/file manager.
3. Open the downloaded `.apk` file and tap **Install**.
---

## 🛠️ Project Structure

```text
BarberShop/
├── barber-app/        # Barber-facing Android application module
├── customer-app/      # Customer-facing Android application module
├── gradle/            # Gradle wrapper & version catalog
├── build.gradle.kts   # Top-level Gradle configuration
└── settings.gradle.kts
---


