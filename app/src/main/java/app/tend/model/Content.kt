package app.tend.model

import app.tend.model.DementiaType.ALZHEIMERS
import app.tend.model.DementiaType.FRONTOTEMPORAL
import app.tend.model.DementiaType.LEWY_BODY
import app.tend.model.DementiaType.MIXED
import app.tend.model.DementiaType.NOT_SURE
import app.tend.model.DementiaType.VASCULAR

/** `fullName` reads in a sentence, like "About vascular dementia". */
enum class DementiaType(val label: String, val fullName: String) {
    NOT_SURE("Not sure yet", "dementia"),
    ALZHEIMERS("Alzheimer's", "Alzheimer's disease"),
    VASCULAR("Vascular", "vascular dementia"),
    LEWY_BODY("Lewy body", "Lewy body dementia"),
    FRONTOTEMPORAL("Frontotemporal", "frontotemporal dementia"),
    MIXED("Mixed", "mixed dementia"),
}

/** `key` doubles as the icon key. `types` empty = shared foundation, shown for every type. */
data class Category(val key: String, val label: String, val types: Set<DementiaType> = emptySet())

val CATEGORIES = listOf(
    Category("memory", "Forgot something"),
    Category("repeat", "Repeated a question"),
    Category("confused", "Confused or lost track"),
    Category("lost", "Got lost or wandered"),
    Category("mood", "Low or anxious"),
    Category("agitated", "Agitated or upset"),
    Category("sleep", "Poor sleep"),
    Category("meds", "Medication issue"),
    Category("eating", "Eating or drinking"),
    Category("sudden", "Sudden change"),
    Category("words", "Struggled for words", setOf(NOT_SURE, ALZHEIMERS, FRONTOTEMPORAL, MIXED)),
    Category("seeing", "Saw or heard things", setOf(NOT_SURE, LEWY_BODY, MIXED)),
    Category("fluctuate", "Very different hour to hour", setOf(NOT_SURE, LEWY_BODY, VASCULAR, MIXED)),
    Category("fall", "Fall or stumble", setOf(NOT_SURE, LEWY_BODY, VASCULAR, MIXED)),
    Category("behaviour", "Out-of-character behaviour", setOf(NOT_SURE, FRONTOTEMPORAL, MIXED)),
    Category("good", "A good moment"),
)

fun categoriesFor(type: DementiaType) = CATEGORIES.filter { it.types.isEmpty() || type in it.types }
fun category(key: String) = CATEGORIES.firstOrNull { it.key == key } ?: CATEGORIES.first()

/** `need` picks which Support lines show under the card. */
data class GuideCard(val icon: String, val title: String, val summary: String, val steps: List<String>, val need: Need = Need.SPECIALIST)

// Safety advice in the Guide is checked against these sources (all 2026-12-11). Plain caregiving tips with no
// medical claim (repeat, recognise, words, self, keys, fluctuate, voice) need none.
// Stroke: https://www.nhs.uk/conditions/stroke/symptoms/ (any one FAST sign: call 999 straight away).
// Sudden confusion: https://www.nhs.uk/symptoms/confusion/ says A&E or 999 when it comes on suddenly.
val URGENT = GuideCard(
    "sudden", "Sudden change", "If they get worse over hours or days, get help today",
    listOf(
        "Sudden confusion, sleepiness or a change in behaviour can be an infection (often a urine infection), dehydration, a medication side effect or delirium. Get medical help today: call the urgent number below, or emergency services if they're very unwell or hard to wake.",
        "Face drooping, an arm that won't lift, or slurred speech can be a stroke. Call emergency services straight away.",
        "Note the time it started. The doctor will ask.",
    ),
    Need.URGENT,
)

