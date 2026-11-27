package com.example.data.model

enum class LearningTab(val labelVi: String) {
    LISTENING("Luyện nghe"),
    SPEAKING("Luyện nói"),
    GRAMMAR("Ngữ pháp")
}

enum class ProficiencyLevel(
    val labelVi: String,
    val cefrTag: String,
    val promptDescription: String
) {
    BASIC(
        labelVi = "Cơ bản",
        cefrTag = "A2",
        promptDescription = "Beginner/Elementary (CEFR A2): clear everyday vocabulary, concise sentences, moderate pace"
    ),
    INTERMEDIATE(
        labelVi = "Trung cấp",
        cefrTag = "B1-B2",
        promptDescription = "Intermediate (CEFR B1-B2): natural workplace and international communication idioms, polite phrasing"
    ),
    ADVANCED(
        labelVi = "Nâng cao",
        cefrTag = "C1",
        promptDescription = "Upper-Intermediate/Advanced (CEFR C1): nuanced diplomacy, professional collocations, complex structures"
    )
}

enum class SpeechAccent(
    val labelVi: String,
    val shortTag: String,
    val languageTag: String
) {
    US("Anh - Mỹ", "US", "en-US"),
    UK("Anh - Anh", "UK", "en-GB")
}

data class CurriculumUnit(
    val id: String,
    val code: String,
    val titleVi: String,
    val subtitleEn: String,
    val contextPrompt: String,
    val focusKeywords: List<String>
)

object CurriculumCatalog {
    val units: List<CurriculumUnit> = listOf(
        CurriculumUnit(
            id = "unit_1",
            code = "Unit 1",
            titleVi = "Giao tiếp xã giao",
            subtitleEn = "Socializing & Small Talk",
            contextPrompt = "Making first impressions, introducing yourself and colleagues, polite small talk at international networking events, breaking the ice.",
            focusKeywords = listOf("networking", "first impression", "keep in touch", "icebreaker", "polite introduction")
        ),
        CurriculumUnit(
            id = "unit_2",
            code = "Unit 2",
            titleVi = "Môi trường công sở",
            subtitleEn = "Workplace Communication",
            contextPrompt = "Daily office collaboration, scheduling meetings, polite requests and follow-ups, giving status updates, teamwork across time zones.",
            focusKeywords = listOf("deadline", "follow up", "reschedule", "action items", "collaborate")
        ),
        CurriculumUnit(
            id = "unit_3",
            code = "Unit 3",
            titleVi = "Hội thảo & Thuyết trình",
            subtitleEn = "Meetings & Presentations",
            contextPrompt = "Structuring a clear presentation, signposting transitions, handling Q&A professionally, chairing international seminars.",
            focusKeywords = listOf("move on to", "key takeaway", "clarify", "agenda", "Q&A session")
        ),
        CurriculumUnit(
            id = "unit_4",
            code = "Unit 4",
            titleVi = "Văn hóa & Hội nhập",
            subtitleEn = "Cross-Cultural Integration",
            contextPrompt = "Bridging cultural differences, international etiquette, sharing Vietnamese culture abroad, adapting communication styles in multicultural teams.",
            focusKeywords = listOf("etiquette", "cultural awareness", "hospitality", "perspective", "mutual respect")
        ),
        CurriculumUnit(
            id = "unit_5",
            code = "Unit 5",
            titleVi = "Du lịch & Giao thông",
            subtitleEn = "Travel & Mobility",
            contextPrompt = "Airport check-in and immigration, hotel requests, asking for directions, handling flight delays and business travel logistics.",
            focusKeywords = listOf("boarding pass", "itinerary", "transfer", "reservation", "delayed flight")
        ),
        CurriculumUnit(
            id = "unit_6",
            code = "Unit 6",
            titleVi = "Đàm phán & Hợp tác",
            subtitleEn = "Negotiation & Partnerships",
            contextPrompt = "Expressing opinions diplomatically, reaching win-win compromises, agreeing and politely disagreeing with international partners.",
            focusKeywords = listOf("compromise", "proposal", "mutual benefit", "terms", "counter-offer")
        )
    )
}
