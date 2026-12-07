package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeIconButton
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeMotion
import com.example.ui.theme.ForgeTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.forgeElevation
import com.example.ui.theme.forgePressFeedback
import com.example.ui.theme.forgeStaggeredEntrance
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val CSV_SAMPLE_TEMPLATE = """question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6,explanation
"A 54-year-old male with acute chest pain is diagnosed with STEMI. Which drug is contraindicated with nitrates?","single","b",4,"Aspirin","Sildenafil","Metoprolol","Atorvastatin","","","Phosphodiesterase-5 inhibitors like sildenafil cause life-threatening refractory hypotension when co-administered with organic nitrates."
"Which of the following are classic triad findings in aortic stenosis?","multi","a, c, d",4,"Angina","Hypotension","Syncope","Dyspnea","","","The classic triad of severe aortic stenosis consists of Angina, Syncope, and Dyspnea (mnemonic: SAD)."
"Which bacteria are Gram-positive cocci in clusters?","single","a",4,"Staphylococcus aureus","Streptococcus pneumoniae","Escherichia coli","Pseudomonas aeruginosa","","","""""

const val AI_MASTER_PROMPT = """You are an expert quiz and flashcard formatter for the QuizForge study app. Convert the provided study notes, textbook excerpts, or questions into an RFC-4180 compliant CSV that QuizForge can parse seamlessly.

### CSV STRUCTURE SPECIFICATION (11 COLUMNS):
1. Exact Header Row:
question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6,explanation

2. Column Specifications:
- question: Full question prompt or medical clinical vignette. Enclose in double quotes if it contains commas, quotes, or newlines. Any internal quote must be escaped as two double quotes ("").
- type: Either "single" (single correct answer) or "multi" (multiple correct answers).
- correct_answers: The lowercase letter(s) of the correct choice(s) in double quotes, e.g. "a" or "a, c".
- option_count: Integer representing total number of choices (4 or 6).
- opt_1 through opt_6: Choice text. Double-quoted when it contains commas/units/punctuation. When option_count is 4, opt_5 and opt_6 are present but empty.
- explanation: 11th column. Detailed educational reasoning/explanation shown to the student after answering (regardless of right or wrong). Enclose in double quotes, internal quotes escaped as "". Optional/can be empty ("") for questions without an explanation.

3. Output Formatting:
- Provide ONLY the raw CSV text inside a single ```csv code block.
- Do not include greetings, explanations, or conversational text outside the code block.
- Ensure all question types correspond with the correct number of answers (single = 1 answer; multi = 2+ answers).

### STUDY MATERIAL / QUESTIONS TO CONVERT:
[Paste your study material, notes, or raw questions here]"""

