package com.roblex.mapita.util

/**
 * Navigation routes used by the NavHost.
 *
 * - Constants are route *patterns* (what `composable(...)` receives).
 * - Functions build the concrete route to pass to `navController.navigate(...)`.
 * - Argument names live in [Args] so screens read them with the same key.
 */
object Routes {

    // Argument keys shared by route patterns and screens
    object Args {
        const val AREA_ID = "areaId"
        const val CLASS_ID = "classId"
        const val LEGAL_TYPE = "type"
    }

    // ---------- Start and authentication (phase B) ----------
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val VERIFY_EMAIL = "verify_email"
    const val RESET_PASSWORD = "reset_password"

    // ---------- Bottom navigation (top-level destinations) ----------
    const val MAP = "map"
    const val SCHEDULE = "schedule"
    const val PROFILE = "profile"

    // ---------- Map (phase C) ----------
    /** Area detail with its reviews. Required argument: areaId. */
    const val AREA = "area/{${Args.AREA_ID}}"
    fun area(areaId: String) = "area/$areaId"

    /**
     * Route between two points. The user picks the start point on screen.
     * Optional argument: destination areaId (from Area or from a schedule class).
     */
    const val ROUTE = "route?${Args.AREA_ID}={${Args.AREA_ID}}"
    fun route(destinationAreaId: String? = null) =
        if (destinationAreaId == null) "route" else "route?${Args.AREA_ID}=$destinationAreaId"

    // ---------- Schedule (phase D) ----------
    /** Class detail. Required argument: classId. */
    const val CLASS_DETAIL = "schedule/class/{${Args.CLASS_ID}}"
    fun classDetail(classId: String) = "schedule/class/$classId"

    /** Create (no classId) or edit (with classId) a class. */
    const val CLASS_EDIT = "schedule/edit?${Args.CLASS_ID}={${Args.CLASS_ID}}"
    fun classEdit(classId: String? = null) =
        if (classId == null) "schedule/edit" else "schedule/edit?${Args.CLASS_ID}=$classId"

    // ---------- Profile and extras (phase E) ----------
    const val CHANGE_PASSWORD = "change_password"
    const val SETTINGS = "settings"
    const val CONTACT = "contact"
    const val HELP = "help"

    /** Terms, privacy or license. Required argument: one of [LegalType]. */
    const val LEGAL = "legal/{${Args.LEGAL_TYPE}}"
    fun legal(type: String) = "legal/$type"

    object LegalType {
        const val TERMS = "terms"
        const val PRIVACY = "privacy"
        const val LICENSE = "license"
    }
}
