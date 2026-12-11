package app.tend.model

import app.tend.model.support.UNITED_KINGDOM

/** Why someone would turn to a service; the support screen groups by it, in this order. */
enum class Need(val label: String) {
    URGENT("If it's urgent"),
    SPECIALIST("Talk to a dementia specialist"),
    YOU("Support for you"),
    READ("Trusted information"),
}

/** A place to turn to. Needs a phone number, a website, or both. */
data class Service(val need: Need, val name: String, val about: String, val phone: String? = null, val url: String? = null)

/** A place families pick in Settings. Each country adds its regions in its own file under `model/support`. */
data class Region(val code: String, val name: String, val country: String, val services: List<Service>)

/** Chosen when no region fits; shows how to add one. */
const val ELSEWHERE = "elsewhere"

val REGIONS: List<Region> = UNITED_KINGDOM

fun region(code: String): Region? = REGIONS.firstOrNull { it.code == code }
