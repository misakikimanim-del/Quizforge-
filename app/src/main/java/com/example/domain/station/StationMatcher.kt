package com.example.domain.station

import com.example.data.local.entities.StationConceptEntity
import kotlin.math.ceil

data class TextHighlightRange(
    val sectionKey: String,
    val startIndex: Int,
    val endIndex: Int,
    val conceptId: String,
    val isUnsure: Boolean
)

data class ConceptSuggestionResult(
    val concept: StationConceptEntity,
    val suggestedState: ConceptMatchState,
    val matchedPhrase: String?,
    val negationDetected: Boolean,
    val partialMatchOnly: Boolean,
    val matchedUserSnippet: String?,
    val firstTokenOrder: Int,
    val highlightRanges: List<TextHighlightRange>
)

data class StationMatchReport(
    val conceptResults: List<ConceptSuggestionResult>,
    val highlightsBySection: Map<String, List<TextHighlightRange>>,
    val userSequenceConceptIds: List<String>
)

object StationMatcher {

    private val NEGATION_WORDS = setOf(
        "no", "not", "without", "absent", "never", "denies", "denied",
        "negative", "neither", "nor", "dont", "isnt", "wasnt", "werent",
        "wont", "cannot", "cant", "none", "omit", "omitted", "skip", "skipped"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "or", "a", "an", "to", "of", "in", "for", "with", "on", "at", "by", "from", "as", "is", "are"
    )

    private val GENERIC_ACTION_STEMS = setOf(
        "monitor", "check", "give", "assess", "administer", "perform", "obtain",
        "measur", "take", "start", "establish", "review", "treat", "manag", "order"
    )

    private val UK_US_SYNONYM_MAP = mapOf(
        "adrenaline" to "epinephrine",
        "epinephrine" to "epinephrine",
        "adrenalin" to "epinephrine",
        "oedema" to "edema",
        "edema" to "edema",
        "haematoma" to "hematoma",
        "hematoma" to "hematoma",
        "haemoptysis" to "hemoptysis",
        "hemoptysis" to "hemoptysis",
        "haemorrhage" to "hemorrhage",
        "hemorrhage" to "hemorrhage",
        "anaesthetic" to "anesthetic",
        "anaesthetics" to "anesthetic",
        "anesthetic" to "anesthetic",
        "anesthetics" to "anesthetic",
        "ischaemia" to "ischemia",
        "ischemia" to "ischemia",
        "paediatric" to "pediatric",
        "paediatrics" to "pediatric",
        "pediatric" to "pediatric",
        "pediatrics" to "pediatric",
        "hypoglycaemia" to "hypoglycemia",
        "hypoglycemia" to "hypoglycemia",
        "hyperkalaemia" to "hyperkalemia",
        "hyperkalemia" to "hyperkalemia",
        "dyspnoea" to "dyspnea",
        "dyspnea" to "dyspnea",
        "paracetamol" to "acetaminophen",
        "acetaminophen" to "acetaminophen",
        "salbutamol" to "albuterol",
        "albuterol" to "albuterol",
        "frusemide" to "furosemide",
        "furosemide" to "furosemide",
        "synchronised" to "synchroniz",
        "synchronized" to "synchroniz",
        "recognise" to "recogniz",
        "recognize" to "recogniz",
        "generalised" to "generaliz",
        "generalized" to "generaliz",
        "iv" to "intraven",
        "intravenous" to "intraven",
        "im" to "intramuscular",
        "intramuscular" to "intramuscular",
        "o2" to "oxygen",
        "oxygen" to "oxygen",
        "nacl" to "saline",
        "saline" to "saline",
        "bm" to "glucos",
        "sugar" to "glucos",
        "glucose" to "glucos",
        "faint" to "syncope",
        "fainting" to "syncope",
        "blackout" to "syncope",
        "echocardiogram" to "echo",
        "echocardiography" to "echo",
        "echo" to "echo",
        "mcg" to "microgram",
        "ug" to "microgram",
        "micrograms" to "microgram",
        "microgram" to "microgram"
    )

    private data class IndexedToken(
        val raw: String,
        val normalizedStem: String,
        val startIndex: Int,
        val endIndex: Int,
        val globalOrder: Int,
        val sectionKey: String,
        val localIndex: Int
    )

    fun normalizeWord(raw: String): String {
        val cleaned = raw.lowercase()
            .replace("'", "")
            .replace("’", "")
            .replace(Regex("[^a-z0-9]"), "")
        if (cleaned.isEmpty()) return ""
        UK_US_SYNONYM_MAP[cleaned]?.let { mapped ->
            return stemNormalized(mapped)
        }
        return stemNormalized(cleaned)
    }

