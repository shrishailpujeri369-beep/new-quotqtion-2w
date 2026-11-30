package com.example.data.local.entity

enum class AvailabilityStatus(val label: String) {
    AVAILABLE("Currently Available"),
    DISCONTINUED("Discontinued"),
    UPCOMING("Upcoming"),
    UNVERIFIED("Unverified")
}

enum class FuelCategory(val label: String) {
    PETROL("Petrol"),
    ELECTRIC("Electric"),
    CNG_PETROL("CNG / Petrol")
}

enum class QuotationPhotoOption(val label: String) {
    NONE("No Photograph"),
    VEHICLE_ONLY("Option A: Vehicle Only"),
    VEHICLE_AND_BUYER("Option B: Vehicle + Buyer")
}

enum class QuotationStatus(val label: String) {
    DRAFT("Draft"),
    SENT("Quoted"),
    INTERESTED("Interested"),
    PURCHASED("Purchased"),
    PURCHASED_ELSEWHERE("Purchased Elsewhere"),
    CANCELLED("Cancelled")
}

enum class FollowUpStatus(val label: String) {
    PENDING("Pending"),
    INTERESTED("Interested"),
    PURCHASED("Purchased"),
    PURCHASED_ELSEWHERE("Purchased Elsewhere"),
    CANCELLED("Cancelled")
}

enum class QuotationLayoutStyle(val label: String) {
    CLASSIC("Classic Dealership A4"),
    COMPACT("Compact Single-Page"),
    DETAILED("Detailed Executive")
}
