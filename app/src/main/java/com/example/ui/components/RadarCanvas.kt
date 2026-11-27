package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.RadarBlip
import com.example.domain.RadarRing
import com.example.domain.RadarSnapshot
import com.example.ui.theme.BrandAiAccent
import com.example.ui.theme.BrandDanger
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.BrandWarning
import com.example.ui.theme.LocalLifeRadarColors
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LifeRadarHeroCard(
    snapshot: RadarSnapshot,
    onOpenRadar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val radarColors = LocalLifeRadarColors.current
    val reducedMotion = LocalReducedMotion.current
    val sweepAngle = if (reducedMotion) {
        42f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sweep_angle"
        )
        animated
    }

    Surface(
        onClick = onOpenRadar,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "LifeRadar horizon overview. ${snapshot.overdueTasks.size} overdue, ${snapshot.dueTodayTasks.size} due today, ${snapshot.approachingTasks.size} approaching."
            },
        shape = MaterialTheme.shapes.large,
        color = radarColors.radarCanvasBg,
        border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.30f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF152445),
                            radarColors.radarCanvasBg,
                            radarColors.radarCanvasDeep
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    RadarDialCanvas(
                        blips = snapshot.radarBlips,
                        sweepAngle = sweepAngle,
                        overdueColor = BrandDanger,
                        todayColor = BrandWarning,
                        upcomingColor = BrandSecondary,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (snapshot.radarBlips.isEmpty()) "HORIZON CLEAR" else "LIVE RADAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandSecondary
                    )
                    Text(
                        text = when {
                            snapshot.overdueTasks.isNotEmpty() -> "${snapshot.overdueTasks.size} need attention"
                            snapshot.dueTodayTasks.isNotEmpty() -> "${snapshot.dueTodayTasks.size} on today's radar"
                            snapshot.upcomingEvents.isNotEmpty() -> "${snapshot.upcomingEvents.size} upcoming events"
                            else -> "Calm & under control"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF3F6FC)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RadarLegendRow(
                            color = BrandDanger,
                            label = "Overdue",
                            count = snapshot.overdueTasks.size
                        )
                        RadarLegendRow(
                            color = BrandWarning,
                            label = "Today",
                            count = snapshot.dueTodayTasks.size + snapshot.todayEvents.size
                        )
                        RadarLegendRow(
                            color = BrandSecondary,
                            label = "Next 72h",
                            count = snapshot.approachingTasks.size
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingRadarIllustration(
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val sweepAngle = if (reducedMotion) {
        38f
    } else {
        val transition = rememberInfiniteTransition(label = "onboarding_radar")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "onboarding_sweep"
        )
        angle
    }

    val decorativeBeacons = listOf(
        RadarBlip("b1", "Focus", RadarRing.TODAY, 40f, 0.52f, false),
        RadarBlip("b2", "Horizon", RadarRing.APPROACHING, 165f, 0.78f, true),
        RadarBlip("b3", "Goal", RadarRing.UPCOMING, 285f, 0.64f, false)
    )

    Box(
        modifier = modifier
            .size(196.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF19284C), Color(0xFF0D1529), Color(0xFF070C18))
                )
            )
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        RadarDialCanvas(
            blips = decorativeBeacons,
            sweepAngle = sweepAngle,
            overdueColor = BrandDanger,
            todayColor = BrandWarning,
            upcomingColor = BrandSecondary,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun RadarLegendRow(
    color: Color,
    label: String,
    count: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC2CDE0)
            )
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (count > 0) Color(0xFFF3F6FC) else Color(0xFF6B7891)
        )
    }
}

@Composable
fun RadarDialCanvas(
    blips: List<RadarBlip>,
    sweepAngle: Float,
    overdueColor: Color,
    todayColor: Color,
    upcomingColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        val ringFractions = listOf(0.32f, 0.62f, 0.94f)
        ringFractions.forEachIndexed { idx, frac ->
            drawCircle(
                color = when (idx) {
                    2 -> BrandPrimary.copy(alpha = 0.42f)
                    1 -> BrandSecondary.copy(alpha = 0.28f)
                    else -> BrandAiAccent.copy(alpha = 0.25f)
                },
                radius = radius * frac,
                center = center,
                style = Stroke(width = if (idx == 2) 1.5.dp.toPx() else 1.dp.toPx())
            )
        }

        drawLine(
            color = Color(0x228793A8),
            start = Offset(center.x, center.y - radius * 0.94f),
            end = Offset(center.x, center.y + radius * 0.94f),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = Color(0x228793A8),
            start = Offset(center.x - radius * 0.94f, center.y),
            end = Offset(center.x + radius * 0.94f, center.y),
            strokeWidth = 1.dp.toPx()
        )

        rotate(degrees = sweepAngle, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to Color.Transparent,
                    0.82f to Color.Transparent,
                    0.95f to BrandPrimary.copy(alpha = 0.24f),
                    1.0f to BrandSecondary.copy(alpha = 0.65f),
                    center = center
                ),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = true
            )
            drawLine(
                color = BrandSecondary.copy(alpha = 0.9f),
                start = center,
                end = Offset(center.x, center.y - radius * 0.94f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        drawCircle(
            color = BrandSecondary,
            radius = 3.5.dp.toPx(),
            center = center
        )

        blips.forEach { blip ->
            val rad = Math.toRadians(blip.angleDegrees.toDouble())
            val dist = radius * blip.radiusFraction.coerceIn(0.18f, 0.90f)
            val bx = center.x + (dist * cos(rad)).toFloat()
            val by = center.y + (dist * sin(rad)).toFloat()
            val blipColor = when (blip.ring) {
                RadarRing.OVERDUE -> overdueColor
                RadarRing.TODAY -> todayColor
                RadarRing.APPROACHING -> upcomingColor
                RadarRing.UPCOMING -> BrandAiAccent
            }
            drawCircle(
                color = blipColor.copy(alpha = 0.28f),
                radius = 7.dp.toPx(),
                center = Offset(bx, by)
            )
            drawCircle(
                color = blipColor,
                radius = if (blip.isEvent) 3.8.dp.toPx() else 3.2.dp.toPx(),
                center = Offset(bx, by)
            )
        }
    }
}
