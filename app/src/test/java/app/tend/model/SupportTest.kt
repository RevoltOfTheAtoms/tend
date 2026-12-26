package app.tend.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rules every country's support file must follow, so a contributor's mistake fails the build. */
class SupportTest {
    @Test fun regionCodesAreUniqueAndNotReserved() {
        val codes = REGIONS.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(codes.none { it.isBlank() || it == ELSEWHERE })
    }

    @Test fun everyRegionHasAnUrgentNumberAndSomeoneToTalkTo() = REGIONS.forEach { r ->
        assertTrue("${r.code} has no urgent phone number", r.services.any { it.need == Need.URGENT && it.phone != null })
        assertTrue("${r.code} has no dementia helpline", r.services.any { it.need == Need.SPECIALIST })
    }

    @Test fun everyServiceCanBeReachedSafely() = REGIONS.flatMap { it.services }.forEach { s ->
        assertTrue("${s.name} needs a name and a line about it", s.name.isNotBlank() && s.about.isNotBlank())
        assertTrue("${s.name} needs a phone number or a website", s.phone != null || s.url != null)
        s.phone?.let { assertTrue("${s.name}: '$it' is not a phone number", Regex("""\d[\d ]{1,18}\d""").matches(it)) }
        (listOfNotNull(s.url) + s.typePages.values).forEach {
            assertTrue("${s.name}: '$it' must be an https link", Regex("""https://[\w.-]+\.[a-z]{2,}(/\S*)?""").matches(it))
        }
        assertTrue("${s.name}: no type page for Not sure yet", DementiaType.NOT_SURE !in s.typePages)
        assertTrue("${s.name}: say what a call costs", s.phone == null || !s.cost.isNullOrBlank())
    }

    @Test fun everyGuideCardHasLinesInEveryRegion() {
        val needs = (FOUNDATIONS + DIAGNOSIS + TYPE_CARDS.values.flatten()).map { it.need }.toSet()
        REGIONS.forEach { r -> needs.forEach { n -> assertTrue("${r.code} has nothing for a Guide card's ${n.name} lines", r.services.any { it.need == n }) } }
    }

    /** Every UK region links the police form and the hospital one, each with one website button; there is nothing to call about them. */
    @Test fun everyUkRegionLinksEachFormOnce() = REGIONS.filter { it.code.startsWith("GB-") }.forEach { r ->
        listOf(Need.MISSING, Need.HOSPITAL).forEach { need ->
            val forms = r.services.filter { it.need == need }
            assertEquals("${r.code} needs one ${need.name} form", 1, forms.size)
            assertTrue("${r.code}: the form is a website", forms.single().url != null && forms.single().phone == null)
        }
    }

    @Test fun typeServicesShowOnlyForTheirType() = REGIONS.forEach { r ->
        r.services.forEach { s -> assertEquals("${s.name}: types go with For this type of dementia", s.need == Need.FOR_TYPE, s.types.isNotEmpty()) }
        assertTrue(r.servicesFor(DementiaType.NOT_SURE).none { it.need == Need.FOR_TYPE })
        DementiaType.entries.forEach { t -> assertTrue(r.servicesFor(t).filter { it.types.isNotEmpty() }.all { t in it.types }) }
    }
}
