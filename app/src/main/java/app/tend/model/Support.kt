package app.tend.model

import app.tend.model.support.UNITED_KINGDOM

/** Why someone would turn to a service; the support screen groups by it, in this order. */
enum class Need(val label: String) {
    URGENT("If it's urgent"),
    SPECIALIST("Talk to a dementia specialist"),
    /** Only for the types in [Service.types]; the screen names the type instead of this label. */
    FOR_TYPE("For this type of dementia"),
    /** The police form to fill in ahead of time; the Guide's If they go missing screen links it too. */
    MISSING("In case they go missing"),
    /** The form that tells hospital staff about them; the Guide's Going into hospital screen links it too. */
    HOSPITAL("If they go into hospital"),
    YOU("Support for you"),
    BREAKS("Getting a break"),
    READ("Trusted information"),
}

/**
 * A place to turn to. Needs a phone number, a website, or both. `types` empty = for every type of dementia.
 * `typePages`: the service's own page about a type. The Guide links the first one it finds, once, above that type's
 * cards, as a button named `org`. `cost`: what a call costs, shown with every phone number.
 */
data class Service(
    val need: Need, val name: String, val about: String, val phone: String? = null, val url: String? = null,
    val types: Set<DementiaType> = emptySet(), val typePages: Map<DementiaType, String> = emptyMap(), val org: String = name,
    val cost: String? = null,
)

/** A place families pick in Settings. Each country adds its regions in its own file under `model/support`. */
data class Region(val code: String, val name: String, val country: String, val services: List<Service>)

/** Chosen when no region fits; shows how to add one. */
const val ELSEWHERE = "elsewhere"

val REGIONS: List<Region> = UNITED_KINGDOM

fun region(code: String): Region? = REGIONS.firstOrNull { it.code == code }

/** What the family sees for the type they picked in Settings, never a guess. */
fun Region.servicesFor(type: DementiaType): List<Service> = services.filter { it.types.isEmpty() || type in it.types }
