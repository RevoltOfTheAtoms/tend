package app.tend.model.support

import app.tend.model.DementiaType.FRONTOTEMPORAL
import app.tend.model.DementiaType.LEWY_BODY
import app.tend.model.Need.FOR_TYPE
import app.tend.model.Need.READ
import app.tend.model.Need.SPECIALIST
import app.tend.model.Need.URGENT
import app.tend.model.Need.YOU
import app.tend.model.Region
import app.tend.model.Service

// Checked against each organisation's own site on 2026-12-11.

private val emergency = Service(
    URGENT, "Emergency: 999", "Face drooping, arm weakness, slurred speech, a serious fall, or they're in danger", phone = "999",
)
private val dementiaUk = Service(
    SPECIALIST, "Dementia UK Helpline", "Admiral Nurses, specialist dementia nurses. Free to call",
    "0800 888 6678", "https://www.dementiauk.org/information-and-support/how-we-can-support-you/admiral-nurse-dementia-helpline/",
)
private val alzheimersSociety = Service(
    SPECIALIST, "Alzheimer's Society Dementia Support Line", "Advice, and someone to talk it through with",
    "0333 150 3456", "https://www.alzheimers.org.uk/get-support/dementia-support-line",
)
private val carersUk = Service(
    YOU, "Carers UK", "Advice on caring, money and your rights as a carer",
    "0808 808 7777", "https://www.carersuk.org/help-and-advice/helpline-and-other-support/",
)
private val samaritans = Service(
    YOU, "Samaritans", "If it's all getting too much. Free, any time",
    "116 123", "https://www.samaritans.org/how-we-can-help/contact-samaritan/",
)

private val lewyBodySociety = Service(
    FOR_TYPE, "The Lewy Body Society", "The UK charity for Lewy body dementia, with information for families and carers",
    url = "https://www.lewybody.org/information-and-support/support-for-carers/", types = setOf(LEWY_BODY),
)
private val rareDementiaSupport = Service(
    FOR_TYPE, "Rare Dementia Support", "Free online groups and information for families, run with UCL",
    url = "https://www.raredementiasupport.org/frontotemporal-dementia/", types = setOf(FRONTOTEMPORAL),
)

private const val UK = "United Kingdom"

val UNITED_KINGDOM = listOf(
    Region(
        "GB-ENG", "England", UK,
        listOf(
            emergency,
            Service(
                URGENT, "NHS 111", "Urgent, but not an emergency, like a sudden change in confusion",
                "111", "https://www.nhs.uk/nhs-services/urgent-and-emergency-care-services/when-to-use-111/",
            ),
            dementiaUk, alzheimersSociety,
            Service(YOU, "Age UK Advice Line", "Help with care, money and everyday life", "0800 678 1602", "https://www.ageuk.org.uk/services/age-uk-advice-line/"),
            lewyBodySociety, rareDementiaSupport,
            carersUk, samaritans,
            Service(READ, "NHS: Dementia", "Symptoms, diagnosis, treatment and living with dementia", url = "https://www.nhs.uk/conditions/dementia/"),
        ),
    ),
    Region(
        "GB-SCT", "Scotland", UK,
        listOf(
            emergency,
            Service(URGENT, "NHS 24: 111", "Urgent, but not an emergency, like a sudden change in confusion", "111", "https://www.nhs24.scot/"),
            Service(
                SPECIALIST, "Alzheimer Scotland Dementia Helpline", "Free, any time of day or night",
                "0808 808 3000", "https://www.alzscot.org/about-us/care/helpline/",
            ),
            dementiaUk,
            Service(YOU, "Age Scotland Helpline", "Help with care, money and everyday life", "0800 12 44 222", "https://www.agescotland.org.uk/how-we-help/helpline"),
            lewyBodySociety, rareDementiaSupport,
            carersUk, samaritans,
            Service(
                READ, "NHS inform: Dementia", "Symptoms, diagnosis, treatment and living with dementia",
                url = "https://www.nhsinform.scot/illnesses-and-conditions/brain-nerves-and-spinal-cord/dementia/",
            ),
        ),
    ),
    Region(
        "GB-WLS", "Wales", UK,
        listOf(
            emergency,
            Service(URGENT, "NHS 111 Wales", "Urgent, but not an emergency, like a sudden change in confusion", "111", "https://111.wales.nhs.uk/"),
            dementiaUk, alzheimersSociety,
            Service(YOU, "Age Cymru Advice", "Help with care, money and everyday life, in Welsh or English", "0300 303 44 98", "https://www.agecymru.wales/information-advice/"),
            lewyBodySociety, rareDementiaSupport,
            carersUk, samaritans,
            Service(READ, "NHS 111 Wales: Dementia", "Symptoms, diagnosis, treatment and living with dementia", url = "https://111.wales.nhs.uk/dementia/"),
        ),
    ),
    Region(
        "GB-NIR", "Northern Ireland", UK,
        listOf(
            emergency,
            Service(
                URGENT, "GP out of hours", "Urgent, when the GP surgery is closed. The number depends on where you live",
                url = "https://www.nidirect.gov.uk/articles/gp-out-hours-service",
            ),
            dementiaUk, alzheimersSociety,
            Service(YOU, "Age NI Advice", "Help with care, money and everyday life", "0808 808 7575", "https://www.ageni.org/services/advice-advocacy/"),
            lewyBodySociety, rareDementiaSupport,
            carersUk, samaritans,
            Service(READ, "nidirect: Dementia", "Signs, diagnosis and living with dementia", url = "https://www.nidirect.gov.uk/campaigns/dementia"),
        ),
    ),
)