    private fun stemNormalized(word: String): String {
        if (word.length <= 3) return word
        var w = word
        val suffixes = listOf(
            "ations", "ation", "ising", "izing", "ments", "ment",
            "ities", "ity", "iness", "ness", "ings", "ing",
            "ions", "ion", "ies", "ied", "ed", "ly", "es"
        )
        for (suf in suffixes) {
            if (w.length - suf.length >= 4 && w.endsWith(suf)) {
                w = if (suf == "ies" || suf == "ied") {
                    w.dropLast(suf.length) + "y"
                } else {
                    w.dropLast(suf.length)
                }
                break
            }
        }
        if (w.length >= 5 && w.endsWith("s") && !w.endsWith("ss")) {
            w = w.dropLast(1)
        }
        return w
    }

    fun normalizeTokens(text: String): List<String> {
        return tokenizeWithOffsets(text, sectionKey = "", startGlobalOrder = 0).map { it.normalizedStem }
    }

    private fun tokenizeWithOffsets(
        text: String,
        sectionKey: String,
        startGlobalOrder: Int
    ): List<IndexedToken> {
        val regex = Regex("[A-Za-z0-9]+(?:['’./-][A-Za-z0-9]+)*")
        val tokens = mutableListOf<IndexedToken>()
        var globalOrder = startGlobalOrder
        var localIdx = 0
        for (match in regex.findAll(text)) {
            val raw = match.value
            // Also split slash or hyphen parts if compound (e.g. "20ml/kg", "IV/IO", "30-45")
            val subRegex = Regex("[A-Za-z0-9']+")
            var subOffsetBase = match.range.first
            val subMatches = subRegex.findAll(raw).toList()
            if (subMatches.size > 1 && !raw.contains(".")) {
                for (sub in subMatches) {
                    val stem = normalizeWord(sub.value)
                    if (stem.isNotEmpty()) {
                        tokens.add(
                            IndexedToken(
                                raw = sub.value,
                                normalizedStem = stem,
                                startIndex = subOffsetBase + sub.range.first,
                                endIndex = subOffsetBase + sub.range.last + 1,
                                globalOrder = globalOrder++,
                                sectionKey = sectionKey,
                                localIndex = localIdx++
                            )
                        )
                    }
                }
            } else {
                val stem = normalizeWord(raw)
                if (stem.isNotEmpty()) {
                    tokens.add(
                        IndexedToken(
                            raw = raw,
                            normalizedStem = stem,
                            startIndex = match.range.first,
                            endIndex = match.range.last + 1,
                            globalOrder = globalOrder++,
                            sectionKey = sectionKey,
                            localIndex = localIdx++
                        )
                    )
                }
            }
        }
        return tokens
    }

    fun analyze(
        concepts: List<StationConceptEntity>,
        sectionAnswers: Map<String, String>
    ): StationMatchReport {
        val sectionOrder = sectionAnswers.keys.toList()
        val sectionTokenLists = linkedMapOf<String, List<IndexedToken>>()
        val allTokens = mutableListOf<IndexedToken>()
        var globalCursor = 0

        for (secKey in sectionOrder) {
            val text = sectionAnswers[secKey].orEmpty()
            val secTokens = tokenizeWithOffsets(text, secKey, globalCursor)
            sectionTokenLists[secKey] = secTokens
            allTokens.addAll(secTokens)
            globalCursor += secTokens.size
        }

        val results = concepts.map { concept ->
            matchConcept(concept, allTokens, sectionAnswers)
        }

        val highlightsBySection = results
            .flatMap { it.highlightRanges }
            .groupBy { it.sectionKey }

        val userSeq = results
            .filter { it.suggestedState != ConceptMatchState.NOT_FOUND && it.firstTokenOrder >= 0 }
            .sortedBy { it.firstTokenOrder }
            .map { it.concept.conceptId }

        return StationMatchReport(
            conceptResults = results,
            highlightsBySection = highlightsBySection,
            userSequenceConceptIds = userSeq
        )
    }

