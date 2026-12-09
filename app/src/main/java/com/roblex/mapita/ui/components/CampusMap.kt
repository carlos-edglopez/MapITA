package com.roblex.mapita.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.roblex.mapita.R
import com.roblex.mapita.data.model.Area
import com.roblex.mapita.data.model.AreaType
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Scale 1 = the image covers the whole map area (like ContentScale.Crop), so no empty
 * border is ever visible. The user can zoom in up to [MAX_SCALE] times from there.
 */
private const val MIN_SCALE = 1f
private const val MAX_SCALE = 3f
private const val FOCUS_SCALE = 1.6f
private const val DOUBLE_TAP_ZOOM = 2f
private const val BUTTON_ZOOM_STEP = 1.5f
private const val SCALE_EPSILON = 0.01f
private const val ANIMATION_MILLIS = 300

/** Ratio of res/drawable-nodpi/campus_map.jpg (1600 x 824), used if the image size is unknown. */
private const val DEFAULT_IMAGE_RATIO = 1600f / 824f

/** Approximate center of the campus on the image, used for the initial position. */
private const val CAMPUS_CENTER_X = 0.47f
private const val CAMPUS_CENTER_Y = 0.52f

private val MarkerTouchSize = 36.dp
private val MarkerSize = 16.dp
private val SelectedMarkerSize = 24.dp
private val LegendDotSize = 10.dp

/** Marker colors agreed with the team: buildings in yellow, accesses in blue, parking lots in white. */
private object MarkerColors {
    val Building = Color(0xFFF5E80E)
    val Access = Color(0xFF0C9FDC)
    val Parking = Color(0xFFFFFFFF)
    val Outline = Color(0x99000000)
}

fun AreaType.markerColor(): Color = when (this) {
    AreaType.ACCESS -> MarkerColors.Access
    AreaType.PARKING -> MarkerColors.Parking
    else -> MarkerColors.Building
}

/**
 * Campus image with one marker per area.
 * - The image always fills the whole area (no empty borders) in portrait and landscape.
 * - Pinch to zoom, drag to move, double tap to zoom in (double tap at max zoom goes back).
 * - Zoom buttons, a "back to campus center" button and a color legend.
 * Markers keep the same size on screen while zooming.
 *
 * @param focusAreaId when it changes, the map zooms in and moves so that area is visible.
 * @param focusVerticalBias vertical position (0 = top, 1 = bottom) where the focused area is placed.
 *   Use a value below 0.5 when something covers the bottom of the map (for example, the area panel).
 */
