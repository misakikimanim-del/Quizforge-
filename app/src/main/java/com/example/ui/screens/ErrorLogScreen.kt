package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ErrorLogEntry
import com.example.data.local.ErrorLogStore
import com.example.ui.components.ForgeElevatedCard
import com.example.ui.components.ForgeErrorBoundary
import com.example.ui.components.ForgeGradientButton
import com.example.ui.components.ForgeQuietTextButton
import com.example.ui.components.ForgeScreenBackground
import com.example.ui.components.ForgeSecondaryButton
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeTheme
import com.example.ui.util.ForgeHaptics
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ErrorLogScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val renderError = remember(context) {
        runCatching {
            ErrorLogStore.ensureLoaded(context)
        }.exceptionOrNull()?.message
    }

    ForgeErrorBoundary(
        errorMessage = renderError,
        onBack = onBack,
        screenTag = "error_log"
    ) {
        val entries by ErrorLogStore.entriesFlow.collectAsState()
        val palette = ForgeTheme.palette
        val spacing = ForgeTheme.spacing
        var copiedRecently by remember { mutableStateOf(false) }

        LaunchedEffect(copiedRecently) {
            if (copiedRecently) {
                delay(2000L)
                copiedRecently = false
            }
        }

        val formatter = remember {
            SimpleDateFormat("MMM d, HH:mm:ss", Locale.US)
        }

        ForgeScreenBackground(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.md)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    ForgeHaptics.tap(view)
                                    onBack()
                                },
                                modifier = Modifier.testTag("error_log_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = palette.textPrimary
                                )
                            }
                            Column {
                                Text(
                                    text = "Error Log",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Latest ${ErrorLogStore.MAX_ENTRIES} captured issues (100% offline)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        ForgeGradientButton(
                            text = if (copiedRecently) "Copied" else "Copy",
                            onClick = {
                                ForgeHaptics.tap(view)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "QuizForge Error Log",
                                        ErrorLogStore.formatForCopy(context)
                                    )
                                )
                                copiedRecently = true
                            },
                            icon = {
                                Icon(
                                    imageVector = if (copiedRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            testTag = "copy_error_log_button",
                            modifier = Modifier.weight(1f)
                        )
                        ForgeSecondaryButton(
                            text = "Clear",
                            onClick = {
                                ForgeHaptics.tap(view)
                                ErrorLogStore.clear(context)
                                Toast.makeText(context, "Error log cleared", Toast.LENGTH_SHORT).show()
                            },
                            enabled = entries.isNotEmpty(),
                            icon = Icons.Default.DeleteOutline,
                            testTag = "clear_error_log_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (entries.isEmpty()) {
                        ForgeElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("error_log_empty_card"),
                            elevationLevel = ForgeElevationLevel.LEVEL_1
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(spacing.xs)
                            ) {
                                Text(
                                    text = "No errors recorded",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Caught database, import, or screen errors appear here so you can copy them without crashing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            items(entries, key = { it.id }) { entry ->
                                ErrorLogEntryCard(
                                    entry = entry,
                                    formattedTime = formatter.format(Date(entry.timestampMs))
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.height(spacing.lg))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorLogEntryCard(
    entry: ErrorLogEntry,
    formattedTime: String
) {
    val palette = ForgeTheme.palette
    ForgeElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevationLevel = ForgeElevationLevel.LEVEL_1,
        borderColor = palette.outline
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.wrong.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = palette.wrong,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = entry.location,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formattedTime,
                    style = ForgeTheme.extendedTypography.caption,
                    color = palette.textTertiary
                )
            }
            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
            if (entry.stackPreview.isNotBlank()) {
                Text(
                    text = entry.stackPreview,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = palette.textSecondary
                )
            }
        }
    }
}