@Composable
fun UploadInstructionsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing
    val reducedMotion = LocalReducedMotion.current

    var isPromptExpanded by rememberSaveable { mutableStateOf(false) }
    var isRulesExpanded by rememberSaveable { mutableStateOf(false) }

    var isPromptCopied by remember { mutableStateOf(false) }
    var isTemplateCopied by remember { mutableStateOf(false) }
    var promptCopyJob by remember { mutableStateOf<Job?>(null) }
    var templateCopyJob by remember { mutableStateOf<Job?>(null) }

    val rulesChevronRotation by animateFloatAsState(
        targetValue = if (isRulesExpanded) 180f else 0f,
        animationSpec = if (reducedMotion) ForgeMotion.reducedMotionTween() else ForgeMotion.snappySpring(),
        label = "RulesChevron"
    )

    ForgeScreenBackground(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ForgeIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        containerColor = palette.surfaceRaised,
                        contentColor = palette.textPrimary,
                        testTag = "upload_instructions_back"
                    )
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(
                        text = "Upload Instructions",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // 3-Step Visual Workflow Header
                ForgeElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .forgeStaggeredEntrance(index = 0)
                        .testTag("upload_steps_header"),
                    elevationLevel = ForgeElevationLevel.LEVEL_1,
                    borderColor = palette.outline
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "3 Quick Steps to Build a Deck",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val horizontalSteps = maxWidth >= 560.dp
                            val steps = listOf(
                                Triple(
                                    "1) Copy the master prompt",
                                    Icons.Default.ContentCopy,
                                    palette.primaryContainer to palette.onPrimaryContainer
                                ),
                                Triple(
                                    "2) Paste it into ChatGPT/Gemini/Claude with your notes",
                                    Icons.Default.AutoAwesome,
                                    palette.xpGoldContainer to palette.xpGold
                                ),
                                Triple(
                                    "3) Import the CSV in QuizForge",
                                    Icons.Default.UploadFile,
                                    palette.correctContainer to palette.correct
                                )
                            )

                            if (horizontalSteps) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    steps.forEach { (stepText, stepIcon, colors) ->
                                        StepTile(
                                            text = stepText,
                                            icon = stepIcon,
                                            badgeBg = colors.first,
                                            badgeTint = colors.second,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    steps.forEach { (stepText, stepIcon, colors) ->
                                        StepTile(
                                            text = stepText,
                                            icon = stepIcon,
                                            badgeBg = colors.first,
                                            badgeTint = colors.second,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // AI Master Prompt Card (collapsed to ~8 lines with smooth toggle + morphing Copy button)
                ForgeElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .forgeStaggeredEntrance(index = 1),
                    elevationLevel = ForgeElevationLevel.LEVEL_2,
                    borderColor = palette.primarySolid.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.padding(spacing.md)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.xpGoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.xpGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "AI Master Prompt",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Generates an RFC-4180 CSV ready for QuizForge",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Code-style monospace preview container
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceTinted)
                                .border(1.dp, palette.hairlineBorderBrush, RoundedCornerShape(14.dp))
                                .animateContentSize(
                                    animationSpec = if (reducedMotion) {
                                        ForgeMotion.reducedMotionTween()
                                    } else {
                                        ForgeMotion.snappySpring()
                                    }
                                )
                                .padding(14.dp)
                        ) {
                            Text(
                                text = AI_MASTER_PROMPT,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = palette.textPrimary,
                                maxLines = if (isPromptExpanded) Int.MAX_VALUE else 8,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("master_prompt_preview_text")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { isPromptExpanded = !isPromptExpanded }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("toggle_master_prompt_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPromptExpanded) "Show less" else "Show full prompt",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentText
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isPromptExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.accentText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        MorphingCopyButton(
                            defaultLabel = "Copy Master Prompt",
                            copiedLabel = "Copied",
                            isCopied = isPromptCopied,
                            usePrimaryGradient = true,
                            onClick = {
                                clipboardManager.setText(AnnotatedString(AI_MASTER_PROMPT))
                                ForgeHaptics.confirm(view)
                                isPromptCopied = true
                                Toast.makeText(context, "Master prompt copied to clipboard!", Toast.LENGTH_SHORT).show()
                                promptCopyJob?.cancel()
                                promptCopyJob = coroutineScope.launch {
                                    delay(2000L)
                                    isPromptCopied = false
                                }
                            },
                            testTag = "copy_master_prompt_button"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // Sample CSV Template Card (horizontal scroll without wrapping/clipping + morphing Copy button)
                ForgeElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .forgeStaggeredEntrance(index = 2),
                    elevationLevel = ForgeElevationLevel.LEVEL_1
                ) {
                    Column(modifier = Modifier.padding(spacing.md)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TableChart,
                                    contentDescription = null,
                                    tint = palette.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "CSV Sample Template",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Swipe horizontally to inspect full rows",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceTinted)
                                .border(1.dp, palette.outline, RoundedCornerShape(12.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = CSV_SAMPLE_TEMPLATE,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                softWrap = false,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("csv_sample_preview_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        MorphingCopyButton(
                            defaultLabel = "Copy Sample CSV Template",
                            copiedLabel = "Copied",
                            isCopied = isTemplateCopied,
                            usePrimaryGradient = false,
                            onClick = {
                                clipboardManager.setText(AnnotatedString(CSV_SAMPLE_TEMPLATE))
                                ForgeHaptics.confirm(view)
                                isTemplateCopied = true
                                Toast.makeText(context, "CSV template copied!", Toast.LENGTH_SHORT).show()
                                templateCopyJob?.cancel()
                                templateCopyJob = coroutineScope.launch {
                                    delay(2000L)
                                    isTemplateCopied = false
                                }
                            },
                            testTag = "copy_sample_csv_template_button"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // 11 Expected CSV Columns (Compact rows with colour-coded column name chips)
                ForgeElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .forgeStaggeredEntrance(index = 3),
                    elevationLevel = ForgeElevationLevel.LEVEL_1
                ) {
                    Column(modifier = Modifier.padding(spacing.md)) {
                        Text(
                            text = "Expected Columns (11 Columns)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Include all 11 header columns in this exact order.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val columns = listOf(
                            ColumnSpec("question", "Text (double-quoted, \"\" for quotes) • Clinical stem", palette.primaryContainer, palette.onPrimaryContainer),
                            ColumnSpec("type", "'single' or 'multi'", palette.xpGoldContainer, palette.xpGold),
                            ColumnSpec("correct_answers", "Double-quoted letters: \"a\" or \"a, c\"", palette.correctContainer, palette.correct),
                            ColumnSpec("option_count", "4 or 6 active choices", palette.streakFlameContainer, palette.streakFlame),
                            ColumnSpec("opt_1", "Choice A text", palette.surfaceTinted, palette.accentText),
                            ColumnSpec("opt_2", "Choice B text", palette.surfaceTinted, palette.accentText),
                            ColumnSpec("opt_3", "Choice C text", palette.surfaceTinted, palette.accentText),
                            ColumnSpec("opt_4", "Choice D text", palette.surfaceTinted, palette.accentText),
                            ColumnSpec("opt_5", "Choice E (empty if option_count = 4)", palette.surfaceTinted, palette.textSecondary),
                            ColumnSpec("opt_6", "Choice F (empty if option_count = 4)", palette.surfaceTinted, palette.textSecondary),
                            ColumnSpec("explanation", "Optional post-answer rationale (empty \"\" allowed)", palette.correctContainer, palette.correct)
                        )

                        columns.forEachIndexed { idx, spec ->
                            ColumnSpecRow(spec = spec)
                            if (idx < columns.lastIndex) {
                                HorizontalDivider(
                                    color = palette.outlineSubtle,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // Collapsible "Formatting Tips & Rules"
                ForgeElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .forgeStaggeredEntrance(index = 4),
                    elevationLevel = ForgeElevationLevel.LEVEL_1
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { isRulesExpanded = !isRulesExpanded }
                                .padding(horizontal = spacing.md, vertical = 12.dp)
                                .testTag("formatting_tips_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.xpGoldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = null,
                                        tint = palette.xpGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Formatting Tips & Rules",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (isRulesExpanded) "Collapse rules" else "Expand rules",
                                tint = palette.textSecondary,
                                modifier = Modifier.graphicsLayer { rotationZ = rulesChevronRotation }
                            )
                        }

                        AnimatedVisibility(
                            visible = isRulesExpanded,
                            enter = if (reducedMotion) {
                                fadeIn(ForgeMotion.reducedMotionTween())
                            } else {
                                expandVertically(ForgeMotion.snappySpring()) + fadeIn()
                            },
                            exit = if (reducedMotion) {
                                fadeOut(ForgeMotion.reducedMotionTween())
                            } else {
                                shrinkVertically(ForgeMotion.snappySpring()) + fadeOut()
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = spacing.md, end = spacing.md, bottom = spacing.md)
                            ) {
                                HorizontalDivider(color = palette.outlineSubtle)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "• Quotation marks: Any field containing commas, quotation marks, or line breaks must be enclosed in double quotes.\n• Escaped quotes: To include an actual double quote character in text, use two double quotes (\"\").\n• Letter mapping: opt_1 corresponds to a, opt_2 corresponds to b, opt_3 corresponds to c, etc.\n• Single choice: Exactly one letter allowed in correct_answers.\n• Multiple choice: Multiple letters separated by commas (e.g. \"a, c\"). At least 2 correct answers are required.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun StepTile(
    text: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeTint: Color,
    modifier: Modifier = Modifier
) {
    val palette = ForgeTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceTinted,
        border = BorderStroke(0.75.dp, palette.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
        }
    }
}

private data class ColumnSpec(
    val name: String,
    val note: String,
    val chipBg: Color,
    val chipFg: Color
)

@Composable
private fun ColumnSpecRow(spec: ColumnSpec) {
    val palette = ForgeTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = spec.chipBg,
            border = BorderStroke(0.75.dp, spec.chipFg.copy(alpha = 0.28f))
        ) {
            Text(
                text = spec.name,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = spec.chipFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Text(
            text = spec.note,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MorphingCopyButton(
    defaultLabel: String,
    copiedLabel: String,
    isCopied: Boolean,
    usePrimaryGradient: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = ForgeTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val shape = RoundedCornerShape(ForgeTheme.radii.pill)

    val solidBg by animateColorAsState(
        targetValue = when {
            isCopied -> palette.correct
            usePrimaryGradient -> palette.primarySolid
            else -> palette.surfaceRaised
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "CopyBtnBg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isCopied -> palette.onCorrect
            usePrimaryGradient -> palette.onGradient
            else -> palette.accentText
        },
        animationSpec = ForgeMotion.snappySpring(),
        label = "CopyBtnFg"
    )

    val backgroundModifier = if (!isCopied && usePrimaryGradient) {
        Modifier.background(palette.accessibleHorizontalBrush)
    } else {
        Modifier.background(Brush.horizontalGradient(listOf(solidBg, solidBg)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(
                if (usePrimaryGradient || isCopied) {
                    Modifier.forgeElevation(ForgeElevationLevel.LEVEL_2, shape, palette)
                } else {
                    Modifier
                }
            )
            .forgePressFeedback(onClick = onClick)
            .clip(shape)
            .then(backgroundModifier)
            .then(
                if (!usePrimaryGradient && !isCopied) {
                    Modifier.border(1.dp, palette.outline, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isCopied,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(ForgeMotion.reducedMotionTween()) togetherWith
                        fadeOut(ForgeMotion.reducedMotionTween())
                } else {
                    (scaleIn(ForgeMotion.bouncySpring(), initialScale = 0.72f) + fadeIn()) togetherWith
                        (scaleOut(targetScale = 0.8f) + fadeOut())
                }
            },
            label = "CopyMorphContent"
        ) { copied ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (copied) copiedLabel else defaultLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
