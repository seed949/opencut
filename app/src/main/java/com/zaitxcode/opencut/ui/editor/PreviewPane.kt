package com.zaitxcode.opencut.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.zaitxcode.opencut.core.model.MaterialKind
import com.zaitxcode.opencut.core.model.Project
import com.zaitxcode.opencut.core.model.Segment
import com.zaitxcode.opencut.core.render.PreviewRenderer
import androidx.compose.ui.res.stringResource
import com.zaitxcode.opencut.R

/**
 * The preview surface.
 *
 * A [GLSurfaceView] renders the project with OpenGL. The renderer receives an
 * immutable snapshot of the project on every change, so the UI thread never blocks
 * on the GL thread.
 */
@Composable
fun PreviewPane(
    project: Project,
    playheadUs: Long,
    playing: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    /** Selected segment, for dragging text/sticker layers on the preview (Fase 2). */
    selectedSegment: Segment? = null,
    /** Kind of the selected segment's material, or null. */
    selectedMaterialKind: MaterialKind? = null,
    /** Called with the normalised canvas position while dragging a layer. */
    onDragLayer: (Float, Float) -> Unit = { _, _ -> },
    /** Called when a layer drag ends (commits one undo entry). */
    onDragEnd: () -> Unit = {},
    /** Called when a layer drag is cancelled. */
    onDragCancel: () -> Unit = {},
) {
    val context = LocalContext.current
    val renderer = remember { PreviewRenderer(context) }
    val textureView = remember { GlTextureView(context, renderer) }

    DisposableEffect(Unit) {
        onDispose {
            textureView.release()
        }
    }

    LaunchedEffect(project, playheadUs) {
        renderer.state = PreviewRenderer.buildState(project, playheadUs, emptyMap())
    }

    // Size of the preview box, for mapping a touch to canvas coordinates.
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    // Offset between the finger and the layer centre, captured at drag start
    // so the layer does not jump to the finger on the first move.
    var dragOffset by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    val draggable = selectedSegment != null &&
        (selectedMaterialKind == MaterialKind.TEXT || selectedMaterialKind == MaterialKind.STICKER)

    Box(
        modifier = modifier
            .background(Color.Black)
            .onSizeChanged { viewSize = it }
            .pointerInput(project.canvas, draggable, selectedSegment?.id) {
                if (!draggable) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        val segment = selectedSegment ?: return@detectDragGestures
                        val (nx, ny) = toCanvasCoords(offset, viewSize, project)
                        dragOffset = Pair(
                            nx - segment.clip.transform.x,
                            ny - segment.clip.transform.y,
                        )
                    },
                    onDrag = { change, _ ->
                        val (nx, ny) = toCanvasCoords(change.position, viewSize, project)
                        val (ox, oy) = dragOffset ?: Pair(0f, 0f)
                        onDragLayer(
                            (nx - ox).coerceIn(-0.6f, 0.6f),
                            (ny - oy).coerceIn(-0.6f, 0.6f),
                        )
                        change.consume()
                    },
                    onDragEnd = {
                        dragOffset = null
                        onDragEnd()
                    },
                    onDragCancel = {
                        dragOffset = null
                        onDragCancel()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { textureView },
            modifier = Modifier.fillMaxSize(),
        )
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .size(40.dp),
        ) {
            Icon(
                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (playing) stringResource(R.string.editor_pause) else stringResource(R.string.editor_play),
                tint = Color.White,
            )
        }
    }
}

/**
 * Maps a touch position inside the preview box to normalised canvas
 * coordinates (-0.5..0.5 from the canvas centre), honouring the letterbox
 * the renderer uses. The project Y axis grows downwards (see GlUtil), so no
 * vertical flip is applied. (Fase 2, 8 Des 2026.)
 */
private fun toCanvasCoords(
    offset: androidx.compose.ui.geometry.Offset,
    viewSize: IntSize,
    project: Project,
): Pair<Float, Float> {
    if (viewSize.width <= 0 || viewSize.height <= 0) return Pair(0f, 0f)
    val canvasAspect = project.canvas.width.toFloat() / project.canvas.height.toFloat()
    val viewAspect = viewSize.width.toFloat() / viewSize.height.toFloat()
    val (canvasWidth, canvasHeight) = if (viewAspect > canvasAspect) {
        Pair(viewSize.height * canvasAspect, viewSize.height.toFloat())
    } else {
        Pair(viewSize.width.toFloat(), viewSize.width / canvasAspect)
    }
    val left = (viewSize.width - canvasWidth) / 2f
    val top = (viewSize.height - canvasHeight) / 2f
    val nx = (offset.x - left) / canvasWidth - 0.5f
    val ny = (offset.y - top) / canvasHeight - 0.5f
    return Pair(nx, ny)
}
