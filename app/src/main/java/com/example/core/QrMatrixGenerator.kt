package com.example.core

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.security.MessageDigest

/**
 * Pure-Kotlin QR-style cryptographic 2D matrix renderer with deterministic finder patterns,
 * alignment markers, timing tracks, and SHA-256 payload bit-stream for membership passes,
 * time-limited access tokens, and document verification codes.
 */
object QrMatrixGenerator {
  const val MATRIX_SIZE = 29

  fun generateMatrix(payload: String): Array<BooleanArray> {
    val grid = Array(MATRIX_SIZE) { BooleanArray(MATRIX_SIZE) }
    val reserved = Array(MATRIX_SIZE) { BooleanArray(MATRIX_SIZE) }

    fun placeFinder(startR: Int, startC: Int) {
      for (r in -1..7) {
        for (c in -1..7) {
          val rr = startR + r
          val cc = startC + c
          if (rr !in 0 until MATRIX_SIZE || cc !in 0 until MATRIX_SIZE) continue
          reserved[rr][cc] = true
          val inOuter = r in 0..6 && c in 0..6
          val isBorder = r == 0 || r == 6 || c == 0 || c == 6
          val isCenter = r in 2..4 && c in 2..4
          grid[rr][cc] = inOuter && (isBorder || isCenter)
        }
      }
    }

    placeFinder(0, 0)
    placeFinder(0, MATRIX_SIZE - 7)
    placeFinder(MATRIX_SIZE - 7, 0)

    // Alignment pattern at (22, 22)
    for (r in -2..2) {
      for (c in -2..2) {
        val rr = 22 + r
        val cc = 22 + c
        reserved[rr][cc] = true
        val isEdge = kotlin.math.abs(r) == 2 || kotlin.math.abs(c) == 2
        grid[rr][cc] = isEdge || (r == 0 && c == 0)
      }
    }

    // Timing tracks
    for (i in 8 until MATRIX_SIZE - 8) {
      reserved[6][i] = true
      reserved[i][6] = true
      grid[6][i] = i % 2 == 0
      grid[i][6] = i % 2 == 0
    }

    // Derive deterministic payload + integrity digest bits
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    val payloadBytes = payload.toByteArray(Charsets.UTF_8)
    val stream = ByteArray(128)
    for (i in stream.indices) {
      val p = if (payloadBytes.isNotEmpty()) payloadBytes[i % payloadBytes.size].toInt() else 0
      val d = digest[i % digest.size].toInt()
      stream[i] = (p xor d xor (i * 31)).toByte()
    }

    var bitIdx = 0
    for (r in 0 until MATRIX_SIZE) {
      for (c in 0 until MATRIX_SIZE) {
        if (!reserved[r][c]) {
          val byteVal = stream[(bitIdx / 8) % stream.size].toInt()
          val bit = ((byteVal shr (bitIdx % 8)) and 1) == 1
          val mask = ((r + c) % 2 == 0)
          grid[r][c] = bit xor mask
          bitIdx++
        }
      }
    }
    return grid
  }

  fun generateBitmap(payload: String, sizePx: Int = 240): Bitmap {
    val matrix = generateMatrix(payload)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(AndroidColor.WHITE)
    val paint = android.graphics.Paint().apply { color = AndroidColor.parseColor("#0A1120") }
    val quiet = 2
    val totalModules = MATRIX_SIZE + quiet * 2
    val cell = sizePx.toFloat() / totalModules
    for (r in 0 until MATRIX_SIZE) {
      for (c in 0 until MATRIX_SIZE) {
        if (matrix[r][c]) {
          val left = (c + quiet) * cell
          val top = (r + quiet) * cell
          canvas.drawRect(left, top, left + cell, top + cell, paint)
        }
      }
    }
    return bmp
  }

  fun computeDynamicToken(seed: String, memberId: String, windowEpoch30s: Long): String {
    val raw = "$seed|$memberId|$windowEpoch30s"
    val hash =
      MessageDigest.getInstance("SHA-256")
        .digest(raw.toByteArray(Charsets.UTF_8))
        .take(8)
        .joinToString("") { "%02X".format(it) }
    return "BWA:$memberId:$windowEpoch30s:$hash"
  }
}

@Composable
fun AcademyQrCodeView(
  payload: String,
  modifier: Modifier = Modifier,
  darkColor: Color = Color(0xFF0A1120),
  lightColor: Color = Color(0xFFFDFBF5),
) {
  val matrix = remember(payload) { QrMatrixGenerator.generateMatrix(payload) }
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(lightColor)
        .padding(10.dp)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cellW = size.width / QrMatrixGenerator.MATRIX_SIZE
      val cellH = size.height / QrMatrixGenerator.MATRIX_SIZE
      for (r in 0 until QrMatrixGenerator.MATRIX_SIZE) {
        for (c in 0 until QrMatrixGenerator.MATRIX_SIZE) {
          if (matrix[r][c]) {
            drawRect(
              color = darkColor,
              topLeft = Offset(c * cellW, r * cellH),
              size = Size(cellW + 0.5f, cellH + 0.5f),
            )
          }
        }
      }
    }
  }
}
