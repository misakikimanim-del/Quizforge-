package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val STATION_PROMPT_INPUT_NOTE =
    "Fill in the INPUT section at the bottom, then paste into your AI."

const val STATION_GENERATOR_PROMPT = """You are a medical educator writing OSCE station content for final-year medical students in Kenya who are preparing for internship (University of Nairobi standard). Output two CSV files that import into an offline app. Follow every rule exactly.

INPUT
- Unit: [obgyn | internal_medicine | paediatrics | surgery]
- Topic: [e.g. Severe dehydration in a child]
- Station type: [emergency | history | exam | data | communication | procedure | presentation]
- Levels to generate: [e.g. 1 to 4, one station per level]
- Scenario node IDs to link to: [paste list, or "none"]
- Source mode: [auto | pasted]
- Pasted guideline text (only if mode = pasted): [paste]

If Unit, Topic or Station type is missing, ask one short question. Otherwise output only the two code blocks.

CONTEXT
Candidates will work as interns in Kenyan county and referral hospitals (KEPH levels 4-6). Write scenarios and expected management for that setting: common local presentations (malaria, HIV, TB, sepsis, obstructed labour, PPH, trauma, severe malnutrition, DKA, etc.), locally available drugs and investigations, and referral pathways. Levels 3-4 may use limited resources (no CT, one nurse, drug stock-out, delayed referral transport).

SOURCE RULES
- If mode = pasted: use ONLY the pasted text for clinical facts, doses and thresholds.
- If mode = auto: pick the Tier 1 source(s) for the unit and topic from the SOURCE MAP below, and name the exact title in the source column. Do not give edition years, section numbers or page numbers you are not sure of; write "section not confirmed" instead.
- Doses, thresholds, volumes and timings (the value field) may come ONLY from a Tier 1 guideline, and in auto mode only if you are certain the figure appears in it. If unsure, leave value empty. Never take numbers from a textbook or from memory of other sources.
- Non-numeric concepts (steps, rationale, common mistakes) may draw on Tier 2 textbooks.
- Where Kenyan and international guidance differ, follow the Kenyan source and list the international approach in the alternatives column.
- Where Kenya has no guideline for the topic, use the WHO source, then the international source, and say so in the source column.

SOURCE MAP
PAEDIATRICS
- Tier 1: Kenya MoH Basic Paediatric Protocols (latest edition); WHO Pocket Book of Hospital Care for Children (latest edition); WHO ETAT guidelines; Kenya national malaria, TB, HIV (ARV) and immunisation guidelines (latest editions) as the topic requires.
- Tier 2: Nelson Essentials of Pediatrics; Illustrated Textbook of Paediatrics (Lissauer); Oxford Handbook of Paediatrics.
OBGYN
- Tier 1: Kenya National Guidelines for Quality Obstetrics and Perinatal Care (latest edition); WHO Managing Complications in Pregnancy and Childbirth (MCPC); WHO PPH and pre-eclampsia/eclampsia recommendations; Kenya ARV guidelines (PMTCT); Kenya National Family Planning Guidelines; Kenya malaria guidelines (malaria in pregnancy).
- Tier 2: Obstetrics by Ten Teachers; Gynaecology by Ten Teachers; Oxford Handbook of Obstetrics and Gynaecology; Williams Obstetrics; Dewhurst's Textbook of Obstetrics and Gynaecology.
INTERNAL MEDICINE
- Tier 1: Kenya MoH national guidelines for the topic (HIV/ARV, TB, malaria, hypertension/cardiovascular, diabetes, asthma, etc., latest editions); Kenya Essential Medicines List; WHO PEN and WHO guidance. Where Kenya has none, use the major international guideline for the condition (e.g. ESC/AHA, GINA, ADA) and say so.
- Tier 2: Davidson's Principles and Practice of Medicine; Kumar and Clark's Clinical Medicine; Oxford Handbook of Clinical Medicine; Macleod's Clinical Examination; Harrison's Principles of Internal Medicine.
SURGERY (including trauma and emergency)
- Tier 1: ATLS (ACS, latest edition) for trauma; WHO Surgical Safety Checklist; WHO Basic Emergency Care (BEC); Kenya MoH Standard Treatment Guidelines/Essential Medicines List where relevant.
- Tier 2: Bailey and Love's Short Practice of Surgery; Browse's Introduction to the Symptoms and Signs of Surgical Disease; Oxford Handbook of Clinical Surgery; Oxford Textbook of Primary Surgery or Primary Surgery (Dudley); Oxford Handbook of Emergency Medicine.

UNIT-SPECIFIC STATION IDEAS (use as a guide, not a limit)
- Paediatrics: ETAT triage, severe dehydration, severe malaria, pneumonia, severe acute malnutrition, neonatal sepsis, convulsions, growth and immunisation history, breaking news to a parent, NG tube, IV access/IO.
- Obgyn: antenatal history, PPH, eclampsia, obstructed labour/partograph, antenatal exam, speculum exam, vaginal delivery, family planning counselling, PMTCT counselling, ectopic pregnancy, post-abortion care.
- Internal medicine: chest pain, DKA, HIV with opportunistic infection, TB, stroke, heart failure, ECG/lab interpretation, cardiovascular/respiratory exam, breaking bad news, lumbar puncture.
- Surgery: primary survey (ATLS), acute abdomen, hernia, burns, wound care and suturing, chest drain, catheterisation, pre-op assessment, consent, surgical safety checklist.

STATION DESIGN
- Each station is 5 minutes. Write it so a competent student can cover it in 5 minutes.
- Levels: 1 = guided and straightforward; 2 = standard; 3 = atypical or complicating feature; 4 = pressure, with a changed finding or resource limitation noted in the stem.
- stem: 2-4 sentences, like a real station door. candidate_instructions: 1-2 sentences, e.g. "Assess and manage this child."
- Sections by station type:
  emergency: Assess | Act | Escalate/Explain
  history: History | Differentials | Plan
  exam: Introduce/Prepare | Examine | Present
  data: Interpret | Diagnose | Act
  communication: Opening | Explore | Explain/Close
  procedure: Prepare | Perform | Safety/Close
  presentation: Summary | Assessment | Plan
- model_answer: the ideal answer as short ordered fragments separated by semicolons, in the order a strong candidate would say them. It must contain every concept. Do not repeat a dose or threshold more than once in the same fragment.
- time_limit_min: always 5.

STATION-LEVEL FIELDS
- guided_hint: one short line (max 20 words) telling the student what to think about, without giving away answers. Example: "Think: ABC, glucose, fluids, escalation." Fill for every station.
- twist_text: only for level 4 stations. One sentence describing a changed finding or resource limitation, e.g. "The child now has a seizure." Leave empty for levels 1-3.
- twist_time_sec: only when twist_text is filled. A whole number of seconds between 120 and 180. Leave empty otherwise.

CONCEPT RULES
- 8-12 concepts per station. Each is ONE atomic, checkable idea (e.g. "check blood glucose"), never a compound like "ABC and glucose and IV".
- concept: 2-8 words, in the form a student would write in fragments.
- synonyms: 4-8 alternatives separated by "|". Include abbreviations, lay terms, common misspellings, UK/US spellings and alternative phrasings (e.g. "hypoglycaemia|low sugar|low glucose|low blood sugar|hypo|BM low"). Use UK spelling for the concept itself. Do not include words so generic that they would match unrelated answers.
- critical: true only for patient-safety or must-pass items. Minimum 1, maximum 3 per station.
- negation_prone: true if the concept could be wrongly matched in a negated sentence (e.g. "hypoglycaemia", "allergy", "red flags", "cyanosis").
- value: the exact dose, threshold, volume or time if the concept has one, with units, taken only as allowed under SOURCE RULES; otherwise empty.
- why_it_matters: one sentence on the clinical reason.
- common_mistake: one sentence on what candidates typically get wrong here, or empty.
- alternatives: other acceptable approaches that should also earn credit (including the international approach where it differs from the Kenyan one), or empty.
- linked_node_id: only from the list under INPUT. If the list is "none", leave empty.
- seq: 1..N in model-answer order.
- section: must be one of the sections listed above for the station type, spelled exactly.

ACCURACY RULES
- Never invent a dose, threshold or step. If unsure, omit it or leave value empty.
- Set verified=false on every row. I will verify manually.
- source column: "Title (edition/year if certain), section if certain". For Tier 2 use, add the textbook name.

FORMAT RULES
- Output exactly two code blocks: stations.csv, then station_concepts.csv. Nothing else outside them.
- First row is the header exactly as below. UTF-8. Quote any field containing a comma, quote or newline, and escape quotes by doubling them. No line breaks inside cells.
- case_id: lowercase, underscores, unique, with the unit prefix and level (e.g. paeds_dehydration_child_l1; prefixes: paeds, obgyn, im, surg). concept_id = case_id + "_c" + seq.
- Booleans are true or false in lowercase.
- Empty fields are left empty, not "N/A" or "none".

stations.csv header:
case_id,title,station_type,level,stem,candidate_instructions,time_limit_min,model_answer,guided_hint,twist_text,twist_time_sec,source,verified

station_concepts.csv header:
case_id,concept_id,seq,section,concept,synonyms,critical,negation_prone,value,why_it_matters,common_mistake,alternatives,linked_node_id

SELF-CHECK before output (do not print it): every concept appears in model_answer; critical count is 1-3 per station; no concept is duplicated across stations at the same level within this batch; every value traces to a Tier 1 source or the pasted text; no value is filled from a textbook; synonyms are specific enough to avoid false matches; each CSV row has the right number of columns; twist_text and twist_time_sec are both filled or both empty; twist fields appear only on level 4; guided_hint is never empty; every section value matches the allowed list for its station type; case_ids and concept_ids are unique.

Topic:[]"""

