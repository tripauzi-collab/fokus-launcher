package com.fokus.launcher.data

import androidx.compose.runtime.Immutable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

@Immutable
data class SpotlightMathResult(
    val expression: String,
    val formattedValue: String,
    val rawCopyValue: String
)

enum class SpotlightCommandId {
    TOGGLE_FLASHLIGHT,
    OPEN_CAMERA,
    OPEN_FOCUS_HUB,
    OPEN_WIFI,
    OPEN_BLUETOOTH,
    OPEN_BATTERY,
    OPEN_SOUND,
    OPEN_DISPLAY,
    OPEN_LAUNCHER_SETTINGS
}

@Immutable
data class SpotlightCommand(
    val id: SpotlightCommandId,
    val title: String,
    val subtitle: String,
    val badge: String
)

object SpotlightEngine {

    /**
     * Evaluates arithmetic expressions directly in the search bar (e.g. "250000*12",
     * "(45000+18500)/3", "500000 - 15%", "20% * 150000"). Returns null unless input
     * contains a real arithmetic operator so normal queries stay uncluttered.
     */
    fun evaluateExpression(input: String): SpotlightMathResult? {
        val cleaned = input.trim()
            .replace('×', '*')
            .replace('x', '*')
            .replace('X', '*')
            .replace('÷', '/')
            .replace(',', '.')
            .replace(" ", "")

        if (cleaned.length < 3) return null
        val hasOperator = cleaned.any { it in "+-*/^%" }
        val hasDigit = cleaned.any { it.isDigit() }
        if (!hasOperator || !hasDigit) return null
        if (!cleaned.all { it.isDigit() || it in "+-*/^%.()" }) return null

        val value = runCatching { MathParser(cleaned).parse() }.getOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null

        val symbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val isWhole = abs(value - floor(value)) < 1e-9 && abs(value) < 1e15
        val formatted = if (isWhole) {
            DecimalFormat("#,##0", symbols).format(value.toLong())
        } else {
            DecimalFormat("#,##0.####", symbols).format(value)
        }
        val rawCopy = if (isWhole) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }

