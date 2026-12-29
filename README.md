# DataVault Android App

Kotlin + Jetpack Compose mobile data usage dashboard.

Features: live device network speed, download/upload rates, device traffic counters, monitoring controls, Saved Data Bank placeholder, navigation and history/settings entry points.

Important: Android apps cannot save unused SIM quota and recreate it as reusable internet. Carrier-side rollover support is required. The current usage counter is device traffic since boot, not the operator billing-cycle balance. Carrier-specific balance and rollover require an authorized operator integration.

Build with Android Studio or run gradle assembleDebug. Application ID: com.datavault.app.