val FOUNDATIONS = listOf(
    GuideCard(
        "repeat", "The same question again", "Answer as if it's the first time",
        listOf(
            "Keep the answer short and warm. Hearing \"you already asked\" can worry them, and it won't help them remember.",
            "Write the answer somewhere they'll see it: a whiteboard or a note by their chair.",
            "Often the question hides a feeling. \"When is Sam coming?\" can mean \"I feel alone\".",
        ),
    ),
    GuideCard(
    // https://www.alzheimers.org.uk/about-dementia/stages-and-symptoms/dementia-symptoms/sundowning (check unmet needs: pain, hunger, thirst, toilet).
        "agitated", "Upset or agitated", "Check needs first, then calm the room",
        listOf(
            "Lower your voice and slow down. They mirror your mood.",
            "Check the basics: pain, hunger, thirst, toilet, too hot or cold, tired.",
            "Reduce noise: TV off, fewer people in the room.",
            "Don't argue or correct. Offer a simple change: a drink, a short walk, a familiar song.",
        ),
    ),
    GuideCard(
        "recognise", "They don't recognise you", "Say who you are. It isn't personal",
        listOf(
            "Avoid \"Don't you know who I am?\". It's a test they can't pass.",
            "Greet them with your name: \"Hi Mum, it's Sam.\"",
            "Look through the People cards together. A face and a story can help more than a name.",
        ),
    ),
    GuideCard(
    // Same Alzheimer's Society sundowning page (light, routine, avoid evening caffeine);
    // https://www.dementiauk.org/wp-content/uploads/dementia-uk-sundowning.pdf (limit caffeine and late naps).
        "evening", "Late-afternoon confusion", "Light, calm and routine before dusk",
        listOf(
            "Open curtains in the day and switch lights on before it gets dark.",
            "Keep evenings quiet and predictable. Plan busy jobs for the morning.",
            "Cut caffeine after lunch and keep naps short and early.",
        ),
    ),
    GuideCard(
        "words", "Talking with them", "One idea at a time, at eye level",
        listOf(
            "Face them, use their name, and keep sentences short.",
            "Offer two choices, not open questions: \"Tea or juice?\"",
            "Give them time to answer. Silence is fine.",
            "If they believe something that isn't so, go along with it unless it could do harm.",
        ),
    ),
    // https://www.nhs.uk/social-care-and-support/support-and-benefits-for-carers/carer-breaks-and-respite-care/
    // (types of respite; councils fund it only after a carer's and a care needs assessment; book care homes ahead).
    GuideCard(
        "respite", "Getting a break", "Respite care, from a few hours to a short stay",
        listOf(
            "Respite care means someone else looks after them while you rest: a sitter for a few hours, a day centre, a paid carer at home, or a short stay in a care home.",
            "Ask for a carer's assessment for you and a care needs assessment for them. These decide what help with the cost you can get.",
            "Short stays in care homes can be hard to find at short notice, so ask about booking ahead.",
        ),
        Need.BREAKS,
    ),
    GuideCard(
        "self", "Looking after you", "You matter in this too",
        listOf(
            "Take real breaks and accept offers of help, even small ones.",
            "Grief, guilt and frustration are normal. Talk to someone.",
            "Charities run free helplines and carer groups, like the ones below. Your doctor can refer you too.",
        ),
        Need.YOU,
    ),
)

// Treatable causes: https://www.nhs.uk/symptoms/memory-loss-amnesia/ and https://111.wales.nhs.uk/dementia/
// (depression, infections, low B12, low thyroid, medicines).
val DIAGNOSIS = GuideCard(
    "doctor", "Getting a diagnosis", "Worth it, even if it feels daunting",
    listOf(
        "Some causes of memory problems are treatable: infections, thyroid problems, low B12, depression, medication side effects.",
        "A diagnosis opens up treatment, support services and planning while they can still take part.",
        "Book a GP appointment and go with them if you can.",
        "Share the doctor summary from the Log tab. Real examples with dates help most.",
    ),
)

// If they go missing, shown for every type. Checked on 2026-12-25 (search results; Dementia UK's page itself on 2026-12-26):
// Search home and grounds, then 999 at once, no waiting: https://www.met.police.uk/herbertprotocol
// Saying you have the form, and police asking for it only then: https://www.northwales.police.uk/notices/af/herbert-protocol/
// What the form asks for: https://www.dementiauk.org/information-and-support/living-with-dementia/herbert-protocol/
val MISSING_NOW = listOf(
    "Check the house, garden and sheds first.",
    "If they're not there, call emergency services straight away. There's no need to wait.",
    "Tell the police they have dementia. If you've filled in a Herbert Protocol form, say so.",
)
val MISSING_HABITS = listOf(
    "Keep a recent photo and a description of what they usually wear.",
    "An ID bracelet or a card in their wallet with your number.",
    "Walk their usual routes together.",
)
val HERBERT_GATHER = listOf(
    "A recent photo",
    "What they look like, and their phone number",
    "Medication they need",
    "Places that matter: old homes, jobs, favourite walks",
    "Their daily routine, and how they get around",
    "Where they were found before, if they have gone missing",
    "What calms them, and how best to talk to them",
)
val HERBERT_AFTER = listOf(
    "If it's on paper, keep it where family and carers can find it quickly.",
    "If you filled it in online, keep the reference number you're sent. The police use it to look up the form.",
    "Update it when something changes, like a new medication or photo.",
    "If they go missing, tell the police you've filled one in. They'll say what they need from you.",
)

// Going into hospital, shown for every type. All of it comes from these two pages, read on 2026-12-26:
// https://www.dementiauk.org/information-and-support/looking-after-yourself-as-a-carer/changes-in-care-a-stay-in-hospital/
// Medication and clothes: https://www.alzheimers.org.uk/get-support/help-dementia-care/going-into-hospital
val HOSPITAL_PACK = listOf(
    "Medication, glasses, hearing aids and dentures",
    "Nightwear and clothes, chosen together if you can",
    "Something familiar: a favourite blanket, a book, family photos",
    "Their phone, or a music player with headphones, and the chargers",
)
val HOSPITAL_TELL = listOf(
    "That they have dementia, as soon as you arrive",
    "What they like to eat and drink, and any help they need with it",
    "If they fall easily, or like to walk around",
    "How they show they need the toilet or are in pain",
    "Any sudden change, like new confusion or drowsiness. It can be delirium, which needs treatment",
    "Plans they've made, like a power of attorney or an advance care plan",
)
val HOSPITAL_STAY = listOf(
    "Ask if you can stay while they settle in.",
    "Ask if there's a dementia nurse or team.",
    "Ask if you can visit at mealtimes to help them eat.",
    "Talk to staff early about going home. The plan should include you.",
)