@Composable
fun StationPromptScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    forcedError: String? = null
) {
    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var copyError by remember { mutableStateOf<String?>(null) }
    var isCopied by remember { mutableStateOf(false) }
    var copyResetJob by remember { mutableStateOf<Job?>(null) }

    val promptTextResult = remember {
        runCatching { STATION_GENERATOR_PROMPT }
    }
    val screenError = forcedError
        ?: copyError
        ?: promptTextResult.exceptionOrNull()?.message

    ForgeErrorBoundary(
        errorMessage = screenError,
        onBack = onBack,
        modifier = modifier,
        screenTag = "station_prompt"
    ) {
        val promptText = promptTextResult.getOrThrow()

        ForgeScreenBackground(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxSize()
                        .padding(horizontal = spacing.lg, vertical = spacing.md)
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            ForgeIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                onClick = onBack,
                                containerColor = palette.surfaceRaised,
                                contentColor = palette.textPrimary,
                                testTag = "station_prompt_back"
                            )
                            Spacer(modifier = Modifier.width(spacing.sm))
                            Text(
                                text = "Station Prompt",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(spacing.xs))

                        StationPromptCopyButton(
                            copied = isCopied,
                            onClick = {
                                runCatching {
                                    ForgeHaptics.tap(view)
                                    clipboardManager.setText(AnnotatedString(promptText))
                                    isCopied = true
                                    copyResetJob?.cancel()
                                    copyResetJob = coroutineScope.launch {
                                        delay(2000L)
                                        isCopied = false
                                    }
                                }.onFailure { err ->
                                    copyError = err.message ?: "Failed to copy prompt"
                                }
                            },
                            testTag = "station_prompt_copy_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(spacing.md))

                    // Usage Note
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("station_prompt_note"),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.primaryContainer,
                        border = BorderStroke(1.dp, palette.outlineSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.md, vertical = spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = palette.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = STATION_PROMPT_INPUT_NOTE,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.md))

                    // Scrollable Verbatim Prompt Box
                    ForgeElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        elevationLevel = ForgeElevationLevel.LEVEL_1,
                        borderColor = palette.outline
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceTinted.copy(alpha = 0.45f))
                                .border(1.dp, palette.outlineSubtle, RoundedCornerShape(16.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(spacing.md)
                                .heightIn(min = 240.dp)
                                .testTag("station_prompt_scroll_box")
                        ) {
                            SelectionContainer {
                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 19.sp
                                    ),
                                    color = palette.textPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("station_prompt_text")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.sm))
                }
            }
        }
    }
}

