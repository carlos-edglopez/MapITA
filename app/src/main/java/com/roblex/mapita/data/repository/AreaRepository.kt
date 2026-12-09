package com.roblex.mapita.data.repository

import com.roblex.mapita.data.model.Area
import com.roblex.mapita.data.model.AreaType
import java.text.Normalizer

/**
 * Campus areas shown as markers on the map.
 *
 * For now the areas live in a local catalog based on the official ITA map ("PLANO" + "INFORMACION").
 * Positions are approximate and normalized (0..1) on `res/drawable-nodpi/campus_map.jpg`.
 * Reviews are stored in Firestore under `areas/{areaId}/reviews` (see [ReviewRepository]).
 */
class AreaRepository {

    fun getAreas(): List<Area> = CAMPUS_AREAS

    fun getArea(areaId: String): Area? = CAMPUS_AREAS.firstOrNull { it.id == areaId }

    /**
     * Searches by code ("a6", "L-10", "e5"), name ("cafeteria"), type ("estacionamiento")
     * or classroom number ("40", "aula 40"). Case and accents are ignored.
     * Exact code matches come first, then classroom numbers, code prefixes and names.
     */
    fun search(query: String): List<Area> {
        val text = query.normalized()
        if (text.isEmpty()) return emptyList()
        val key = text.alphanumeric()
        val roomNumber = ROOM_QUERY.matchEntire(text)?.groupValues?.get(1)?.toIntOrNull()

        return CAMPUS_AREAS
            .mapNotNull { area ->
                val codeKeys = area.codes.map { it.normalized().alphanumeric() }
                val rank = when {
                    key.isNotEmpty() && codeKeys.any { it == key } -> 0
                    roomNumber != null && area.rooms?.contains(roomNumber) == true -> 1
                    key.isNotEmpty() && codeKeys.any { it.startsWith(key) } -> 2
                    area.name.normalized().contains(text) -> 3
                    area.type.label.normalized().contains(text) -> 4
                    else -> null
                }
                rank?.let { it to area }
            }
            .sortedBy { it.first }
            .map { it.second }
    }

    private fun String.normalized(): String =
        Normalizer.normalize(lowercase(), Normalizer.Form.NFD)
            .replace(DIACRITICS, "")
            .replace(SPACES, " ")
            .trim()

    private fun String.alphanumeric(): String = filter { it.isLetterOrDigit() }