@Composable
fun CampusMap(
    areas: List<Area>,
    selectedAreaId: String?,
    onMarkerClick: (Area) -> Unit,
    modifier: Modifier = Modifier,
    focusAreaId: String? = null,
    focusVerticalBias: Float = 0.5f,
) {
    val painter = painterResource(R.drawable.campus_map)
    val imageSize = painter.intrinsicSize
    val imageRatio = if (imageSize.isSpecified && imageSize.width > 0f && imageSize.height > 0f) {
        imageSize.width / imageSize.height
    } else {
        DEFAULT_IMAGE_RATIO
    }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val containerWidth = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else 0f
        val containerHeight = if (constraints.hasBoundedHeight) constraints.maxHeight.toFloat() else 0f

        if (containerWidth > 0f && containerHeight > 0f) {
            // Size of the image at scale 1: it COVERS the container (one side fits, the other overflows).
            val containerIsWider = containerWidth / containerHeight > imageRatio
            val baseWidth = if (containerIsWider) containerWidth else containerHeight * imageRatio
            val baseHeight = if (containerIsWider) containerWidth / imageRatio else containerHeight
            val center = Offset(containerWidth / 2f, containerHeight / 2f)

            // The image can only move as far as its edges, so the background never shows.
            fun clampOffset(offset: Offset, scale: Float): Offset {
                val maxX = max(0f, (baseWidth * scale - containerWidth) / 2f)
                val maxY = max(0f, (baseHeight * scale - containerHeight) / 2f)
                return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
            }

            // Translation that places the normalized point (x, y) at the screen point (targetX, targetY).
            fun offsetFor(x: Float, y: Float, scale: Float, targetX: Float, targetY: Float): Offset =
                Offset(
                    x = targetX - center.x - (x - 0.5f) * baseWidth * scale,
                    y = targetY - center.y - (y - 0.5f) * baseHeight * scale,
                )

            fun campusCenterOffset(): Offset =
                clampOffset(offsetFor(CAMPUS_CENTER_X, CAMPUS_CENTER_Y, MIN_SCALE, center.x, center.y), MIN_SCALE)

            var mapScale by remember(containerWidth, containerHeight) { mutableFloatStateOf(MIN_SCALE) }
            var mapOffset by remember(containerWidth, containerHeight) { mutableStateOf(campusCenterOffset()) }
            val animationJob = remember { mutableStateOf<Job?>(null) }
            val canZoomIn by remember(containerWidth, containerHeight) {
                derivedStateOf { mapScale < MAX_SCALE - SCALE_EPSILON }
            }
            val canZoomOut by remember(containerWidth, containerHeight) {
                derivedStateOf { mapScale > MIN_SCALE + SCALE_EPSILON }
            }

            // Offset after zooming to newScale while the screen point [focus] stays in place.
            fun zoomedOffset(focus: Offset, newScale: Float): Offset =
                clampOffset(focus - center - (focus - center - mapOffset) * (newScale / mapScale), newScale)

            fun animateTo(targetScale: Float, targetOffset: Offset) {
                animationJob.value?.cancel()
                val startScale = mapScale
                val startOffset = mapOffset
                animationJob.value = scope.launch {
                    animate(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = tween(ANIMATION_MILLIS),
                    ) { fraction, _ ->
                        mapScale = startScale + (targetScale - startScale) * fraction
                        mapOffset = lerp(startOffset, targetOffset, fraction)
                    }
                }
            }

            fun zoomBy(factor: Float) {
                val target = (mapScale * factor).coerceIn(MIN_SCALE, MAX_SCALE)
                animateTo(target, zoomedOffset(center, target))
            }

            LaunchedEffect(focusAreaId, containerWidth, containerHeight) {
                val area = areas.firstOrNull { it.id == focusAreaId } ?: return@LaunchedEffect
                val endScale = max(mapScale, FOCUS_SCALE).coerceAtMost(MAX_SCALE)
                animateTo(
                    targetScale = endScale,
                    targetOffset = clampOffset(
                        offsetFor(area.x, area.y, endScale, center.x, containerHeight * focusVerticalBias),
                        endScale,
                    ),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(containerWidth, containerHeight) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            animationJob.value?.cancel()
                            val oldScale = mapScale
                            val newScale = (oldScale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                            // Keep the point under the fingers in place while zooming, then apply the pan.
                            val newOffset = centroid + pan - center - (centroid - center - mapOffset) * (newScale / oldScale)
                            mapScale = newScale
                            mapOffset = clampOffset(newOffset, newScale)
                        }
                    }
                    .pointerInput(containerWidth, containerHeight) {
                        detectTapGestures(
                            onDoubleTap = { tap ->
                                val target = if (mapScale < MAX_SCALE - SCALE_EPSILON) {
                                    (mapScale * DOUBLE_TAP_ZOOM).coerceAtMost(MAX_SCALE)
                                } else {
                                    MIN_SCALE
                                }
                                animateTo(target, zoomedOffset(tap, target))
                            },
                        )
                    },
            ) {
                val touchSizePx = with(density) { MarkerTouchSize.toPx() }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        // requiredSize: the image is bigger than the container on one side, on purpose.
                        .requiredSize(
                            width = with(density) { baseWidth.toDp() },
                            height = with(density) { baseHeight.toDp() },
                        )
                        .graphicsLayer {
                            scaleX = mapScale
                            scaleY = mapScale
                            translationX = mapOffset.x
                            translationY = mapOffset.y
                        },
                ) {
                    Image(
                        painter = painter,
                        contentDescription = stringResource(R.string.mapita_text_067),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                    areas.forEach { area ->
                        key(area.id) {
                            val selected = area.id == selectedAreaId
                            AreaMarker(
                                area = area,
                                selected = selected,
                                scaleProvider = { mapScale },
                                onClick = { onMarkerClick(area) },
                                modifier = Modifier
                                    .zIndex(if (selected) 1f else 0f)
                                    .offset {
                                        IntOffset(
                                            x = (area.x * baseWidth - touchSizePx / 2f).roundToInt(),
                                            y = (area.y * baseHeight - touchSizePx / 2f).roundToInt(),
                                        )
                                    },
                            )
                        }
                    }
                }
            }

            MapControls(
                zoomInEnabled = canZoomIn,
                zoomOutEnabled = canZoomOut,
                onZoomIn = { zoomBy(BUTTON_ZOOM_STEP) },
                onZoomOut = { zoomBy(1f / BUTTON_ZOOM_STEP) },
                onRecenter = { animateTo(MIN_SCALE, campusCenterOffset()) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
            )
        }

        MapLegend(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        )
    }
}