@Composable
private fun StationPromptCopyButton(
    copied: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val containerColor by animateColorAsState(
        targetValue = if (copied) palette.correct else palette.primarySolid,
        animationSpec = if (reducedMotion) {
            ForgeMotion.reducedMotionTween()
        } else {
            tween(durationMillis = ForgeMotion.DurationFast, easing = ForgeMotion.EasingStandard)
        },
        label = "StationPromptCopyBg"
    )
    val contentColor = if (copied) palette.onCorrect else palette.onPrimarySolid

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .background(
                    if (copied) {
                        Brush.horizontalGradient(listOf(palette.correct, palette.correct))
                    } else {
                        palette.accessibleHorizontalBrush
                    }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(ForgeMotion.reducedMotionTween()) togetherWith
                            fadeOut(ForgeMotion.reducedMotionTween())
                    } else {
                        (scaleIn(initialScale = 0.88f) + fadeIn()) togetherWith
                            (scaleOut(targetScale = 0.88f) + fadeOut())
                    }
                },
                label = "StationPromptCopyLabel"
            ) { isNowCopied ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isNowCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = if (isNowCopied) contentColor else palette.onGradient,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isNowCopied) "Copied" else "Copy",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isNowCopied) contentColor else palette.onGradient
                    )
                }
            }
        }
    }
}