val TYPE_CARDS: Map<DementiaType, List<GuideCard>> = mapOf(
    ALZHEIMERS to listOf(
        GuideCard(
            "keys", "Lost things and accusations", "Help look. Don't argue",
            listOf(
                "Keep spares of keys, glasses and purses.",
                "If they say something was stolen, help search calmly instead of defending anyone.",
                "Learn their hiding spots. Bins are worth checking before emptying.",
            ),
        ),
    ),
    VASCULAR to listOf(
        GuideCard(
        // https://www.nhs.uk/conditions/vascular-dementia/causes/ (blood pressure, diabetes, cholesterol, smoking; stepped progression).
            "steps", "Step changes", "It can get worse suddenly, then level off",
            listOf(
                "Log the date of any sudden change. The pattern matters to the doctor.",
                "Blood pressure, diabetes, cholesterol and smoking all affect it. Keep check-ups going.",
                "Face drooping, arm weakness or slurred speech: call emergency services.",
            ),
        ),
        GuideCard(
        // https://www.alzheimers.org.uk/about-dementia/types-dementia/symptoms-vascular-dementia (depression, apathy and anxiety are common).
            "slow", "Slower thinking", "Give extra time and break tasks down",
            listOf(
                "Give one step at a time and wait before the next.",
                "Plan rest breaks. Tiredness makes everything harder.",
                "Low mood is common with vascular dementia. Mention it to the doctor.",
            ),
        ),
    ),
    LEWY_BODY to listOf(
        GuideCard(
        // Don't argue, check lighting: https://www.alzheimers.org.uk/about-dementia/stages-and-symptoms/hallucinations
        // Antipsychotic sensitivity in Lewy body dementia: NICE NG97 (https://www.nice.org.uk/guidance/ng97), as cited by NHS trust guidance.
            "seeing", "Seeing things", "If it's not frightening, you don't need to correct it",
            listOf(
                "Check lighting: shadows, patterns and reflections can trigger what they see.",
                "Reassure rather than argue: \"I can't see it, but you're safe.\"",
                "Some medicines, especially certain antipsychotics, can cause severe reactions in Lewy body dementia. Always check with their doctor before anything new.",
            ),
        ),
        GuideCard(
            "fluctuate", "Good hours, bad hours", "Big swings are part of the condition",
            listOf(
                "Plan important things for their clearer times of day.",
                "Log the swings with times. Patterns help the doctor.",
            ),
        ),
        GuideCard(
        // Tell the GP even if unhurt: https://www.alzheimers.org.uk/blog/why-person-dementia-more-likely-have-fall-and-what-can-you-do-help
        // Acting out dreams: https://www.nhs.uk/conditions/dementia-with-lewy-bodies/symptoms/
            "fall", "Falls and stiffness", "Make the home safer",
            listOf(
                "Clear clutter and loose rugs, add night lights and grab rails.",
                "Tell the doctor about every fall, even small ones.",
                "Acting out dreams at night is common. Make the bed area safe.",
            ),
        ),
    ),
    FRONTOTEMPORAL to listOf(
        GuideCard(
        // https://www.nhs.uk/conditions/frontotemporal-dementia/ (impulsive, tactless behaviour; overeating) and
        // https://www.alzheimers.org.uk/about-dementia/types-dementia/frontotemporal-dementia (sweet cravings; sometimes inedible objects).
            "behaviour", "Out-of-character behaviour", "It's the illness, not the person",
            listOf(
                "Tactless or impulsive behaviour comes from changes in the brain, not choice.",
                "Redirect gently rather than confront.",
                "A small card that explains the condition can help in public places.",
            ),
        ),
        GuideCard(
            "snack", "Eating changes", "Cravings and overeating are common",
            listOf(
                "Keep snacks in small portions and out of sight.",
                "Watch for eating too fast or non-food items.",
            ),
        ),
        GuideCard(
            "voice", "Language changes", "Simple words, gestures and pictures",
            listOf(
                "Use short sentences and point to things as you talk.",
                "Give them time to find the word before helping.",
            ),
        ),
    ),
)

fun typeCards(type: DementiaType): List<GuideCard> = when (type) {
    NOT_SURE -> listOf(DIAGNOSIS)
    MIXED -> TYPE_CARDS.getValue(ALZHEIMERS) + TYPE_CARDS.getValue(VASCULAR)
    else -> TYPE_CARDS.getValue(type)
}

/** Default routine seeded on first launch: slot 0 morning, 1 afternoon, 2 evening. Second value is an icon key. */
val DEFAULT_ROUTINE = listOf(
    Triple(0, "meds", "Morning medication"),
    Triple(0, "breakfast", "Breakfast"),
    Triple(1, "water", "Glass of water"),
    Triple(1, "walk", "Short walk or fresh air"),
    Triple(1, "lunch", "Lunch"),
    Triple(2, "dinner", "Dinner"),
    Triple(2, "meds", "Evening medication"),
)
