package app.tend.model.support

import app.tend.model.DementiaType.ALZHEIMERS
import app.tend.model.DementiaType.FRONTOTEMPORAL
import app.tend.model.DementiaType.LEWY_BODY
import app.tend.model.DementiaType.MIXED
import app.tend.model.DementiaType.VASCULAR
import app.tend.model.Need.BREAKS
import app.tend.model.Need.FOR_TYPE
import app.tend.model.Need.HOSPITAL
import app.tend.model.Need.MISSING
import app.tend.model.Need.READ
import app.tend.model.Need.SPECIALIST
import app.tend.model.Need.URGENT
import app.tend.model.Need.YOU
import app.tend.model.Region
import app.tend.model.Service

// Checked against each organisation's own site on 2026-12-14. Added since: Dementia UK's Herbert Protocol page and This is me,
// read on 2026-12-26, and Police Scotland's and PSNI's Herbert Protocol pages and Alzheimer Scotland's Getting to know me form,
// read on 2026-12-28. The Alzheimer Scotland link opens the form itself, a PDF.

// 999, 111, 116 and 0800/0808 numbers are free from UK landlines and mobiles; 03 numbers cost the same as a normal call.
private const val FREE = "Free to call"
private const val NORMAL_RATE = "Charges may apply"

private val emergency = Service(
    URGENT, "Emergency: 999", "Face drooping, arm weakness, slurred speech, a serious fall, or they're in danger", phone = "999", cost = FREE,
)
private val dementiaUk = Service(
    SPECIALIST, "Dementia UK Helpline", "Admiral Nurses, specialist dementia nurses",
    "0800 888 6678", "https://www.dementiauk.org/information-and-support/how-we-can-support-you/admiral-nurse-dementia-helpline/", cost = FREE,
)
private val alzheimersSociety = Service(
    SPECIALIST, "Alzheimer's Society Dementia Support Line", "Advice, and someone to talk it through with",
    "0333 150 3456", "https://www.alzheimers.org.uk/get-support/dementia-support-line", cost = NORMAL_RATE,
)
private val carersUk = Service(
    YOU, "Carers UK", "Advice on caring, money and your rights as a carer",
    "0808 808 7777", "https://www.carersuk.org/help-and-advice/helpline-and-other-support/", cost = FREE,
)
private val samaritans = Service(
    YOU, "Samaritans", "If it's all getting too much. Any time, day or night",
    "116 123", "https://www.samaritans.org/how-we-can-help/contact-samaritan/", cost = FREE,
)

private val lewyBodySociety = Service(
    FOR_TYPE, "The Lewy Body Society", "The UK charity for Lewy body dementia, with information for families and carers",
    url = "https://www.lewybody.org/information-and-support/support-for-carers/", types = setOf(LEWY_BODY),
)
private val rareDementiaSupport = Service(
    FOR_TYPE, "Rare Dementia Support", "Free online groups and information for families, run with UCL",
    url = "https://www.raredementiasupport.org/frontotemporal-dementia/", types = setOf(FRONTOTEMPORAL),
)

// The Herbert Protocol. Scotland and Northern Ireland have one police force each, so one page. England and Wales use Dementia
// UK's page, which links the online form and says how to get a paper one from the local police force.
private const val HERBERT = "The Herbert Protocol"
private val herbertDementiaUk = Service(
    MISSING, HERBERT, "What the form is, and how to fill it in online or get it from your local police",
    url = "https://www.dementiauk.org/information-and-support/living-with-dementia/herbert-protocol/", org = "Dementia UK",
)

// What hospital staff should know about them. Scotland has its own form.
private val thisIsMe = Service(
    HOSPITAL, "This is me", "A free leaflet you fill in together: their life so far, their routines, and what they like and dislike",
    url = "https://www.alzheimers.org.uk/get-support/publications-factsheets/this-is-me", org = "Alzheimer's Society",
)

private const val UK = "United Kingdom"

