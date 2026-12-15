package com.app.sharebite.ui.navigation

import android.net.Uri

object Screen {

    // Authentication
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"

    // Main Navigation
    const val HOME = "home"
    const val ACTIVITY = "activity"
    const val UPLOAD = "upload"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    // Food Pickup
    const val FOOD_DETAIL = "food_detail/{foodId}"
    const val PICKUP_CONFIRMATION =
        "pickup_confirmation/{foodId}"
    const val PICKUP_STATUS =
        "pickup_status/{requestId}"

    // Incoming Requests
    const val INCOMING_REQUESTS = "incoming_requests"
    const val REQUEST_DETAIL =
        "request_detail/{requestId}"
    const val HANDOVER =
        "handover/{requestId}"

    // Profile, Notification, and History Detail
    const val EDIT_PROFILE = "edit_profile"
    const val NOTIFICATION = "notification"
    const val HISTORY_DETAIL = "history_detail/{pickupId}"

    // Route Builders
    fun foodDetail(foodId: String): String {
        return "food_detail/${Uri.encode(foodId)}"
    }

    fun pickupConfirmation(foodId: String): String {
        return "pickup_confirmation/${Uri.encode(foodId)}"
    }

    fun pickupStatus(requestId: String): String {
        return "pickup_status/${Uri.encode(requestId)}"
    }

    fun requestDetail(requestId: String): String {
        return "request_detail/${Uri.encode(requestId)}"
    }

    fun handover(requestId: String): String {
        return "handover/${Uri.encode(requestId)}"
    }

    fun historyDetail(pickupId: Long): String {
        return "history_detail/$pickupId"
    }
}
