package com.trelleborg.tewra.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.consume
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun SignaturePadDialog(
    role: String,
    onDismiss: () -> Unit,
    onSave: (Bitmap) -> Unit
) {
    var strokes by remember { mutableStateOf(listOf<List<Offset>>()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Capture signature — $role")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(androidx.compose.ui.graphics.Color.White)
                        .border(1.dp, androidx.compose.ui.graphics.Color.Gray)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { start -> strokes = strokes + listOf(start) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        if (strokes.isNotEmpty()) {
                                            val last = strokes.last() + change.position
                                            strokes = strokes.dropLast(1) + listOf(last)
                                        }
                                    }
                                )
                            }
                    ) {
                        strokes.forEach { stroke ->
                            if (stroke.size > 1) {
                                val path = Path().apply {
                                    moveTo(stroke.first().x, stroke.first().y)
                                    stroke.drop(1).forEach { point -> lineTo(point.x, point.y) }
                                }
                                drawPath(path, color = androidx.compose.ui.graphics.Color.Black, style = Stroke(width = 3f))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { strokes = emptyList() }, modifier = Modifier.weight(1f)) { Text("Clear") }
                    Button(
                        onClick = { onSave(renderSignature(strokes)) },
                        enabled = strokes.any { it.size > 1 },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save signature") }
                }
            }
        }
    }
}

private fun renderSignature(strokes: List<List<Offset>>): Bitmap {
    val bitmap = Bitmap.createBitmap(900, 260, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(Color.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        strokeWidth = 6f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val scaleX = 900f / 1080f
    val scaleY = 260f / 420f
    strokes.forEach { stroke ->
        if (stroke.size > 1) {
            val path = android.graphics.Path().apply {
                moveTo(stroke.first().x * scaleX, stroke.first().y * scaleY)
                stroke.drop(1).forEach { point -> lineTo(point.x * scaleX, point.y * scaleY) }
            }
            canvas.drawPath(path, paint)
        }
    }
    return bitmap
}