    private fun matchConcept(
        concept: StationConceptEntity,
        allTokens: List<IndexedToken>,
        sectionAnswers: Map<String, String>
    ): ConceptSuggestionResult {
        if (allTokens.isEmpty()) {
            return ConceptSuggestionResult(
                concept = concept,
                suggestedState = ConceptMatchState.NOT_FOUND,
                matchedPhrase = null,
                negationDetected = false,
                partialMatchOnly = false,
                matchedUserSnippet = null,
                firstTokenOrder = Int.MAX_VALUE,
                highlightRanges = emptyList()
            )
        }

        val phrases = buildSearchPhrases(concept)

        var bestMatchState = ConceptMatchState.NOT_FOUND
        var bestPhrase: String? = null
        var bestNegated = false
        var bestPartial = false
        var bestMatchedTokens: List<IndexedToken> = emptyList()

        // 1. Exact contiguous stem phrase matches (preferred)
        for (phrase in phrases) {
            val pTokens = tokenizeWithOffsets(phrase, "", 0).map { it.normalizedStem }
            if (pTokens.isEmpty()) continue

            val span = findContiguousMatch(allTokens, pTokens)
            if (span != null) {
                val phraseStartsWithNeg = NEGATION_WORDS.contains(pTokens.first())
                val negated = !phraseStartsWithNeg && hasNegationBefore(allTokens, span.first, window = 3)
                if (!negated) {
                    bestMatchState = ConceptMatchState.FOUND
                    bestPhrase = phrase
                    bestNegated = false
                    bestPartial = false
                    bestMatchedTokens = allTokens.subList(span.first, span.last + 1)
                    break
                } else if (bestMatchState == ConceptMatchState.NOT_FOUND) {
                    bestMatchState = ConceptMatchState.UNSURE
                    bestPhrase = phrase
                    bestNegated = true
                    bestPartial = false
                    bestMatchedTokens = allTokens.subList(span.first, span.last + 1)
                }
            }
        }

        // 2. Proximity / Reworded full-token match (all content stems of a multi-word phrase within 6 tokens)
        if (bestMatchState == ConceptMatchState.NOT_FOUND) {
            for (phrase in phrases) {
                val rawStems = tokenizeWithOffsets(phrase, "", 0)
                    .map { it.normalizedStem }
                    .filter { it !in STOP_WORDS }
                    .distinct()
                val specificStems = rawStems.filter { it !in GENERIC_ACTION_STEMS }
                val contentStems = if (specificStems.size >= 2) specificStems else rawStems
                if (contentStems.size < 2) continue

                val windowHit = findWindowMatch(allTokens, contentStems, maxWindowSize = 7)
                if (windowHit != null) {
                    val negated = hasNegationBefore(allTokens, windowHit.first().globalOrder, window = 3)
                    bestMatchState = if (negated) ConceptMatchState.UNSURE else ConceptMatchState.FOUND
                    bestPhrase = phrase
                    bestNegated = negated
                    bestPartial = false
                    bestMatchedTokens = windowHit
                    if (!negated) break
                }
            }
        }

        // 3. Partial / vague fallback match for multi-word concepts (marks UNSURE)
        if (bestMatchState == ConceptMatchState.NOT_FOUND) {
            val coreStems = tokenizeWithOffsets(concept.concept, "", 0)
                .map { it.normalizedStem }
                .filter { it.length >= 4 && it !in STOP_WORDS }
                .distinct()
            if (coreStems.size >= 2) {
                val hits = allTokens.filter { it.normalizedStem in coreStems }
                val distinctMatchedStems = hits.map { it.normalizedStem }.toSet()
                val threshold = maxOf(2, ceil(coreStems.size * 0.5).toInt())
                if (distinctMatchedStems.size >= threshold ||
                    (coreStems.size == 2 && distinctMatchedStems.size == 1 && !concept.critical && hits.isNotEmpty() && isSpecificMedicalToken(distinctMatchedStems.first()))
                ) {
                    val firstHit = hits.first()
                    val negated = hasNegationBefore(allTokens, firstHit.globalOrder, window = 3)
                    bestMatchState = ConceptMatchState.UNSURE
                    bestPhrase = distinctMatchedStems.joinToString(" ")
                    bestNegated = negated
                    bestPartial = true
                    bestMatchedTokens = listOf(firstHit)
                }
            }
        }

        if (bestMatchState == ConceptMatchState.NOT_FOUND) {
            return ConceptSuggestionResult(
                concept = concept,
                suggestedState = ConceptMatchState.NOT_FOUND,
                matchedPhrase = null,
                negationDetected = false,
                partialMatchOnly = false,
                matchedUserSnippet = null,
                firstTokenOrder = Int.MAX_VALUE,
                highlightRanges = emptyList()
            )
        }

        val isUnsure = bestMatchState == ConceptMatchState.UNSURE
        val ranges = mergeHighlights(bestMatchedTokens, concept.conceptId, isUnsure)
        val firstTok = bestMatchedTokens.minByOrNull { it.globalOrder }
        val snippet = firstTok?.let { extractSurroundingValueSnippet(sectionAnswers[it.sectionKey].orEmpty(), it) }

        return ConceptSuggestionResult(
            concept = concept,
            suggestedState = bestMatchState,
            matchedPhrase = bestPhrase,
            negationDetected = bestNegated,
            partialMatchOnly = bestPartial,
            matchedUserSnippet = snippet,
            firstTokenOrder = firstTok?.globalOrder ?: Int.MAX_VALUE,
            highlightRanges = ranges
        )
    }

