package com.example.ui.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber

@Composable
fun DesktopWindowFrame(
    window: DesktopWindowInstance,
    isFocused: Boolean,
    appIcon: ImageVector,
    appAccent: Color,
    maxWidthDp: Dp,
    maxHeightDp: Dp,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onMove: (Dp, Dp) -> Unit,
    onResize: (Dp, Dp) -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current

    val isCompactHeight = maxHeightDp < 520.dp
    val titleBarHeight = if (isCompactHeight) 34.dp else 40.dp
    val actualWidth = if (window.isMaximized) maxWidthDp else window.width.coerceAtMost(maxWidthDp)
    val actualHeight = if (window.isMaximized) maxHeightDp else window.height.coerceAtMost(maxHeightDp)
    val actualX = if (window.isMaximized) 0.dp else window.offsetX.coerceIn(0.dp, (maxWidthDp - 80.dp).coerceAtLeast(0.dp))
    val actualY = if (window.isMaximized) 0.dp else window.offsetY.coerceIn(0.dp, (maxHeightDp - 80.dp).coerceAtLeast(0.dp))

    val frameShape = if (window.isMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(10.dp)
    val borderColor = if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f) else SlateBorder

    // Kept mounted in Compose even when minimized so WebViews, YouTube, and Stream Studio never close or reset.
    val retainedModifier = if (window.isMinimized) {
        Modifier
            .zIndex(-100f)
            .graphicsLayer {
                alpha = 0f
                translationX = -25000f
                translationY = -25000f
            }
    } else {
        Modifier.zIndex(window.zIndex.toFloat())
    }

    Surface(
        modifier = retainedModifier
            .offset(x = actualX, y = actualY)
            .width(actualWidth)
            .height(actualHeight)
            .testTag("window_${window.appType.name}")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFocus() },
        shape = frameShape,
        color = GraphiteSurface.copy(alpha = 0.98f),
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (isFocused) 14.dp else 6.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Window Title Bar (Draggable)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(titleBarHeight)
                        .background(if (isFocused) CarbonPanel else Color(0xFF0E1014))
                        .pointerInput(window.id, window.isMaximized) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (!window.isMaximized) {
                                        with(density) {
                                            onMove(dragAmount.x.toDp(), dragAmount.y.toDp())
                                        }
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(appAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = appIcon,
                            contentDescription = window.title,
                            tint = appAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WindowCaptionButton(
                            icon = Icons.Default.Minimize,
                            contentDescription = "Minimize ${window.title}",
                            hoverTint = ThermalAmber,
                            tag = "minimize_${window.appType.name}",
                            onClick = onMinimize
                        )
                        WindowCaptionButton(
                            icon = if (window.isMaximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
                            contentDescription = "Maximize ${window.title}",
                            hoverTint = MaterialTheme.colorScheme.secondary,
                            tag = "maximize_${window.appType.name}",
                            onClick = onToggleMaximize
                        )
                        WindowCaptionButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Close ${window.title}",
                            hoverTint = BroadcastCoral,
                            tag = "close_${window.appType.name}",
                            onClick = onClose
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(SlateBorder.copy(alpha = 0.7f))
                )

                // Window Content
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    content()
                }
            }

            // Bottom-right Resize Handle when in floating windowed mode
            if (!window.isMaximized) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .pointerHoverIcon(PointerIcon.Crosshair)
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    with(density) {
                                        onResize(dragAmount.x.toDp(), dragAmount.y.toDp())
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Resize window",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .padding(3.dp)
                            .size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowCaptionButton(
    icon: ImageVector,
    contentDescription: String,
    hoverTint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isHovered) hoverTint.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (isHovered) hoverTint.copy(alpha = 0.6f) else Color.Transparent,
                shape = CircleShape
            )
            .hoverable(interaction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isHovered) hoverTint else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}
