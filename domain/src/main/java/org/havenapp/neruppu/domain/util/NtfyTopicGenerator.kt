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

package org.havenapp.neruppu.domain.util

import java.security.SecureRandom
import java.util.Random

/**
 * Generates a human-friendly ntfy topic made of "NERUPPU_" followed by four random BIP-39 English words.
 */
class NtfyTopicGenerator(
    private val random: Random = SecureRandom()
) {
    fun generate(): String = buildString {
        append(TOPIC_PREFIX).append('_')
        repeat(WORDS_PER_TOPIC) { index ->
            if (index > 0) append('-')
            append(words[random.nextInt(words.size)])
        }
    }

    private companion object {
        const val TOPIC_PREFIX = "NERUPPU"
        const val WORDS_PER_TOPIC = 4

        val words: List<String> by lazy {
            val stream = NtfyTopicGenerator::class.java.getResourceAsStream("/bip39_english.txt")
                ?: error("Missing BIP-39 English word list resource")
            stream.bufferedReader(Charsets.UTF_8).use { reader ->
                reader.readLines().map { it.trim() }.filter { it.isNotEmpty() }.also { list ->
                    require(list.size == 2048) { "BIP-39 word list must contain 2048 words" }
                }
            }
        }
    }
}
