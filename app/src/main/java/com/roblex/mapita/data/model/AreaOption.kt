package com.roblex.mapita.data.model

/**
 * Minimal, read-only view of `areas/{areaId}` used by the schedule to link a class to a place
 * on the map. Phase C owns the full Area model; this one only needs the id and the labels.
 */
data class AreaOption(
    val id: String,
    val name: String,
    val building: String,
)