        return SpotlightMathResult(
            expression = input.trim(),
            formattedValue = formatted,
            rawCopyValue = rawCopy
        )
    }

    /**
     * Smart fuzzy + acronym app ranking with frequency boost:
     * "wa" -> WhatsApp, "ig" -> Instagram, "yt" -> YouTube, "tkp" -> Tokopedia, "btn" -> balé by BTN.
     */
    fun rankApps(
        apps: List<AppInfo>,
        rawQuery: String,
        launchCounts: Map<String, Int> = emptyMap()
    ): List<AppInfo> {
        val q = rawQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return apps

        val scored = ArrayList<Pair<AppInfo, Int>>(apps.size)
        for (app in apps) {
            val baseScore = scoreApp(app.label, q)
            if (baseScore > 0) {
                val freqBoost = ((launchCounts[app.packageName] ?: 0).coerceAtMost(40)) * 3
                scored.add(app to (baseScore + freqBoost))
            }
        }
        scored.sortWith(
            compareByDescending<Pair<AppInfo, Int>> { it.second }
                .thenBy { it.first.label.lowercase(Locale.ROOT) }
        )
        return scored.map { it.first }
    }

    private fun scoreApp(label: String, q: String): Int {
        val lower = label.lowercase(Locale.ROOT)
        if (lower == q) return 1000
        if (lower.startsWith(q)) return 820 - (lower.length - q.length).coerceAtMost(80)

        // CamelCase + word-initial acronym matching ("WhatsApp" -> "wa", "YouTube" -> "yt", "balé by BTN" -> "bbb")
        val acronym = buildString {
            for (i in label.indices) {
                val c = label[i]
                if (!c.isLetterOrDigit()) continue
                val prev = if (i > 0) label[i - 1] else ' '
                val isWordStart = !prev.isLetterOrDigit()
                val isCamelUpper = i > 0 && c.isUpperCase() && prev.isLowerCase()
                if (isWordStart || isCamelUpper) append(c.lowercaseChar())
            }
        }
        if (acronym == q) return 760
        if (acronym.startsWith(q) && q.length >= 2) return 680

        // Any word starts with query
        val words = lower.split(' ', '-', '_', ':', '.', '/')
        if (words.any { it.startsWith(q) }) return 600

        // Direct substring match
        val subIdx = lower.indexOf(q)
        if (subIdx >= 0) return 460 - subIdx.coerceAtMost(60)

        // Ordered fuzzy subsequence match (only for 2+ chars to avoid noise on single letters)
        if (q.length >= 2) {
            var qi = 0
            var firstMatch = -1
            var lastMatch = -1
            for (i in lower.indices) {
                if (lower[i] == q[qi]) {
                    if (firstMatch == -1) firstMatch = i
                    lastMatch = i
                    qi++
                    if (qi == q.length) break
                }
            }
            if (qi == q.length) {
                val span = (lastMatch - firstMatch + 1).coerceAtLeast(q.length)
                val penalty = ((span - q.length) * 14).coerceAtMost(180)
                return (260 - penalty).coerceAtLeast(40)
            }
        }
        return 0
    }

    /**
     * Matches quick system & launcher commands typed into Fokus Spotlight.
     */
    fun matchCommands(rawQuery: String, isFlashlightOn: Boolean): List<SpotlightCommand> {
        val q = rawQuery.trim().lowercase(Locale.ROOT)
        if (q.length < 2) return emptyList()

        val defs = listOf(
            Pair(
                listOf("senter", "flash", "flashlight", "torch", "lampu"),
                SpotlightCommand(
                    id = SpotlightCommandId.TOGGLE_FLASHLIGHT,
                    title = if (isFlashlightOn) "Matikan Senter LED" else "Nyalakan Senter LED",
                    subtitle = "Kontrol lampu flash kamera belakang",
                    badge = if (isFlashlightOn) "NYALA" else "AKSI"
                )
            ),
            Pair(
                listOf("kamera", "camera", "foto", "cam"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_CAMERA,
                    title = "Buka Kamera",
                    subtitle = "Luncurkan kamera cepat",
                    badge = "AKSI"
                )
            ),
            Pair(
                listOf("fokus", "timer", "pomodoro", "todo", "tugas", "catatan", "hub"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_FOCUS_HUB,
                    title = "Buka Fokus Hub",
                    subtitle = "Checklist Fokus Hari Ini, Timer Pomodoro & Statistik",
                    badge = "HUB"
                )
            ),
            Pair(
                listOf("wifi", "wi-fi", "internet", "jaringan"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_WIFI,
                    title = "Pengaturan Wi-Fi",
                    subtitle = "Buka panel koneksi Wi-Fi sistem",
                    badge = "SISTEM"
                )
            ),
            Pair(
                listOf("bluetooth", "bt", "tws", "audio"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_BLUETOOTH,
                    title = "Pengaturan Bluetooth",
                    subtitle = "Hubungkan perangkat Bluetooth",
                    badge = "SISTEM"
                )
            ),
            Pair(
                listOf("baterai", "battery", "daya"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_BATTERY,
                    title = "Pengaturan Baterai",
                    subtitle = "Lihat penggunaan & hemat daya",
                    badge = "SISTEM"
                )
            ),
            Pair(
                listOf("suara", "volume", "sound", "dering"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_SOUND,
                    title = "Pengaturan Suara",
                    subtitle = "Atur volume & mode dering",
                    badge = "SISTEM"
                )
            ),
            Pair(
                listOf("layar", "display", "kecerahan", "brightness"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_DISPLAY,
                    title = "Pengaturan Layar",
                    subtitle = "Atur kecerahan & refresh rate",
                    badge = "SISTEM"
                )
            ),
            Pair(
                listOf("pengaturan", "setting", "settings", "tema", "template", "font", "ikon", "jeda"),
                SpotlightCommand(
                    id = SpotlightCommandId.OPEN_LAUNCHER_SETTINGS,
                    title = "Pengaturan Fokus Launcher",
                    subtitle = "Template, Font, Ikon, Jeda Sadar & Gesture",
                    badge = "FOKUS"
                )
            )
        )

        return defs.mapNotNull { (keywords, cmd) ->
            if (keywords.any { it.startsWith(q) || q.startsWith(it) || it.contains(q) }) cmd else null
        }.take(3)
    }

    private class MathParser(private val s: String) {
        private var pos = 0

        fun parse(): Double {
            val result = parseExpression()
            if (pos != s.length) error("Unexpected char")
            return result
        }

        private fun parseExpression(): Double {
            var left = parseTerm()
            while (pos < s.length) {
                val op = s[pos]
                if (op == '+' || op == '-') {
                    pos++
                    val isPct = peekTermHasTrailingPercent()
                    val right = parseTermRaw(consumePercent = !isPct)
                    left = if (isPct) {
                        // Shopping-friendly percentage: "500000 - 15%" = 425000
                        if (op == '+') left + (left * right / 100.0) else left - (left * right / 100.0)
                    } else {
                        if (op == '+') left + right else left - right
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun peekTermHasTrailingPercent(): Boolean {
            val save = pos
            if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            val result = pos > start && pos < s.length && s[pos] == '%' &&
                (pos + 1 == s.length || s[pos + 1] in "+-)")
            pos = save
            return result
        }

        private fun parseTerm(): Double = parseTermRaw(consumePercent = true)

        private fun parseTermRaw(consumePercent: Boolean): Double {
            var left = parsePower(consumePercent)
            while (pos < s.length) {
                val op = s[pos]
                if (op == '*' || op == '/') {
                    pos++
                    val right = parsePower(true)
                    left = if (op == '*') left * right else {
                        if (right == 0.0) return Double.NaN
                        left / right
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parsePower(consumePercent: Boolean): Double {
            var base = parseUnary(consumePercent)
            if (pos < s.length && s[pos] == '^') {
                pos++
                val exp = parsePower(true)
                base = base.pow(exp)
            }
            return base
        }

        private fun parseUnary(consumePercent: Boolean): Double {
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseUnary(consumePercent)
            }
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -parseUnary(consumePercent)
            }
            return parsePrimary(consumePercent)
        }

        private fun parsePrimary(consumePercent: Boolean): Double {
            if (pos >= s.length) error("EOF")
            var v = if (s[pos] == '(') {
                pos++
                val inner = parseExpression()
                if (pos >= s.length || s[pos] != ')') error("Unclosed (")
                pos++
                inner
            } else {
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                if (pos == start) error("Expected number")
                s.substring(start, pos).toDouble()
            }
            if (pos < s.length && s[pos] == '%') {
                pos++
                if (consumePercent) {
                    v /= 100.0
                }
            }
            return v
        }
    }
}