/** Touch target of [MarkerTouchSize] with a colored dot. It cancels the map zoom to keep its size. */
@Composable
private fun AreaMarker(
    area: Area,
    selected: Boolean,
    scaleProvider: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val markerDescription = area.localizedTitle()
    Box(
        modifier = modifier
            .graphicsLayer {
                val inverse = 1f / scaleProvider()
                scaleX = inverse
                scaleY = inverse
            }
            .size(MarkerTouchSize)
            .clip(CircleShape)
            .semantics { contentDescription = markerDescription }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AreaMarkerDot(
            type = area.type,
            size = if (selected) SelectedMarkerSize else MarkerSize,
            selected = selected,
        )
    }
}

/** Colored dot of an area type. Also used in search results, the legend and the area header. */
@Composable
fun AreaMarkerDot(
    type: AreaType,
    modifier: Modifier = Modifier,
    size: Dp = MarkerSize,
    selected: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(type.markerColor())
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MarkerColors.Outline,
                shape = CircleShape,
            ),
    )
}

/** Floating zoom buttons and "back to campus center", like a maps app. */
@Composable
private fun MapControls(
    zoomInEnabled: Boolean,
    zoomOutEnabled: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onZoomIn, enabled = zoomInEnabled) {
                    Icon(painter = painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.mapita_text_068))
                }
                HorizontalDivider(modifier = Modifier.width(24.dp))
                IconButton(onClick = onZoomOut, enabled = zoomOutEnabled) {
                    Icon(painter = painterResource(R.drawable.ic_remove), contentDescription = stringResource(R.string.mapita_text_069))
                }
            }
        }
        Surface(
            shape = CircleShape,
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
        ) {
            IconButton(onClick = onRecenter) {
                Icon(
                    painter = painterResource(R.drawable.ic_recenter),
                    contentDescription = stringResource(R.string.mapita_text_070),
                )
            }
        }
    }
}

/** What each marker color means, plus the image attribution (required for Google imagery). */
@Composable
private fun MapLegend(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LegendItem(type = AreaType.CLASSROOM, label = stringResource(R.string.mapita_text_071))
            LegendItem(type = AreaType.ACCESS, label = stringResource(R.string.mapita_text_072))
            LegendItem(type = AreaType.PARKING, label = stringResource(R.string.mapita_text_073))
            Text(
                text = stringResource(R.string.mapita_text_074),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendItem(type: AreaType, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AreaMarkerDot(type = type, size = LegendDotSize)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
}
