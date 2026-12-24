package com.milista.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.milista.app.model.HistoryBar
import com.milista.app.util.CurrencyFormatter

/**
 * Gráfico de barras minimalista hecho únicamente con Compose Canvas,
 * con animación de crecimiento y selección interactiva por toque.
 */
@Composable
fun AnimatedBarChart(
    bars: List<HistoryBar>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 180.dp,
    showTooltip: Boolean = true
) {
    val maxVal = remember(bars) { bars.maxOfOrNull { it.total }?.takeIf { it > 0 } ?: 1.0 }
    val progress = remember { Animatable(0f) }
    var selectedIndex by remember(bars) {
        mutableIntStateOf(bars.indexOfLast { it.total > 0 }.takeIf { it >= 0 } ?: bars.lastIndex)
    }

    LaunchedEffect(bars) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val mutedBarColor = primaryColor.copy(alpha = 0.36f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Column(modifier = modifier.fillMaxWidth()) {
        if (showTooltip && bars.isNotEmpty() && selectedIndex in bars.indices) {
            val selected = bars[selectedIndex]
            AnimatedContent(
                targetState = selected,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "barTooltip"
            ) { bar ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = bar.detailLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (bar.noteCount == 1) "1 nota guardada"
                            else "${bar.noteCount} notas guardadas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = CurrencyFormatter.format(bar.total),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Líneas sutiles de referencia + barras
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val h = size.height
                val w = size.width
                // Tres líneas guía horizontales minimalistas
                listOf(0.25f, 0.55f, 0.85f).forEach { ratio ->
                    val y = h * ratio
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEachIndexed { index, bar ->
                    val ratio = ((bar.total / maxVal).toFloat()).coerceIn(0f, 1f)
                    val isSelected = index == selectedIndex
                    val barColor = if (isSelected && bar.total > 0) primaryColor
                    else if (bar.total > 0) mutedBarColor
                    else trackColor

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { selectedIndex = index },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (showTooltip && bar.total > 0 && isSelected) {
                            Text(
                                text = CurrencyFormatter.formatCompact(bar.total),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .weight(1f)
                        ) {
                            val totalH = size.height
                            val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            // Pista de fondo
                            drawRoundRect(
                                color = trackColor.copy(alpha = 0.45f),
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, totalH),
                                cornerRadius = radius
                            )
                            // Barra animada
                            val minVisible = if (bar.total > 0) 8.dp.toPx() else 4.dp.toPx()
                            val targetBarH = (totalH * ratio * progress.value).coerceAtLeast(minVisible * progress.value)
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(0f, totalH - targetBarH),
                                size = Size(size.width, targetBarH),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Etiquetas del eje X
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bars.forEachIndexed { index, bar ->
                val isSelected = index == selectedIndex
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected && showTooltip) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { selectedIndex = index },
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
