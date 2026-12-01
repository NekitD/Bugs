package com.example.myapplication.campaign

import androidx.compose.ui.geometry.Offset

data class Orb(
    val id: Long,
    val center: Offset,
    val radius: Float,
    var ttl: Float
) {
    fun contains(tap: Offset): Boolean = (tap - center).getDistance() <= radius
}
