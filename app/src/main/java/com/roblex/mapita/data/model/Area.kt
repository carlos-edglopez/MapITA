package com.roblex.mapita.data.model

/**
 * Kind of campus area. It decides the marker color on the map.
 * [label] is temporary visible text (TR_ prefix) until it moves to strings.xml in phase F.
 */
enum class AreaType(val label: String) {
    CLASSROOM("TR_Módulo de aulas"),
    LAB("TR_Laboratorio"),
    OFFICE("TR_Oficinas y servicios"),
    SPORTS("TR_Instalación deportiva"),
    ACCESS("TR_Acceso"),
    PARKING("TR_Estacionamiento"),
}

/**
 * Campus area shown as a marker on the map.
 *
 * @param id stable id, also used as the Firestore document id (`areas/{id}/reviews`).
 * @param codes building codes from the official ITA map (A-1, L-10, E-5...). Some markers group
 *   two neighbouring buildings (for example "I · J"). Accesses have no code.
 * @param x horizontal position on the campus image, normalized (0..1).
 * @param y vertical position on the campus image, normalized (0..1).
 * @param rooms classroom numbers of a classroom module (A-6 has rooms 40..43). Used by search.
 */
data class Area(
    val id: String,
    val codes: List<String>,
    val name: String,
    val type: AreaType,
    val x: Float,
    val y: Float,
    val rooms: IntRange? = null,
) {
    val hasCode: Boolean
        get() = codes.isNotEmpty()

    /** Codes joined ("A-7 · V"), or the name when the area has no code (accesses). */
    val title: String
        get() = if (hasCode) codes.joinToString(CODE_SEPARATOR) else name

    private companion object {
        const val CODE_SEPARATOR = " · "
    }
}