    private fun isSpecificMedicalToken(stem: String): Boolean {
        val genericWords = setOf(
            "check", "assess", "give", "patient", "plan", "escalate", "explain",
            "history", "pain", "test", "review", "monitor", "fluid", "medication", "therapy"
        )
        return stem.length >= 6 && stem !in genericWords
    }

    private fun buildSearchPhrases(concept: StationConceptEntity): List<String> {
        val synonymList = concept.synonyms
            .split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val splitFromTitle = concept.concept
            .split("&", ",", "/", "(", ")", "+", ";")
            .map { it.trim() }
            .filter { it.length >= 3 }
        return (listOf(concept.concept) + synonymList + splitFromTitle).distinct()
    }

    private fun findContiguousMatch(allTokens: List<IndexedToken>, phraseStems: List<String>): IntRange? {
        if (phraseStems.isEmpty() || allTokens.size < phraseStems.size) return null
        val maxStart = allTokens.size - phraseStems.size
        for (start in 0..maxStart) {
            val sec = allTokens[start].sectionKey
            var matched = true
            for (j in phraseStems.indices) {
                val tok = allTokens[start + j]
                if (tok.sectionKey != sec || tok.normalizedStem != phraseStems[j]) {
                    matched = false
                    break
                }
            }
            if (matched) {
                return start..(start + phraseStems.lastIndex)
            }
        }
        return null
    }

    private fun findWindowMatch(
        allTokens: List<IndexedToken>,
        targetStems: List<String>,
        maxWindowSize: Int
    ): List<IndexedToken>? {
        val targetSet = targetStems.toSet()
        for (i in allTokens.indices) {
            if (allTokens[i].normalizedStem !in targetSet) continue
            val sec = allTokens[i].sectionKey
            val end = minOf(allTokens.lastIndex, i + maxWindowSize - 1)
            val windowTokens = mutableListOf<IndexedToken>()
            val foundStems = mutableSetOf<String>()
            for (k in i..end) {
                if (allTokens[k].sectionKey != sec) break
                if (allTokens[k].normalizedStem in targetSet) {
                    windowTokens.add(allTokens[k])
                    foundStems.add(allTokens[k].normalizedStem)
                    if (foundStems.size == targetSet.size) {
                        return windowTokens
                    }
                }
            }
        }
        return null
    }

    private fun hasNegationBefore(
        allTokens: List<IndexedToken>,
        matchStartGlobalIndex: Int,
        window: Int
    ): Boolean {
        if (matchStartGlobalIndex <= 0) return false
        val targetSection = allTokens[matchStartGlobalIndex].sectionKey
        val start = maxOf(0, matchStartGlobalIndex - window)
        for (idx in start until matchStartGlobalIndex) {
            val tok = allTokens[idx]
            if (tok.sectionKey != targetSection) continue
            val rawLower = tok.raw.lowercase().replace("'", "").replace("’", "")
            if (rawLower in NEGATION_WORDS || tok.normalizedStem in NEGATION_WORDS) {
                return true
            }
        }
        return false
    }

    private fun mergeHighlights(
        tokens: List<IndexedToken>,
        conceptId: String,
        isUnsure: Boolean
    ): List<TextHighlightRange> {
        if (tokens.isEmpty()) return emptyList()
        return tokens.groupBy { it.sectionKey }.mapNotNull { (secKey, secToks) ->
            val sorted = secToks.sortedBy { it.startIndex }
            val minStart = sorted.first().startIndex
            val maxEnd = sorted.last().endIndex
            if (maxEnd - minStart <= 80) {
                TextHighlightRange(secKey, minStart, maxEnd, conceptId, isUnsure)
            } else {
                TextHighlightRange(secKey, sorted.first().startIndex, sorted.first().endIndex, conceptId, isUnsure)
            }
        }
    }

    private fun extractSurroundingValueSnippet(text: String, anchor: IndexedToken): String? {
        if (text.isBlank()) return null
        val start = maxOf(0, anchor.startIndex - 24)
        val end = minOf(text.length, anchor.endIndex + 32)
        val rawWindow = text.substring(start, end)
            .replace('\n', ' ')
            .trim()
        val hasNumeric = rawWindow.any { it.isDigit() }
        return if (hasNumeric) rawWindow else anchor.raw
    }
}