val UNITED_KINGDOM = listOf(
    Region(
        "GB-ENG", "England", UK,
        listOf(
            emergency,
            Service(
                URGENT, "NHS 111", "Urgent, but not an emergency, like a sudden change in confusion",
                "111", "https://www.nhs.uk/nhs-services/urgent-and-emergency-care-services/when-to-use-111/", cost = FREE,
            ),
            dementiaUk, alzheimersSociety,
            Service(YOU, "Age UK Advice Line", "Help with care, money and everyday life", "0800 678 1602", "https://www.ageuk.org.uk/services/age-uk-advice-line/", cost = FREE),
            lewyBodySociety, rareDementiaSupport,
            herbertDementiaUk, thisIsMe,
            carersUk, samaritans,
            Service(BREAKS, "NHS: Carers' breaks and respite care", "Ways to take a break, and how to get help paying for it", url = "https://www.nhs.uk/social-care-and-support/support-and-benefits-for-carers/carer-breaks-and-respite-care/"),
            Service(
                READ, "NHS: Dementia", "Symptoms, diagnosis, treatment and living with dementia", url = "https://www.nhs.uk/conditions/dementia/",
                org = "NHS",
                typePages = mapOf(
                    ALZHEIMERS to "https://www.nhs.uk/conditions/alzheimers-disease/",
                    VASCULAR to "https://www.nhs.uk/conditions/vascular-dementia/",
                    LEWY_BODY to "https://www.nhs.uk/conditions/dementia-with-lewy-bodies/",
                    FRONTOTEMPORAL to "https://www.nhs.uk/conditions/frontotemporal-dementia/",
                    MIXED to "https://www.nhs.uk/conditions/dementia/about-dementia/causes/",
                ),
            ),
        ),
    ),
    Region(
        "GB-SCT", "Scotland", UK,
        listOf(
            emergency,
            Service(URGENT, "NHS 24: 111", "Urgent, but not an emergency, like a sudden change in confusion", "111", "https://www.nhs24.scot/", cost = FREE),
            Service(
                SPECIALIST, "Alzheimer Scotland Dementia Helpline", "Any time, day or night",
                "0808 808 3000", "https://www.alzscot.org/about-us/care/helpline/", cost = FREE,
            ),
            dementiaUk,
            Service(YOU, "Age Scotland Helpline", "Help with care, money and everyday life", "0800 12 44 222", "https://www.agescotland.org.uk/how-we-help/helpline", cost = FREE),
            lewyBodySociety, rareDementiaSupport,
            Service(
                MISSING, HERBERT, "The form, and how to use it", org = "Police Scotland",
                url = "https://www.scotland.police.uk/what-s-happening/missing-persons/the-herbert-protocol/",
            ),
            Service(
                HOSPITAL, "Getting to know me", "A free form that tells hospital staff what they like to be called, who knows them best, and what helps them relax",
                url = "https://www.alzscot.org/gettingtoknowme", org = "Alzheimer Scotland",
            ),
            carersUk, samaritans,
            Service(BREAKS, "Care Information Scotland: Short breaks", "Ways to take a break from caring, and your rights to one", url = "https://www.careinfoscotland.scot/topics/support-for-carers/short-breaks-from-caring/"),
            Service(
                READ, "NHS inform: Dementia", "Symptoms, diagnosis, treatment and living with dementia",
                url = "https://www.nhsinform.scot/illnesses-and-conditions/brain-nerves-and-spinal-cord/dementia/",
                // No NHS inform page for frontotemporal or mixed dementia yet.
                org = "NHS inform",
                typePages = mapOf(
                    ALZHEIMERS to "https://www.nhsinform.scot/illnesses-and-conditions/brain-nerves-and-spinal-cord/dementia/types-of-dementia/alzheimers-disease/",
                    VASCULAR to "https://www.nhsinform.scot/illnesses-and-conditions/brain-nerves-and-spinal-cord/dementia/types-of-dementia/vascular-dementia/",
                    LEWY_BODY to "https://www.nhsinform.scot/illnesses-and-conditions/brain-nerves-and-spinal-cord/dementia/types-of-dementia/dementia-with-lewy-bodies/",
                ),
            ),
        ),
    ),
    Region(
        "GB-WLS", "Wales", UK,
        listOf(
            emergency,
            Service(URGENT, "NHS 111 Wales", "Urgent, but not an emergency, like a sudden change in confusion", "111", "https://111.wales.nhs.uk/", cost = FREE),
            dementiaUk, alzheimersSociety,
            Service(YOU, "Age Cymru Advice", "Help with care, money and everyday life, in Welsh or English", "0300 303 44 98", "https://www.agecymru.wales/information-advice/", cost = NORMAL_RATE),
            lewyBodySociety, rareDementiaSupport,
            herbertDementiaUk, thisIsMe,
            carersUk, samaritans,
            Service(BREAKS, "Carers Wales: Taking a break", "Ways to take a break from caring in Wales, and who can help", url = "https://www.carersuk.org/wales/help-and-advice/your-health-and-wellbeing/taking-a-break/"),
            Service(
                READ, "NHS 111 Wales: Dementia", "Symptoms, diagnosis, treatment and living with dementia", url = "https://111.wales.nhs.uk/dementia/",
                // No NHS 111 Wales page for mixed dementia yet.
                org = "NHS 111 Wales",
                typePages = mapOf(
                    ALZHEIMERS to "https://111.wales.nhs.uk/encyclopaedia/a/article/alzheimersdisease/",
                    VASCULAR to "https://111.wales.nhs.uk/encyclopaedia/v/article/vasculardementia/",
                    LEWY_BODY to "https://111.wales.nhs.uk/encyclopaedia/d/article/dementiawithlewybodies/",
                    FRONTOTEMPORAL to "https://111.wales.nhs.uk/encyclopaedia/f/article/frontotemporaldementia/",
                ),
            ),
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
            Service(YOU, "Age NI Advice", "Help with care, money and everyday life", "0808 808 7575", "https://www.ageni.org/services/advice-advocacy/", cost = FREE),
            lewyBodySociety, rareDementiaSupport,
            Service(
                MISSING, HERBERT, "The form, and how to use it", org = "PSNI",
                url = "https://www.psni.police.uk/safety-and-support/advice-and-information/missing-persons/herbert-protocol",
            ),
            thisIsMe,
            carersUk, samaritans,
            Service(BREAKS, "nidirect: Support for carers", "Day care, help at home and short stays, so you can take a break", url = "https://www.nidirect.gov.uk/articles/support-services-carers"),
            Service(
                READ, "nidirect: Dementia", "Signs, diagnosis and living with dementia", url = "https://www.nidirect.gov.uk/campaigns/dementia",
                org = "nidirect",
                typePages = mapOf(
                    ALZHEIMERS to "https://www.nidirect.gov.uk/articles/causes-dementia#toc-1",
                    VASCULAR to "https://www.nidirect.gov.uk/articles/causes-dementia#toc-2",
                    LEWY_BODY to "https://www.nidirect.gov.uk/articles/causes-dementia#toc-3",
                    FRONTOTEMPORAL to "https://www.nidirect.gov.uk/articles/causes-dementia#toc-4",
                    MIXED to "https://www.nidirect.gov.uk/articles/causes-dementia#toc-5",
                ),
            ),
        ),
    ),
)
