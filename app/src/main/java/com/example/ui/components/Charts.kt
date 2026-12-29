package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatMonthShortId
import com.example.core.formatPercentId
import com.example.core.formatRupiahCompact
import com.example.domain.FireScenarioSeries
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ChartCoral
import com.example.ui.theme.ChartLavender
import com.example.ui.theme.ChartLime
import com.example.ui.theme.ChartSky
import com.example.ui.theme.ChartSlate
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.LavenderStart
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.time.YearMonth
import kotlin.math.roundToInt

val chartPalette = listOf(ChartLime, ChartLavender, ChartTeal, ChartAmber, ChartCoral, ChartSky, ChartSlate)

/**
 * Interactive timeline area chart with glowing lime scrubber track and tap/click month selection.
 */
@Composable
fun InteractiveTimelineScrubber(
    labels: List<String>,
    values: List<Long>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (labels.isEmpty() || values.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, values.lastIndex)
    val activeVal = values[safeIndex]

    Column(modifier = modifier.fillMaxWidth()) {
        // Active pill tooltip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(LimeAccent)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${labels[safeIndex]} · ${formatRupiahCompact(activeVal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextOnLime,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Ketuk bulan untuk jelajah",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }

        Spacer(Modifier.height(10.dp))

        val maxV = (values.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
        val minV = (values.minOrNull() ?: 0L).coerceAtMost(0L).toFloat()
        val range = (maxV - minV).coerceAtLeast(1f)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .pointerInput(values.size) {
                    detectTapGestures { offset ->
                        if (values.size > 1) {
                            val idx = ((offset.x / size.width) * (values.size - 1)).roundToInt()
                            onSelectIndex(idx.coerceIn(0, values.lastIndex))
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height - 20.dp.toPx()
            val stepX = if (values.size > 1) w / (values.size - 1) else w
            val pts = values.mapIndexed { i, v ->
                val x = if (values.size > 1) i * stepX else w / 2f
                val y = h - ((v - minV) / range) * (h - 10.dp.toPx()) - 4.dp.toPx()
                Offset(x, y)
            }

            // Area fill
            val fillPath = Path().apply {
                moveTo(pts.first().x, h)
                pts.forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, h)
                close()
            }
            drawPath(
                fillPath,
                Brush.verticalGradient(
                    listOf(LimeAccent.copy(alpha = 0.25f), Color.Transparent),
                    startY = 0f,
                    endY = h
                )
            )

            // Smooth line
            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val cur = pts[i]
                    val midX = (prev.x + cur.x) / 2f
                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                }
            }
            drawPath(linePath, LimeAccent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

            // Glowing scrubber track
            val trackY = h + 12.dp.toPx()
            drawLine(
                color = ObsidianBorder,
                start = Offset(0f, trackY),
                end = Offset(w, trackY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            val selPt = pts[safeIndex]
            drawLine(
                color = LimeAccent,
                start = Offset(0f, trackY),
                end = Offset(selPt.x, trackY),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Vertical guide
            drawLine(
                color = LimeAccent.copy(alpha = 0.35f),
                start = Offset(selPt.x, selPt.y),
                end = Offset(selPt.x, trackY),
                strokeWidth = 1.dp.toPx()
            )
            // Active glow dot & thumb
            drawCircle(LimeAccent.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = selPt)
            drawCircle(LimeAccent, radius = 4.5.dp.toPx(), center = selPt)
            drawCircle(LimeAccent.copy(alpha = 0.3f), radius = 8.dp.toPx(), center = Offset(selPt.x, trackY))
            drawCircle(LimeAccent, radius = 5.dp.toPx(), center = Offset(selPt.x, trackY))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == safeIndex) LimeAccent else TextTertiary,
                    fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.clickable { onSelectIndex(idx) }.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Touch-friendly Bar Chart with compact Y-axis ticks, active value badge, and tap tooltip.
 */
@Composable
fun TouchMonthlyBarChart(
    labels: List<String>,
    values: List<Long>,
    barColor: Color = LimeAccent,
    modifier: Modifier = Modifier
) {
    if (labels.isEmpty() || values.isEmpty()) return
    var activeIdx by remember(values.size) { mutableIntStateOf(values.lastIndex.coerceAtLeast(0)) }
    val safeIdx = activeIdx.coerceIn(0, values.lastIndex)
    val maxVal = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bulan aktif: ${labels[safeIdx]}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(barColor.copy(alpha = 0.16f))
                    .border(1.dp, barColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = formatRupiahCompact(values[safeIdx]),
                    style = MaterialTheme.typography.labelSmall,
                    color = barColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().height(130.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Compact Y-axis ticks
            Column(
                modifier = Modifier.height(110.dp).width(54.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatRupiahCompact(maxVal), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextTertiary, maxLines = 1)
                Text(formatRupiahCompact(maxVal / 2), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextTertiary, maxLines = 1)
                Text("Rp0", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextTertiary)
            }

            Spacer(Modifier.width(6.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp)
                    .pointerInput(values.size) {
                        detectTapGestures { offset ->
                            val slotW = size.width / values.size.coerceAtLeast(1)
                            activeIdx = (offset.x / slotW).toInt().coerceIn(0, values.lastIndex)
                        }
                    }
            ) {
                // Horizontal guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = size.height * frac
                    drawLine(ObsidianBorder, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                val slotW = size.width / values.size.coerceAtLeast(1)
                val barW = (slotW * 0.58f).coerceAtLeast(8.dp.toPx()).coerceAtMost(32.dp.toPx())
                values.forEachIndexed { i, v ->
                    val ratio = (v.coerceAtLeast(0L).toFloat() / maxVal.toFloat()).coerceIn(0.03f, 1f)
                    val barH = size.height * ratio
                    val x = i * slotW + (slotW - barW) / 2f
                    val y = size.height - barH
                    drawRoundRect(
                        color = if (i == safeIdx) barColor else barColor.copy(alpha = 0.28f),
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 60.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.forEachIndexed { idx, lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (idx == safeIdx) barColor else TextTertiary,
                    fontWeight = if (idx == safeIdx) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.clickable { activeIdx = idx }.padding(vertical = 2.dp, horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
fun DonutChart(
    items: List<Pair<String, Long>>,
    centerTitle: String,
    centerValue: String,
    sizeDp: Dp = 148.dp,
    strokeDp: Dp = 18.dp,
    showLegend: Boolean = true,
    modifier: Modifier = Modifier
) {
    val total = items.sumOf { it.second.coerceAtLeast(0L) }.coerceAtLeast(1L)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(sizeDp)) {
            Canvas(modifier = Modifier.size(sizeDp)) {
                val strokeWidth = strokeDp.toPx()
                if (items.isEmpty() || items.all { it.second <= 0L }) {
                    drawArc(
                        color = ObsidianBorder,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round)
                    )
                } else {
                    var start = -90f
                    items.forEachIndexed { idx, (_, value) ->
                        if (value > 0L) {
                            val sweep = (value.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = chartPalette[idx % chartPalette.size],
                                startAngle = start + 1.5f,
                                sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                            start += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centerTitle, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                Text(centerValue, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        }
        if (showLegend && items.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                items.take(4).forEachIndexed { idx, (label, value) ->
                    val pct = (value.toDouble() / total.toDouble()) * 100.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(chartPalette[idx % chartPalette.size]))
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatPercentId(pct, 0), style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun FireScenarioChart(
    series: List<FireScenarioSeries>,
    fireTargetMinor: Long,
    modifier: Modifier = Modifier
) {
    if (series.isEmpty()) return
    val colors = listOf(ChartLime, ChartLavender, ChartCoral)
    val maxVal = maxOf(
        series.maxOf { s -> s.balancesMinor.maxOrNull() ?: 0L },
        fireTargetMinor
    ).coerceAtLeast(1L).toFloat()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(170.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.height(160.dp).width(58.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatRupiahCompact(maxVal.toLong()), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextTertiary)
                Text(formatRupiahCompact((maxVal / 2).toLong()), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextTertiary)
                Text("Rp0", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextTertiary)
            }
            Canvas(modifier = Modifier.weight(1f).height(160.dp)) {
                val w = size.width
                val h = size.height
                // Target line
                val targetY = h - (fireTargetMinor.toFloat() / maxVal) * h
                drawLine(
                    color = ChartAmber.copy(alpha = 0.65f),
                    start = Offset(0f, targetY),
                    end = Offset(w, targetY),
                    strokeWidth = 1.5.dp.toPx()
                )
                series.forEachIndexed { sIdx, sc ->
                    val path = Path()
                    val count = sc.balancesMinor.size
                    sc.balancesMinor.forEachIndexed { i, bal ->
                        val x = if (count > 1) (i.toFloat() / (count - 1)) * w else 0f
                        val y = h - ((bal.toFloat() / maxVal).coerceIn(0f, 1f)) * h
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, colors[sIdx % colors.size], style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            series.forEachIndexed { i, sc ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(colors[i % colors.size]))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        sc.name.substringBefore(" ("),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

fun monthShortLabels(months: List<YearMonth>): List<String> = months.map { formatMonthShortId(it) }
