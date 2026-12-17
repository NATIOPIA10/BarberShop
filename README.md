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

Pre-built signed APKs for both apps are available on the **[GitHub Releases](https://github.com/NATIOPIA10/BarberShop/releases)** page:

1. Open [Releases](https://github.com/NATIOPIA10/BarberShop/releases) on your Android device.
2. Download the **Customer** and/or **Barber** `.apk` asset from the latest release.
3. Allow installation from unknown sources if prompted by Android, then open the APK to install.

---

## 🛠️ Project Structure

```text
BarberShop/
├── barber-app/        # Barber-facing Android application module
├── customer-app/      # Customer-facing Android application module
├── gradle/            # Gradle wrapper & version catalog
├── build.gradle.kts   # Top-level Gradle configuration
└── settings.gradle.kts
