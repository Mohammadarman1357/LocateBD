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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.LocalLocateBdColors
import com.example.domain.model.BangladeshGeography
import com.example.domain.model.LocationSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

enum class MapLayerStyle(val labelEn: String, val labelBn: String) {
    CYBER_VECTOR("Cyber Vector", "সাইবার ভেক্টর"),
    STREET_GRID("Regional Grid", "আঞ্চলিক গ্রিড"),
    TOPO_DELTA("Delta Topo", "ডেল্টা টপো")
}

/**
 * Native Jetpack Compose Interactive Bangladesh Map using Mercator projection.
 * Renders Bangladesh's geographic polygon, 8 divisions, major river corridors,
 * animated authorized live location marker with accuracy circle, zoom/pan gestures,
 * layer selector, and recenter controls. Never places an arbitrary phone number on the map.
 */
@Composable
fun BangladeshInteractiveMap(
    activeSession: LocationSession?,
    isOnline: Boolean,
    isBangla: Boolean,
    isFullscreen: Boolean,
    reducedMotion: Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLocateBdColors.current
    val textMeasurer = rememberTextMeasurer()

    val hasAuthorizedFix = activeSession != null && activeSession.hasLocationFix
    val initialLat = if (activeSession != null && activeSession.hasLocationFix) activeSession.latitude else 23.78
    val initialLon = if (activeSession != null && activeSession.hasLocationFix) activeSession.longitude else 90.38

    var centerLat by remember(activeSession?.id) { mutableFloatStateOf(initialLat.toFloat()) }
    var centerLon by remember(activeSession?.id) { mutableFloatStateOf(initialLon.toFloat()) }
    var zoomLevel by remember(activeSession?.id) {
        mutableFloatStateOf(if (hasAuthorizedFix) 13.5f else 6.8f)
    }
    var layerStyle by remember { mutableStateOf(MapLayerStyle.CYBER_VECTOR) }
    var showLayerMenu by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "markerPulse")
    val pulseFactor by if (reducedMotion) {
        remember { mutableFloatStateOf(0.5f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse"
        )
    }

    val mapBg = when (layerStyle) {
        MapLayerStyle.CYBER_VECTOR -> if (ext.isDark) Color(0xFF07111E) else Color(0xFFE7F0FA)
        MapLayerStyle.STREET_GRID -> if (ext.isDark) Color(0xFF0D1726) else Color(0xFFF1F5F9)
        MapLayerStyle.TOPO_DELTA -> if (ext.isDark) Color(0xFF061519) else Color(0xFFE6F4F1)
    }
    val landFill = when (layerStyle) {
        MapLayerStyle.CYBER_VECTOR -> if (ext.isDark) Color(0xFF102238) else Color(0xFFD2E5F6)
        MapLayerStyle.STREET_GRID -> if (ext.isDark) Color(0xFF162438) else Color(0xFFFFFFFF)
        MapLayerStyle.TOPO_DELTA -> if (ext.isDark) Color(0xFF0D2829) else Color(0xFFCCEBE4)
    }
    val gridColor = MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.14f else 0.18f)
    val borderStrokeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val labelTextColor = if (ext.isDark) Color(0xFFCBD5E1) else Color(0xFF1E293B)
    val primaryColor = MaterialTheme.colorScheme.primary
    val safeGreen = ext.safeGreen

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isFullscreen) 0.dp else 20.dp))
            .background(mapBg)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newZoom = (zoomLevel + (zoom - 1f) * 2.2f).coerceIn(5.5f, 17f)
                    zoomLevel = newZoom
                    val worldSize = 256.0 * 2.0.pow(newZoom.toDouble())
                    val degPerPxLon = 360.0 / worldSize
                    val degPerPxLat = degPerPxLon * cos(Math.toRadians(centerLat.toDouble()))
                    centerLon = (centerLon - (pan.x * degPerPxLon).toFloat()).coerceIn(85.0f, 96.0f)
                    centerLat = (centerLat + (pan.y * degPerPxLat).toFloat()).coerceIn(19.0f, 28.0f)
                }
            }
            .testTag("interactive_bangladesh_map")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val scale = 256.0 * 2.0.pow(zoomLevel.toDouble())

            fun project(lat: Double, lon: Double): Offset {
                val cx = (centerLon + 180.0) / 360.0 * scale
                val cLatRad = Math.toRadians(centerLat.toDouble().coerceIn(-85.0, 85.0))
                val cy = (1.0 - ln(tan(cLatRad) + 1.0 / cos(cLatRad)) / Math.PI) / 2.0 * scale

                val px = (lon + 180.0) / 360.0 * scale
                val pLatRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
                val py = (1.0 - ln(tan(pLatRad) + 1.0 / cos(pLatRad)) / Math.PI) / 2.0 * scale

                return Offset(
                    x = (w / 2f + (px - cx)).toFloat(),
                    y = (h / 2f + (py - cy)).toFloat()
                )
            }

            // Subtle coordinate graticule grid
            val stepLat = if (zoomLevel > 10f) 0.25 else 1.0
            val stepLon = if (zoomLevel > 10f) 0.25 else 1.0
            var latLine = 20.0
            while (latLine <= 27.0) {
                val p1 = project(latLine, 87.5)
                val p2 = project(latLine, 93.2)
                drawLine(gridColor, p1, p2, strokeWidth = 1f)
                latLine += stepLat
            }
            var lonLine = 88.0
            while (lonLine <= 93.0) {
                val p1 = project(20.5, lonLine)
                val p2 = project(26.8, lonLine)
                drawLine(gridColor, p1, p2, strokeWidth = 1f)
                lonLine += stepLon
            }

            // Simplified accurate Bangladesh territorial polygon
            val bdBoundary = listOf(
                26.63 to 88.35, 26.48 to 88.95, 26.26 to 89.48, 25.92 to 89.84,
                25.25 to 89.88, 25.18 to 90.85, 25.15 to 91.95, 24.95 to 92.48,
                24.30 to 92.15, 23.75 to 91.22, 23.02 to 91.52, 22.90 to 92.35,
                21.95 to 92.62, 20.85 to 92.30, 21.45 to 91.95, 22.30 to 91.78,
                22.70 to 91.38, 22.38 to 90.85, 21.88 to 90.12, 21.70 to 89.20,
                22.45 to 88.92, 23.22 to 88.68, 24.18 to 88.30, 24.75 to 88.05,
                25.62 to 88.62, 26.22 to 88.18
            )
            val bdPath = Path().apply {
                bdBoundary.forEachIndexed { idx, (lat, lon) ->
                    val pt = project(lat, lon)
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
                close()
            }
            drawPath(path = bdPath, color = landFill)
            drawPath(
                path = bdPath,
                color = borderStrokeColor,
                style = Stroke(width = 2.5f)
            )

            // Major river corridors (Jamuna-Padma-Meghna) for Delta Topo & Cyber context
            val riverJamunaPadma = listOf(
                25.75 to 89.70, 24.85 to 89.75, 23.82 to 89.78,
                23.45 to 90.22, 23.15 to 90.65, 22.45 to 90.85
            )
            val riverPath = Path().apply {
                riverJamunaPadma.forEachIndexed { i, (lat, lon) ->
                    val pt = project(lat, lon)
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = riverPath,
                color = primaryColor.copy(alpha = 0.28f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // All 8 Bangladesh Divisions markers & labels
            BangladeshGeography.divisions.forEach { division ->
                val pt = project(division.latitude, division.longitude)
                if (pt.x in -40f..(w + 40f) && pt.y in -40f..(h + 40f)) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.25f),
                        radius = 10f,
                        center = pt
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 4.5f,
                        center = pt
                    )
                    val label = if (isBangla) division.nameBn else division.nameEn
                    drawDivisionLabel(
                        textMeasurer = textMeasurer,
                        text = label,
                        position = Offset(pt.x + 8f, pt.y - 10f),
                        color = labelTextColor
                    )
                }
            }

            // Authorized live location marker & accuracy ring
            if (activeSession != null && activeSession.hasLocationFix) {
                val locPt = project(activeSession.latitude, activeSession.longitude)
                val metersPerPixel =
                    156543.03392 * cos(Math.toRadians(activeSession.latitude)) / 2.0.pow(zoomLevel.toDouble())
                val accuracyPx = (activeSession.accuracyMeters / metersPerPixel)
                    .toFloat()
                    .coerceIn(18f, 160f)

                // Accuracy circle
                drawCircle(
                    color = safeGreen.copy(alpha = 0.16f),
                    radius = accuracyPx,
                    center = locPt
                )
                drawCircle(
                    color = safeGreen.copy(alpha = 0.5f),
                    radius = accuracyPx,
                    center = locPt,
                    style = Stroke(
                        width = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                )

                // Subtle pulse ring
                drawCircle(
                    color = safeGreen.copy(alpha = (1f - pulseFactor) * 0.45f),
                    radius = 14f + (pulseFactor * 34f),
                    center = locPt
                )

                // Central live pin
                drawCircle(color = Color.White, radius = 12f, center = locPt)
                drawCircle(color = safeGreen, radius = 8.5f, center = locPt)
            }
        }

        // Top overlay status bar (Connection + GPS accuracy + Last updated)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, ext.border)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                        contentDescription = if (isOnline) "Connected" else "Offline",
                        tint = if (isOnline) ext.safeGreen else ext.warningAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            activeSession == null -> if (isBangla) "বাংলাদেশ মানচিত্র" else "Bangladesh Overview"
                            activeSession.hasLocationFix -> {
                                val acc = activeSession.accuracyMeters.toInt()
                                val ts = activeSession.lastLocationAt?.toDate()
                                    ?: activeSession.updatedAt?.toDate()
                                val timeStr = ts?.let {
                                    SimpleDateFormat("HH:mm:ss", Locale.US).format(it)
                                } ?: "Live"
                                "${activeSession.ownerName} • ±${acc}m • $timeStr"
                            }
                            else -> "${activeSession.ownerName} • Waiting for GPS fix..."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Layer & Fullscreen buttons
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        IconButton(
                            onClick = { showLayerMenu = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = "Select map layer",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showLayerMenu,
                        onDismissRequest = { showLayerMenu = false }
                    ) {
                        MapLayerStyle.entries.forEach { style ->
                            DropdownMenuItem(
                                text = { Text(if (isBangla) style.labelBn else style.labelEn) },
                                onClick = {
                                    layerStyle = style
                                    showLayerMenu = false
                                }
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = if (isFullscreen) "Exit full-screen map" else "Full-screen map",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Right-side Zoom & Recenter Controls
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column {
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel + 1.0f).coerceAtMost(17f) },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in")
                    }
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel - 1.0f).coerceAtLeast(5.5f) },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out")
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = CircleShape,
                border = BorderStroke(1.dp, ext.border)
            ) {
                IconButton(
                    onClick = {
                        if (activeSession != null && activeSession.hasLocationFix) {
                            centerLat = activeSession.latitude.toFloat()
                            centerLon = activeSession.longitude.toFloat()
                            zoomLevel = 14.5f
                        } else {
                            centerLat = 23.78f
                            centerLon = 90.38f
                            zoomLevel = 6.8f
                        }
                    },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Recenter map",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (activeSession == null) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = if (isBangla)
                        "কেবল অনুমোদিত সেশনই মানচিত্রে লাইভ পিন দেখায়"
                    else
                        "Only consented live sessions appear on the map",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDivisionLabel(
    textMeasurer: TextMeasurer,
    text: String,
    position: Offset,
    color: Color
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    )
    drawText(textLayoutResult = result, topLeft = position)
}
