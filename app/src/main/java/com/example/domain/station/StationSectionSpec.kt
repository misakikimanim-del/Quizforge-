package com.example.domain.station

import com.example.data.local.entities.StationEntity

enum class StationType(
    val id: String,
    val label: String,
    val sections: List<String>,
    val defaultGuidedHint: String
) {
    EMERGENCY(
        id = "Emergency",
        label = "Emergency",
        sections = listOf("Assess", "Act", "Escalate/Explain"),
        defaultGuidedHint = "Think: ABCDE, immediate life-saving treatment + doses, reassess & escalate."
    ),
    HISTORY(
        id = "History",
        label = "History",
        sections = listOf("History", "Differentials", "Plan"),
        defaultGuidedHint = "Think: presenting symptom screen, red flags, ICE, top 3 differentials & bedside/imaging plan."
    ),
    EXAM(
        id = "Exam",
        label = "Exam",
        sections = listOf("Introduce/Prepare", "Examine", "Present"),
        defaultGuidedHint = "Think: WIPE + position, peripheral-to-central systematic exam, dynamic manoeuvres & structured summary."
    ),
    DATA(
        id = "Data",
        label = "Data",
        sections = listOf("Interpret", "Diagnose", "Act"),
        defaultGuidedHint = "Think: systematic reading with normal ranges, primary diagnosis + mimics, immediate management."
    ),
    COMMUNICATION(
        id = "Communication",
        label = "Communication",
        sections = listOf("Opening", "Explore", "Explain/Close"),
        defaultGuidedHint = "Think: check baseline & warning shot, plain-language chunking, ICE/empathy, teach-back & safety net."
    ),
    PROCEDURE(
        id = "Procedure",
        label = "Procedure",
        sections = listOf("Prepare", "Perform", "Safety/Close"),
        defaultGuidedHint = "Think: consent, contraindications & kit, aseptic step-by-step technique, sharps/complications & documentation."
    ),
    PRESENTATION(
        id = "Presentation",
        label = "Presentation",
        sections = listOf("Summary", "Assessment", "Plan"),
        defaultGuidedHint = "Think: SBAR — concise situation/summary, objective findings & differentials, urgent actionable plan."
    );

    companion object {
        fun fromString(raw: String?): StationType {
            val cleaned = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.id.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true) ||
                    it.name.equals(cleaned, ignoreCase = true)
            } ?: EMERGENCY
        }

        fun sectionsFor(station: StationEntity): List<String> =
            fromString(station.stationType).sections
    }
}

enum class StationSupportMode(
    val id: String,
    val label: String,
    val description: String,
    val timeDeltaSec: Int
) {
    GUIDED(
        id = "GUIDED",
        label = "Guided",
        description = "Section prompts shown • 6 min",
        timeDeltaSec = 60
    ),
    STANDARD(
        id = "STANDARD",
        label = "Standard",
        description = "Headings only • 5 min",
        timeDeltaSec = 0
    ),
    EXAM(
        id = "EXAM",
        label = "Exam",
        description = "Single blank box • 5 min",
        timeDeltaSec = 0
    ),
    PRESSURE(
        id = "PRESSURE",
        label = "Pressure",
        description = "4 min + mid-station twist",
        timeDeltaSec = -60
    );

    fun durationSecondsFor(station: StationEntity): Int {
        val baseSec = (station.timeLimitMin.coerceIn(1, 20) * 60)
        return (baseSec + timeDeltaSec).coerceAtLeast(120)
    }

    companion object {
        const val SINGLE_BOX_KEY = "Full Response"

        fun fromId(id: String?): StationSupportMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STANDARD
    }
}

enum class ConceptMatchState(val id: String, val label: String) {
    FOUND("FOUND", "Found"),
    NOT_FOUND("NOT_FOUND", "Not found"),
    UNSURE("UNSURE", "Unsure");

    fun nextCycled(): ConceptMatchState = when (this) {
        FOUND -> NOT_FOUND
        NOT_FOUND -> UNSURE
        UNSURE -> FOUND
    }
}

enum class StationBand(val id: String, val label: String) {
    PASS("PASS", "Pass"),
    BORDERLINE("BORDERLINE", "Borderline"),
    FAIL("FAIL", "Fail")
}
