/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.data.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

object JpegCompressor {
    fun compressJpeg(bytes: ByteArray, targetKb: Int = 800): ByteArray {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
        var scaled: Bitmap? = null
        return try {
            scaled = if (bitmap.width > 1280) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    1280,
                    (1280f * bitmap.height / bitmap.width).toInt(),
                    true
                )
            } else {
                null
            }
            val targetBitmap = scaled ?: bitmap
            ByteArrayOutputStream().also { out ->
                var quality = 85
                do {
                    out.reset()
                    targetBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    quality -= 10
                    if (out.size() <= targetKb * 1024) break
                } while (quality > 20)
            }.toByteArray()
        } finally {
            scaled?.recycle()
            bitmap.recycle()
        }
    }
}
