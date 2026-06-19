<<<<<<< HEAD
# Asset Guard

Asset Guard is a Kotlin Android application for small construction companies to track tools, equipment, and electronics across multiple work sites.

## Implemented Requirements

- User management and local authentication with SHA-256 password hashing.
- Room local database with CRUD support for users, assets, assignments, and audit records.
- Offline asset directory with search by name, category, serial number, site, or barcode.
- Add assets with image capture, serial number, purchase date, location/site, and barcode or QR value.
- Barcode/QR scanning workflow for assigning assets to employees and projects.
- Asset audit mode that scans an item and stores verification time plus GPS coordinates.
- Management reports for total, assigned, available, audited, and audit-missing assets.
- Retrofit remote JSON integration used on the reports screen for remote management updates.
- Kotlin coroutines and Flow for non-blocking database and network work.

## Tech Stack

- Kotlin
- Jetpack Compose / Material 3
- Room Persistence Library
- Retrofit + Moshi
- Google Play Services Location
- ZXing Android Embedded for barcode and QR scanning
- Coil for displaying captured asset images

## Run

Open this folder in Android Studio, let Gradle sync, then run the `app` configuration on an emulator or Android device.
=======
# Asset-guard-app
mobile application project
>>>>>>> a03d7d8e49df2d71e2bc20f8dc8ec100a2f3b53e