    private companion object {
        val DIACRITICS = Regex("\\p{Mn}+")
        val SPACES = Regex("\\s+")

        /** "40", "aula 40", "aulas 40", "salon 40" (already normalized). */
        val ROOM_QUERY = Regex("^(?:aulas?|salon(?:es)?)?\\s*(\\d{1,3})$")

        // Codes, ids and positions are data, not visible text, so names are Spanish search terms, with localized UI names in AreaStrings.kt.
        // Some markers group two neighbouring buildings of the official map (N · O, I · J, M · P,
        // L-3 · L-4, A-7 · V). Areas E-1, E-2, E-3 and E-6 have no marker yet.
        val CAMPUS_AREAS = listOf(
            // ---------- Accesses (blue markers) ----------
            Area("access-lopez-mateos", emptyList(), "Acceso López Mateos", AreaType.ACCESS, 0.364f, 0.130f),
            Area("access-tecnologico", emptyList(), "Acceso Av. Tecnológico", AreaType.ACCESS, 0.567f, 0.336f),
            Area("access-main", emptyList(), "Acceso principal (calle 18 de Septiembre)", AreaType.ACCESS, 0.236f, 0.417f),
            Area("access-paseo-cruz", emptyList(), "Acceso Paseo de la Cruz", AreaType.ACCESS, 0.418f, 0.718f),
            Area("access-paseo-cruz-east", emptyList(), "Acceso Paseo de la Cruz (Unidad Académica 2)", AreaType.ACCESS, 0.640f, 0.944f),
            // ---------- Parking lots (white markers) ----------
            Area("e-4", listOf("E-4"), "Estacionamiento Parque Tecnológico", AreaType.PARKING, 0.200f, 0.398f),
            Area("e-5", listOf("E-5"), "Estacionamiento principal", AreaType.PARKING, 0.271f, 0.416f),
            Area("e-7", listOf("E-7"), "Estacionamiento Paseo de la Cruz (proveedores)", AreaType.PARKING, 0.341f, 0.657f),
            Area("e-8", listOf("E-8"), "Estacionamiento Paseo de la Cruz", AreaType.PARKING, 0.451f, 0.712f),
            Area("e-9", listOf("E-9"), "Estacionamiento Av. Tecnológico", AreaType.PARKING, 0.580f, 0.416f),
            // ---------- Classroom modules ----------
            Area("a-1", listOf("A-1"), "Aulas 1 a 6", AreaType.CLASSROOM, 0.374f, 0.203f, rooms = 1..6),
            Area("a-2", listOf("A-2"), "Aulas 7 a 9", AreaType.CLASSROOM, 0.441f, 0.218f, rooms = 7..9),
            Area("a-3", listOf("A-3"), "Aulas 10 a 15", AreaType.CLASSROOM, 0.463f, 0.282f, rooms = 10..15),
            Area("a-4", listOf("A-4"), "Aulas 30 a 35", AreaType.CLASSROOM, 0.323f, 0.573f, rooms = 30..35),
            Area("a-5", listOf("A-5"), "Aulas 36 a 38", AreaType.CLASSROOM, 0.403f, 0.631f, rooms = 36..38),
            Area("a-6", listOf("A-6"), "Aulas 40 a 43", AreaType.CLASSROOM, 0.386f, 0.665f, rooms = 40..43),
            Area("a-7-v", listOf("A-7", "V"), "Aulas 44 y 45 · Departamento de Sistemas Computacionales", AreaType.CLASSROOM, 0.432f, 0.642f, rooms = 44..45),
            Area("a-8", listOf("A-8"), "Aulas 46 a 52", AreaType.CLASSROOM, 0.427f, 0.576f, rooms = 46..52),
            Area("a-9", listOf("A-9"), "Aulas 54 a 57", AreaType.CLASSROOM, 0.472f, 0.607f, rooms = 54..57),
            Area("a-10", listOf("A-10"), "Aulas 58 a 61", AreaType.CLASSROOM, 0.479f, 0.566f, rooms = 58..61),
            Area("ua-1", listOf("UA-1"), "Unidad Académica 1: aulas 16 a 29", AreaType.CLASSROOM, 0.532f, 0.403f, rooms = 16..29),
            Area("ua-2", listOf("UA-2"), "Unidad Académica 2: aulas 62 a 82", AreaType.CLASSROOM, 0.636f, 0.904f, rooms = 62..82),
            Area("ua-2-annex-1", listOf("UA-2"), "Unidad Académica 2: edificio anexo 1", AreaType.CLASSROOM, 0.583f, 0.816f),
            Area("ua-2-annex-2", listOf("UA-2"), "Unidad Académica 2: edificio anexo 2", AreaType.CLASSROOM, 0.640f, 0.852f),
            Area("ua-2-annex-3", listOf("UA-2"), "Unidad Académica 2: edificio anexo 3", AreaType.CLASSROOM, 0.671f, 0.860f),
            Area("ua-2-annex-4", listOf("UA-2"), "Unidad Académica 2: edificio anexo 4", AreaType.CLASSROOM, 0.669f, 0.914f),
            // ---------- Laboratories ----------
            Area("l-1", listOf("L-1"), "Laboratorio de Investigación", AreaType.LAB, 0.385f, 0.258f),
            Area("l-2", listOf("L-2"), "Laboratorio de Manufactura y Ambiental", AreaType.LAB, 0.323f, 0.353f),
            Area("l-3-l-4", listOf("L-3", "L-4"), "Laboratorios de Ingeniería Eléctrica e Ingeniería Mecánica", AreaType.LAB, 0.261f, 0.479f),
            Area("l-5", listOf("L-5"), "Laboratorio de Polímeros", AreaType.LAB, 0.262f, 0.556f),
            Area("l-6", listOf("L-6"), "Laboratorio de Química y Fisicoquímica", AreaType.LAB, 0.333f, 0.625f),
            Area("l-7", listOf("L-7"), "Laboratorio de Métodos", AreaType.LAB, 0.346f, 0.532f),
            Area("l-8", listOf("L-8"), "Laboratorio de Análisis Industriales y Cuantitativo", AreaType.LAB, 0.432f, 0.511f),
            Area("l-9", listOf("L-9"), "Laboratorio de Redes", AreaType.LAB, 0.429f, 0.680f),
            Area("l-10", listOf("L-10"), "Laboratorio de Cómputo", AreaType.LAB, 0.489f, 0.458f),
            Area("l-11", listOf("L-11"), "Laboratorio de Electrónica", AreaType.LAB, 0.523f, 0.465f),
            Area("lm", listOf("LM"), "Laboratorio Multifuncional", AreaType.LAB, 0.609f, 0.846f),
            // ---------- Offices and services ----------
            Area("b", listOf("B"), "Sala audiovisual, aulas y Laboratorio de Simuladores", AreaType.OFFICE, 0.411f, 0.170f),
            Area("c", listOf("C"), "Salón cultural, música y baile", AreaType.OFFICE, 0.494f, 0.308f),
            Area("f", listOf("F"), "Unidad de Posgrado e Investigación", AreaType.OFFICE, 0.532f, 0.341f),
            Area("g", listOf("G"), "Centro de Idiomas", AreaType.OFFICE, 0.484f, 0.363f),
            Area("h", listOf("H"), "Departamento Económico-Administrativo", AreaType.OFFICE, 0.436f, 0.319f),
            Area("i-j", listOf("I", "J"), "Local sindical y sala de maestros · Departamento de Recursos Humanos", AreaType.OFFICE, 0.449f, 0.411f),
            Area("k", listOf("K"), "Centro de Información", AreaType.OFFICE, 0.392f, 0.368f),
            Area("m-p", listOf("M", "P"), "Departamento de Ciencias Básicas, cubículos de maestros de Mecánica y laboratorios de Optoelectrónica, Física y Aplicaciones Industriales · Departamento de Recursos Materiales y Servicios, Jardinería y Transporte", AreaType.OFFICE, 0.328f, 0.431f),
            Area("n-o", listOf("N", "O"), "Departamentos de Unidad a Distancia, Gestión Empresarial, Gestión y Vinculación y Desarrollo Académico · Departamento de Mantenimiento, Almacén, Laboratorio del Agua, Inventarios, Banda de Guerra y Autobús Oficial", AreaType.OFFICE, 0.297f, 0.269f),
            Area("q", listOf("Q"), "Departamento de Ingeniería Química y Consejo Estudiantil", AreaType.OFFICE, 0.312f, 0.505f),
            Area("r", listOf("R"), "Dirección, Subdirecciones, Recursos Financieros, Servicios Escolares, Comunicación y Difusión, Planeación, Estudios Profesionales y Titulación", AreaType.OFFICE, 0.433f, 0.467f),
            Area("t", listOf("T"), "Cafetería", AreaType.OFFICE, 0.386f, 0.522f),
            Area("u", listOf("U"), "Departamento de Ingeniería Industrial", AreaType.OFFICE, 0.377f, 0.573f),
            // ---------- Sports facilities ----------
            Area("d-1", listOf("D-1"), "Gimnasio auditorio", AreaType.SPORTS, 0.519f, 0.695f),
            Area("d-2", listOf("D-2"), "Alberca semiolímpica", AreaType.SPORTS, 0.521f, 0.590f),
            Area("d-3", listOf("D-3"), "Campo de fútbol y pista de atletismo", AreaType.SPORTS, 0.606f, 0.606f),
            Area("d-4", listOf("D-4"), "Campo de béisbol", AreaType.SPORTS, 0.689f, 0.691f),
            Area("d-5", listOf("D-5"), "Pesas y vestidores", AreaType.SPORTS, 0.667f, 0.561f),
            Area("court", emptyList(), "Cancha deportiva", AreaType.SPORTS, 0.765f, 0.697f),
        )
    }
}
