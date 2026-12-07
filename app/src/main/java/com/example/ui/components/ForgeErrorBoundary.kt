package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ForgeElevationLevel
import com.example.ui.theme.ForgeTheme

/**
 * Screen-level stability boundary: when any non-null error state occurs while preparing or
 * rendering screen content, shows a safe recovery card with a Go Back action instead of crashing.
 */
@Composable
fun ForgeErrorBoundary(
    errorMessage: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    screenTag: String = "error_boundary",
    content: @Composable () -> Unit
) {
    if (errorMessage == null) {
        content()
        return
    }

    val palette = ForgeTheme.palette
    val spacing = ForgeTheme.spacing

    ForgeScreenBackground(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(spacing.lg)
                .testTag("${screenTag}_fallback"),
            contentAlignment = Alignment.Center
        ) {
            ForgeElevatedCard(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                elevationLevel = ForgeElevationLevel.LEVEL_2,
                borderColor = palette.outline
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = palette.wrong,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Something went wrong, go back",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (errorMessage.isNotBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(spacing.xs))
                    ForgeGradientButton(
                        text = "Go Back",
                        onClick = onBack,
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        testTag = "${screenTag}_go_back_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
