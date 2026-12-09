package com.roblex.mapita.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import kotlin.math.max
import kotlin.math.roundToInt

private const val MIN_SCALE = 1f
private const val MAX_SCALE = 6f
private const val MAX_INITIAL_SCALE = 3f
private const val FOCUS_SCALE = 2.5f
private const val FOCUS_ANIMATION_MILLIS = 350

/** Ratio of res/drawable-nodpi/campus_map.jpg (1600 x 824), used if the image size is unknown. */
private const val DEFAULT_IMAGE_RATIO = 1600f / 824f

/** Approximate center of the campus on the image, used for the initial position. */
private const val CAMPUS_CENTER_X = 0.45f
private const val CAMPUS_CENTER_Y = 0.5f

private val MarkerTouchSize = 36.dp
private val MarkerSize = 16.dp
private val SelectedMarkerSize = 24.dp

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
 * Campus image with one marker per area. Supports pinch-to-zoom and pan.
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

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val containerWidth = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else 0f
        val containerHeight = if (constraints.hasBoundedHeight) constraints.maxHeight.toFloat() else 0f

        if (containerWidth > 0f && containerHeight > 0f) {
            // Size of the image when it fits inside the container (scale = 1).
            val fitsHeight = containerWidth / containerHeight > imageRatio
            val baseWidth = if (fitsHeight) containerHeight * imageRatio else containerWidth
            val baseHeight = if (fitsHeight) containerHeight else containerWidth / imageRatio
            val center = Offset(containerWidth / 2f, containerHeight / 2f)

            // Keeps the image covering the container: it can only move as far as its zoomed edges.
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

            var mapScale by remember(containerWidth, containerHeight) {
                mutableFloatStateOf((containerHeight / baseHeight).coerceIn(MIN_SCALE, MAX_INITIAL_SCALE))
            }
            var mapOffset by remember(containerWidth, containerHeight) {
                mutableStateOf(
                    clampOffset(offsetFor(CAMPUS_CENTER_X, CAMPUS_CENTER_Y, mapScale, center.x, center.y), mapScale),
                )
            }

            LaunchedEffect(focusAreaId, containerWidth, containerHeight) {
                val area = areas.firstOrNull { it.id == focusAreaId } ?: return@LaunchedEffect
                val startScale = mapScale
                val startOffset = mapOffset
                val endScale = max(startScale, FOCUS_SCALE).coerceAtMost(MAX_SCALE)
                val endOffset = clampOffset(
                    offsetFor(area.x, area.y, endScale, center.x, containerHeight * focusVerticalBias),
                    endScale,
                )
                animate(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = tween(FOCUS_ANIMATION_MILLIS),
                ) { fraction, _ ->
                    mapScale = startScale + (endScale - startScale) * fraction
                    mapOffset = lerp(startOffset, endOffset, fraction)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(containerWidth, containerHeight) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            val oldScale = mapScale
                            val newScale = (oldScale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                            // Keep the point under the fingers in place while zooming, then apply the pan.
                            val newOffset = centroid + pan - center - (centroid - center - mapOffset) * (newScale / oldScale)
                            mapScale = newScale
                            mapOffset = clampOffset(newOffset, newScale)
                        }
                    },
            ) {
                val touchSizePx = with(density) { MarkerTouchSize.toPx() }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(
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
                        contentDescription = "TR_Mapa del campus del Instituto Tecnológico de Aguascalientes",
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
        }

        // The campus image comes from Google, so the attribution must stay visible.
        Text(
            text = "TR_Imagen satelital: © Google",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .background(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(4.dp),
                )
                .padding(horizontal = 6.dp, vertical = 2.dp),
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
    Box(
        modifier = modifier
            .graphicsLayer {
                val inverse = 1f / scaleProvider()
                scaleX = inverse
                scaleY = inverse
            }
            .size(MarkerTouchSize)
            .clip(CircleShape)
            .semantics { contentDescription = area.title }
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

/** Colored dot of an area type. Also used in search results and in the area header. */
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
