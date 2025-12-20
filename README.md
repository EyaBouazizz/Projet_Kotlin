# SmartShop 🛍️

A modern, responsive e-commerce Android application built with **Kotlin** and **Jetpack Compose**. SmartShop provides a seamless shopping experience with real-time inventory management, secure checkout, and offline capabilities.

## 🚀 Features

### For Customers
*   **🛒 Shopping Cart**: Add items, update quantities, and checkout instantly.
*   **❤️ Favorites**: Save products to your personal wishlist.
*   **📦 Order Tracking**: Real-time status updates (Pending, Shipped, Delivered).
*   **🔍 Search & Filter**: Find products easily by category or name.
*   **👤 Profile Management**: Manage shipping address and contact info.

### For Admins
*   **📊 Dashboard**: Manage inventory and view sales analytics.
*   **📝 Order Management**: Update order statuses (e.g., mark as Shipped).
*   **✏️ Product Management**: Add, edit, or delete products with image support.
*   **📉 Low Stock Alerts**: Visual indicators for items running low.

## 🛠️ Tech Stack

*   **Language**: Kotlin
*   **UI Framework**: Jetpack Compose (Material Design 3)
*   **Architecture**: MVVM (Model-View-ViewModel)
*   **Local Database**: Room (for offline product caching)
*   **Cloud Backend**: Firebase
    *   **Firestore**: Real-time database for Users, Orders, and synced Inventory.
    *   **Authentication**: Secure email/password login.
*   **Image Loading**: Coil
*   **Async**: Coroutines & Flow

## 🏗️ Architecture Overview

The app utilizes a dual-database strategy for maximum performance:
1.  **Room (Local)**: Acts as the "single source of truth" for the product feed, ensuring instant loading and offline browsing.
2.  **Firestore (Cloud)**: Handles critical data like stock levels and orders. The `ProductRepository` syncs cloud changes to the local database in real-time.

## 🔧 Setup

1.  Clone the repository.
2.  Add your `google-services.json` file to the `app/` directory (Firebase setup).
3.  Build and run the project in Android Studio.


