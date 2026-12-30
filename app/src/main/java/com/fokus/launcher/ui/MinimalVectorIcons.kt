package com.fokus.launcher.ui

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure-vector minimalist line-art icon library (24x24 virtual grid).
 * Zero raster pixel filters or Sobel edge artifacts — razor-sharp at any DPI.
 */
object MinimalVectorIcons {

    fun resolveGlyphKey(packageName: String, label: String, category: Int): String {
        val pkg = packageName.lowercase()
        val lbl = label.lowercase()

        // 1. Direct popular app & Indonesian ecosystem matching
        return when {
            pkg.contains("whatsapp") || lbl.contains("whatsapp") -> "whatsapp"
            pkg.contains("instagram") || lbl == "instagram" -> "instagram"
            pkg.contains("youtube.music") || lbl.contains("yt music") || lbl.contains("youtube music") -> "music"
            pkg.contains("youtube") || lbl == "youtube" -> "youtube"
            pkg.contains("musically") || pkg.contains("trill") || pkg.contains("tiktok") || lbl.contains("tiktok") -> "tiktok"
            pkg.contains("telegram") || lbl.contains("telegram") -> "telegram"
            pkg.contains("spotify") || lbl.contains("spotify") -> "spotify"
            pkg.contains("twitter") || pkg == "com.twitter.android" || lbl == "x" || lbl == "twitter" -> "x_twitter"
            pkg.contains("threads") || lbl == "threads" -> "at_sign"
            pkg.contains("facebook.orca") || lbl.contains("messenger") -> "chat"
            pkg.contains("facebook") || lbl == "facebook" -> "facebook"
            pkg.contains("discord") || lbl == "discord" -> "gamepad"
            pkg.contains("netflix") || pkg.contains("disney") || pkg.contains("vidio") || pkg.contains("viu") ||
                pkg.contains("primevideo") || pkg.contains("hbo") || pkg.contains("bilibili") ||
                pkg.contains("twitch") -> "video"

            // AI Assistants
            pkg.contains("openai") || pkg.contains("chatgpt") || pkg.contains("gemini") ||
                pkg.contains("bard") || pkg.contains("claude") || pkg.contains("anthropic") ||
                pkg.contains("perplexity") || pkg.contains("copilot") || pkg.contains("deepseek") ||
                lbl.contains("chatgpt") || lbl.contains("gemini") || lbl.contains("claude") -> "ai"

            // Google Core
            pkg.contains("chrome") || lbl == "chrome" -> "chrome"
            pkg.contains("firefox") || pkg.contains("brave") || pkg.contains("opera") ||
                pkg.contains("emmx") || pkg.contains("browser") || pkg.contains("duckduckgo") ||
                pkg.contains("ucmobile") || lbl.contains("browser") -> "globe"
            pkg.contains(".gm") || pkg.contains("mail") || pkg.contains("outlook") ||
                pkg.contains("protonmail") || lbl.contains("gmail") || lbl.contains("mail") -> "mail"
            pkg.contains("apps.maps") || pkg.contains("waze") || lbl == "maps" || lbl == "peta" -> "maps"
            pkg.contains("vending") || pkg.contains("playstore") || lbl.contains("play store") ||
                pkg.contains("mipicks") || pkg.contains("getapps") -> "playstore"
            pkg.contains("apps.docs") && !pkg.contains("editors") -> "cloud"
            pkg.contains("drive") || pkg.contains("dropbox") || pkg.contains("onedrive") ||
                pkg.contains("terabox") || lbl.contains("drive") -> "cloud"
            pkg.contains("photos") || pkg.contains("gallery") || lbl.contains("galeri") ||
                lbl.contains("gallery") || lbl.contains("foto") || lbl.contains("photos") -> "gallery"
            pkg.contains("translate") || lbl.contains("translate") || lbl.contains("terjemah") -> "globe"
            pkg.contains("keep") || pkg.contains("notes") || pkg.contains("notion") ||
                pkg.contains("obsidian") || pkg.contains("evernote") || pkg.contains("docs.editors") ||
                lbl.contains("catatan") || lbl.contains("notes") -> "notes"

            // Indonesian Finance, E-Wallet, Banks & Investment
            pkg.contains("dana") || pkg.contains("ovo") || pkg.contains("gopay") ||
                pkg.contains("linkaja") || pkg.contains("shopeepay") || pkg.contains("wallet") ||
                lbl == "dana" || lbl == "ovo" || lbl == "gopay" -> "wallet"
            pkg.contains("bca") || pkg.contains("mandiri") || pkg.contains("livin") ||
                pkg.contains("bri") || pkg.contains("bni") || pkg.contains("wondr") ||
                pkg.contains("jago") || pkg.contains("seabank") || pkg.contains("cimb") ||
                pkg.contains("jenius") || pkg.contains("bank") || pkg.contains("bsi") ||
                pkg.contains("blu.") || pkg.contains("allobank") || pkg.contains("neobank") -> "bank"
            pkg.contains("bibit") || pkg.contains("stockbit") || pkg.contains("ajaib") ||
                pkg.contains("pluang") || pkg.contains("binance") || pkg.contains("pintu") ||
                pkg.contains("indodax") || pkg.contains("tradingview") -> "chart"

            // Indonesian Shopping, Ride & Travel
            pkg.contains("shopee") || pkg.contains("tokopedia") || pkg.contains("lazada") ||
                pkg.contains("blibli") || pkg.contains("bukalapak") || pkg.contains("zalora") ||
                pkg.contains("amazon") || pkg.contains("alfagift") || pkg.contains("klikindomaret") -> "shopping"
            pkg.contains("gojek") || pkg.contains("grab") || pkg.contains("maxim") ||
                pkg.contains("indriver") || pkg.contains("bluebird") || pkg.contains("uber") -> "ride"
            pkg.contains("traveloka") || pkg.contains("tiket") || pkg.contains("agoda") ||
                pkg.contains("booking") || pkg.contains("airbnb") || pkg.contains("kai") -> "plane"
            pkg.contains("telkomsel") || pkg.contains("myxl") || pkg.contains("indosat") ||
                pkg.contains("myim3") || pkg.contains("bima") || pkg.contains("byu") ||
                pkg.contains("smartfren") || pkg.contains("pln") -> "bolt"

            // Dev & Creative
            pkg.contains("github") || pkg.contains("termux") || pkg.contains("vscode") ||
                pkg.contains("gitlab") || lbl.contains("github") || lbl.contains("termux") -> "code"
            pkg.contains("canva") || pkg.contains("lightroom") || pkg.contains("snapseed") ||
                pkg.contains("vsco") || pkg.contains("capcut") || pkg.contains("lemon8") ||
                pkg.contains("picsart") || pkg.contains("thememanager") || lbl.contains("tema") ||
                lbl.contains("themes") -> "palette"

            // System & Poco / HyperOS Essentials
            pkg.contains("dialer") || pkg.contains("telecom") || pkg.contains("incallui") ||
                lbl == "telepon" || lbl == "phone" -> "phone"
            pkg.contains("contacts") || lbl == "kontak" || lbl == "contacts" -> "contacts"
            pkg.contains("messaging") || pkg.contains("mms") || lbl == "pesan" ||
                lbl == "messages" || lbl == "sms" -> "chat"
            pkg.contains("camera") || lbl == "kamera" || lbl == "camera" -> "camera"
            pkg.contains("deskclock") || pkg.contains("clock") || lbl == "jam" || lbl == "clock" -> "clock"
            pkg.contains("calendar") || lbl == "kalender" || lbl == "calendar" -> "calendar"
            pkg.contains("calculator") || lbl.contains("kalkulator") || lbl.contains("calculator") -> "calculator"
            pkg.contains("settings") || lbl == "setelan" || lbl == "pengaturan" || lbl == "settings" -> "settings"
            pkg.contains("filemanager") || pkg.contains("documentsui") || pkg.contains("files") ||
                lbl.contains("file") || lbl.contains("berkas") -> "folder"
            pkg.contains("weather") || lbl.contains("cuaca") || lbl.contains("weather") -> "weather"
            pkg.contains("compass") || lbl.contains("kompas") || lbl.contains("compass") -> "compass"
            pkg.contains("soundrecorder") || pkg.contains("recorder") || lbl.contains("perekam") ||
                lbl.contains("recorder") -> "mic"
            pkg.contains("scanner") || pkg.contains("qr") || lbl.contains("pemindai") ||
                lbl.contains("scanner") -> "qr"
            pkg.contains("security") || pkg.contains("authenticator") || pkg.contains("vpn") ||
                pkg.contains("1password") || pkg.contains("bitwarden") || pkg.contains("cloudflare") ||
                lbl.contains("keamanan") || lbl.contains("security") -> "shield"
            pkg.contains("downloads") || lbl.contains("unduhan") || lbl.contains("download") -> "download"
            pkg.contains("fitness") || pkg.contains("health") || pkg.contains("strava") ||
                pkg.contains("satusehat") || lbl.contains("kesehatan") || lbl.contains("fitness") -> "heart"
            pkg.contains("radio") || pkg.contains("podcast") -> "radio"
            pkg.contains("remotecontroller") || pkg.contains("miremot") || lbl.contains("remote") -> "remote"
            pkg.contains("music") || pkg.contains("soundcloud") || pkg.contains("applemusic") ||
                pkg.contains("deezer") || pkg.contains("resso") || lbl == "musik" || lbl == "music" -> "music"
            pkg.contains("video") || pkg.contains("vlc") || pkg.contains("mxtech") ||
                lbl == "video" -> "video"
            pkg.contains("reddit") || pkg.contains("medium") || pkg.contains("news") ||
                pkg.contains("kompas") || pkg.contains("detik") || pkg.contains("kindle") ||
                pkg.contains("webtoon") || pkg.contains("wattpad") -> "book"

            // Popular Games
            pkg.contains("mobile.legends") || pkg.contains("pubg") || pkg.contains("freefire") ||
                pkg.contains("genshin") || pkg.contains("honkai") || pkg.contains("roblox") ||
                pkg.contains("minecraft") || pkg.contains("supercell") || pkg.contains("steam") ||
                pkg.contains("hoyolab") || pkg.contains("valorant") || pkg.contains("garena") ||
                pkg.contains("mihoyo") || pkg.contains("game") -> "gamepad"

            // 2. Android ApplicationInfo.category smart vector fallback
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> when (category) {
                ApplicationInfo.CATEGORY_GAME -> "gamepad"
                ApplicationInfo.CATEGORY_AUDIO -> "music"
                ApplicationInfo.CATEGORY_VIDEO -> "video"
                ApplicationInfo.CATEGORY_IMAGE -> "gallery"
                ApplicationInfo.CATEGORY_SOCIAL -> "chat"
                ApplicationInfo.CATEGORY_NEWS -> "book"
                ApplicationInfo.CATEGORY_MAPS -> "maps"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> "notes"
                else -> ""
            }

            else -> ""
        }
    }

    /**
     * Draws a pure vector stroke glyph on the given DrawScope (24x24 virtual grid).
     * Returns true if a dedicated vector glyph was drawn, false if caller should draw
     * a crisp minimalist initial badge instead.
     */
    fun drawGlyph(
        scope: DrawScope,
        key: String,
        color: Color,
        strokeWidthFraction: Float = 0.074f
    ): Boolean {
        if (key.isEmpty()) return false
        val w = scope.size.width
        val h = scope.size.height
        val s = minOf(w, h) / 24f
        val ox = (w - 24f * s) / 2f
        val oy = (h - 24f * s) / 2f

        fun x(v: Float) = ox + v * s
        fun y(v: Float) = oy + v * s
        fun pt(vx: Float, vy: Float) = Offset(x(vx), y(vy))

        val strokePx = (minOf(w, h) * strokeWidthFraction).coerceAtLeast(2.2f)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = strokePx * 0.82f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        with(scope) {
            when (key) {
                "whatsapp" -> {
                    // Clean speech circle with bottom-left tail + inner phone curve
                    val p = Path().apply {
                        arcTo(
                            rect = Rect(x(3.5f), y(3.5f), x(20.5f), y(20.5f)),
                            startAngleDegrees = 148f,
                            sweepAngleDegrees = 316f,
                            forceMoveTo = true
                        )
                        lineTo(x(4.2f), y(20.2f))
                        close()
                    }
                    drawPath(p, color, style = stroke)
                    val handset = Path().apply {
                        moveTo(x(9.2f), y(8.8f))
                        cubicTo(x(9.0f), y(12.2f), x(11.8f), y(15.0f), x(15.2f), y(14.8f))
                    }
                    drawPath(handset, color, style = stroke)
                }

                "instagram" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(3.5f, 3.5f),
                        size = Size(17f * s, 17f * s),
                        cornerRadius = CornerRadius(4.8f * s, 4.8f * s),
                        style = stroke
                    )
                    drawCircle(color, radius = 3.8f * s, center = pt(12f, 12f), style = stroke)
                    drawCircle(color, radius = 1.05f * s, center = pt(17.1f, 6.9f))
                }

                "youtube" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(2.6f, 5.4f),
                        size = Size(18.8f * s, 13.2f * s),
                        cornerRadius = CornerRadius(4.0f * s, 4.0f * s),
                        style = stroke
                    )
                    val tri = Path().apply {
                        moveTo(x(10.1f), y(9.1f))
                        lineTo(x(15.3f), y(12.0f))
                        lineTo(x(10.1f), y(14.9f))
                        close()
                    }
                    drawPath(tri, color, style = thinStroke)
                }

                "tiktok" -> {
                    val note = Path().apply {
                        moveTo(x(14.2f), y(4.0f))
                        lineTo(x(14.2f), y(15.2f))
                        cubicTo(x(14.2f), y(18.0f), x(11.8f), y(20.0f), x(9.2f), y(19.6f))
                        cubicTo(x(6.8f), y(19.2f), x(5.8f), y(16.6f), x(7.2f), y(14.6f))
                        cubicTo(x(8.3f), y(13.0f), x(10.5f), y(12.8f), x(11.8f), y(13.6f))
                    }
                    drawPath(note, color, style = stroke)
                    val flag = Path().apply {
                        moveTo(x(14.2f), y(4.2f))
                        cubicTo(x(14.8f), y(7.2f), x(16.9f), y(9.0f), x(19.4f), y(9.2f))
                    }
                    drawPath(flag, color, style = stroke)
                }

                "telegram" -> {
                    val plane = Path().apply {
                        moveTo(x(20.5f), y(4.2f))
                        lineTo(x(3.4f), y(10.8f))
                        lineTo(x(9.8f), y(13.4f))
                        lineTo(x(17.2f), y(19.4f))
                        close()
                    }
                    drawPath(plane, color, style = stroke)
                    drawLine(color, pt(9.8f, 13.4f), pt(19.6f, 5.0f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                }

                "spotify" -> {
                    drawCircle(color, radius = 8.6f * s, center = pt(12f, 12f), style = stroke)
                    val w1 = Path().apply {
                        moveTo(x(7.6f), y(9.6f))
                        quadraticBezierTo(x(12f), y(8.2f), x(16.6f), y(10.0f))
                    }
                    val w2 = Path().apply {
                        moveTo(x(8.4f), y(12.6f))
                        quadraticBezierTo(x(12f), y(11.5f), x(15.6f), y(13.0f))
                    }
                    val w3 = Path().apply {
                        moveTo(x(9.4f), y(15.5f))
                        quadraticBezierTo(x(12f), y(14.7f), x(14.7f), y(15.8f))
                    }
                    drawPath(w1, color, style = thinStroke)
                    drawPath(w2, color, style = thinStroke)
                    drawPath(w3, color, style = thinStroke)
                }

                "chrome" -> {
                    drawCircle(color, radius = 8.6f * s, center = pt(12f, 12f), style = stroke)
                    drawCircle(color, radius = 3.2f * s, center = pt(12f, 12f), style = stroke)
                    drawLine(color, pt(12f, 8.8f), pt(19.8f, 8.8f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawLine(color, pt(9.2f, 13.6f), pt(5.3f, 6.8f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawLine(color, pt(14.8f, 13.6f), pt(10.8f, 20.4f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                }

                "globe" -> {
                    drawCircle(color, radius = 8.6f * s, center = pt(12f, 12f), style = stroke)
                    drawOval(color, topLeft = pt(8.1f, 3.5f), size = Size(7.8f * s, 17f * s), style = thinStroke)
                    drawLine(color, pt(3.6f, 12f), pt(20.4f, 12f), strokeWidth = strokePx * 0.82f, cap = StrokeCap.Round)
                }

                "mail" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(3.0f, 5.4f),
                        size = Size(18f * s, 13.2f * s),
                        cornerRadius = CornerRadius(2.6f * s, 2.6f * s),
                        style = stroke
                    )
                    val flap = Path().apply {
                        moveTo(x(4.2f), y(7.0f))
                        lineTo(x(12f), y(13.0f))
                        lineTo(x(19.8f), y(7.0f))
                    }
                    drawPath(flap, color, style = stroke)
                }

                "maps" -> {
                    val pin = Path().apply {
                        moveTo(x(12f), y(20.6f))
                        cubicTo(x(6.2f), y(15.2f), x(5.2f), y(11.8f), x(5.2f), y(9.6f))
                        cubicTo(x(5.2f), y(5.8f), x(8.2f), y(3.2f), x(12f), y(3.2f))
                        cubicTo(x(15.8f), y(3.2f), x(18.8f), y(5.8f), x(18.8f), y(9.6f))
                        cubicTo(x(18.8f), y(11.8f), x(17.8f), y(15.2f), x(12f), y(20.6f))
                        close()
                    }
                    drawPath(pin, color, style = stroke)
                    drawCircle(color, radius = 2.6f * s, center = pt(12f, 9.6f), style = stroke)
                }

                "phone" -> {
                    val handset = Path().apply {
                        moveTo(x(6.4f), y(4.4f))
                        lineTo(x(9.4f), y(4.4f))
                        lineTo(x(10.6f), y(8.4f))
                        lineTo(x(8.4f), y(10.2f))
                        cubicTo(x(9.6f), y(12.6f), x(11.4f), y(14.4f), x(13.8f), y(15.6f))
                        lineTo(x(15.6f), y(13.4f))
                        lineTo(x(19.6f), y(14.6f))
                        lineTo(x(19.6f), y(17.6f))
                        cubicTo(x(19.6f), y(19.0f), x(18.4f), y(20.0f), x(17.0f), y(19.8f))
                        cubicTo(x(10.2f), y(19.0f), x(5.0f), y(13.8f), x(4.2f), y(7.0f))
                        cubicTo(x(4.0f), y(5.6f), x(5.0f), y(4.4f), x(6.4f), y(4.4f))
                        close()
                    }
                    drawPath(handset, color, style = stroke)
                }

                "chat" -> {
                    val bubble = Path().apply {
                        moveTo(x(4.2f), y(19.6f))
                        lineTo(x(5.6f), y(15.6f))
                        cubicTo(x(4.0f), y(13.8f), x(3.6f), y(11.0f), x(4.8f), y(8.4f))
                        cubicTo(x(6.2f), y(5.4f), x(9.2f), y(4.0f), x(12.4f), y(4.0f))
                        cubicTo(x(17.2f), y(4.0f), x(20.4f), y(7.2f), x(20.4f), y(11.4f))
                        cubicTo(x(20.4f), y(15.6f), x(16.8f), y(18.8f), x(12.0f), y(18.8f))
                        lineTo(x(8.6f), y(18.8f))
                        close()
                    }
                    drawPath(bubble, color, style = stroke)
                    drawCircle(color, radius = 0.95f * s, center = pt(9.0f, 11.4f))
                    drawCircle(color, radius = 0.95f * s, center = pt(12.2f, 11.4f))
                    drawCircle(color, radius = 0.95f * s, center = pt(15.4f, 11.4f))
                }

                "camera" -> {
                    val body = Path().apply {
                        moveTo(x(3.4f), y(8.6f))
                        lineTo(x(7.4f), y(8.6f))
                        lineTo(x(9.0f), y(5.8f))
                        lineTo(x(15.0f), y(5.8f))
                        lineTo(x(16.6f), y(8.6f))
                        lineTo(x(20.6f), y(8.6f))
                        lineTo(x(20.6f), y(18.4f))
                        lineTo(x(3.4f), y(18.4f))
                        close()
                    }
                    drawPath(body, color, style = stroke)
                    drawCircle(color, radius = 3.2f * s, center = pt(12f, 13.4f), style = stroke)
                }

                "gallery" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(3.4f, 4.2f),
                        size = Size(17.2f * s, 15.6f * s),
                        cornerRadius = CornerRadius(3.2f * s, 3.2f * s),
                        style = stroke
                    )
                    drawCircle(color, radius = 1.6f * s, center = pt(8.4f, 9.0f), style = thinStroke)
                    val mtn = Path().apply {
                        moveTo(x(4.8f), y(17.2f))
                        lineTo(x(9.8f), y(12.6f))
                        lineTo(x(13.0f), y(15.4f))
                        lineTo(x(16.0f), y(11.6f))
                        lineTo(x(19.6f), y(16.4f))
                    }
                    drawPath(mtn, color, style = thinStroke)
                }

                "clock" -> {
                    drawCircle(color, radius = 8.6f * s, center = pt(12f, 12f), style = stroke)
                    drawLine(color, pt(12f, 12f), pt(12f, 7.2f), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawLine(color, pt(12f, 12f), pt(15.6f, 14.0f), strokeWidth = strokePx, cap = StrokeCap.Round)
                }

                "calendar" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(3.6f, 5.4f),
                        size = Size(16.8f * s, 15.0f * s),
                        cornerRadius = CornerRadius(3.0f * s, 3.0f * s),
                        style = stroke
                    )
                    drawLine(color, pt(8.2f, 3.4f), pt(8.2f, 6.8f), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawLine(color, pt(15.8f, 3.4f), pt(15.8f, 6.8f), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawLine(color, pt(3.8f, 10.2f), pt(20.2f, 10.2f), strokeWidth = strokePx * 0.85f)
                    drawCircle(color, radius = 1.0f * s, center = pt(8.4f, 14.2f))
                    drawCircle(color, radius = 1.0f * s, center = pt(12.0f, 14.2f))
                    drawCircle(color, radius = 1.0f * s, center = pt(15.6f, 14.2f))
                }

                "calculator" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(4.4f, 3.2f),
                        size = Size(15.2f * s, 17.6f * s),
                        cornerRadius = CornerRadius(3.0f * s, 3.0f * s),
                        style = stroke
                    )
                    drawLine(color, pt(7.6f, 7.4f), pt(16.4f, 7.4f), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawCircle(color, radius = 1.0f * s, center = pt(8.4f, 12.2f))
                    drawCircle(color, radius = 1.0f * s, center = pt(12.0f, 12.2f))
                    drawCircle(color, radius = 1.0f * s, center = pt(15.6f, 12.2f))
                    drawCircle(color, radius = 1.0f * s, center = pt(8.4f, 16.2f))
                    drawCircle(color, radius = 1.0f * s, center = pt(12.0f, 16.2f))
                    drawCircle(color, radius = 1.0f * s, center = pt(15.6f, 16.2f))
                }

                "settings" -> {
                    // Clean 6-sided minimalist nut + inner ring
                    val hex = Path()
                    for (i in 0 until 6) {
                        val a = (i * 60.0 - 30.0) * PI / 180.0
                        val px = x(12f + (8.4f * cos(a)).toFloat())
                        val py = y(12f + (8.4f * sin(a)).toFloat())
                        if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                    }
                    hex.close()
                    drawPath(hex, color, style = stroke)
                    drawCircle(color, radius = 3.1f * s, center = pt(12f, 12f), style = stroke)
                }

                "folder" -> {
                    val folder = Path().apply {
                        moveTo(x(3.4f), y(6.4f))
                        lineTo(x(9.4f), y(6.4f))
                        lineTo(x(11.4f), y(8.8f))
                        lineTo(x(20.6f), y(8.8f))
                        lineTo(x(20.6f), y(18.6f))
                        lineTo(x(3.4f), y(18.6f))
                        close()
                    }
                    drawPath(folder, color, style = stroke)
                }

                "notes" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(4.6f, 3.4f),
                        size = Size(14.8f * s, 17.2f * s),
                        cornerRadius = CornerRadius(2.8f * s, 2.8f * s),
                        style = stroke
                    )
                    drawLine(color, pt(8.2f, 8.6f), pt(15.8f, 8.6f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawLine(color, pt(8.2f, 12.2f), pt(15.8f, 12.2f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawLine(color, pt(8.2f, 15.8f), pt(12.6f, 15.8f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                }

                "music" -> {
                    val beam = Path().apply {
                        moveTo(x(9.4f), y(16.8f))
                        lineTo(x(9.4f), y(6.4f))
                        lineTo(x(18.8f), y(4.6f))
                        lineTo(x(18.8f), y(15.0f))
                    }
                    drawPath(beam, color, style = stroke)
                    drawCircle(color, radius = 2.4f * s, center = pt(7.0f, 16.8f), style = stroke)
                    drawCircle(color, radius = 2.4f * s, center = pt(16.4f, 15.0f), style = stroke)
                }

                "video" -> {
                    drawCircle(color, radius = 8.6f * s, center = pt(12f, 12f), style = stroke)
                    val tri = Path().apply {
                        moveTo(x(10.0f), y(8.4f))
                        lineTo(x(16.0f), y(12.0f))
                        lineTo(x(10.0f), y(15.6f))
                        close()
                    }
                    drawPath(tri, color, style = thinStroke)
                }

                "playstore" -> {
                    val tri = Path().apply {
                        moveTo(x(5.6f), y(4.2f))
                        lineTo(x(19.6f), y(12.0f))
                        lineTo(x(5.6f), y(19.8f))
                        close()
                    }
                    drawPath(tri, color, style = stroke)
                    drawLine(color, pt(6.2f, 4.8f), pt(14.8f, 14.6f), strokeWidth = strokePx * 0.72f, cap = StrokeCap.Round)
                    drawLine(color, pt(6.2f, 19.2f), pt(14.8f, 9.4f), strokeWidth = strokePx * 0.72f, cap = StrokeCap.Round)
                }

                "cloud" -> {
                    val cloud = Path().apply {
                        moveTo(x(7.4f), y(18.0f))
                        lineTo(x(16.8f), y(18.0f))
                        cubicTo(x(19.8f), y(18.0f), x(21.0f), y(14.8f), x(19.4f), y(12.6f))
                        cubicTo(x(18.5f), y(11.4f), x(17.2f), y(11.0f), x(16.4f), y(11.0f))
                        cubicTo(x(16.0f), y(7.6f), x(13.0f), y(5.6f), x(9.8f), y(6.6f))
                        cubicTo(x(7.4f), y(7.4f), x(6.4f), y(9.6f), x(6.6f), y(11.4f))
                        cubicTo(x(4.2f), y(11.8f), x(3.0f), y(14.0f), x(4.0f), y(16.2f))
                        cubicTo(x(4.6f), y(17.4f), x(5.8f), y(18.0f), x(7.4f), y(18.0f))
                        close()
                    }
                    drawPath(cloud, color, style = stroke)
                }

                "x_twitter" -> {
                    drawLine(color, pt(4.6f, 4.6f), pt(19.4f, 19.4f), strokeWidth = strokePx * 1.15f, cap = StrokeCap.Round)
                    drawLine(color, pt(19.4f, 4.6f), pt(4.6f, 19.4f), strokeWidth = strokePx * 1.15f, cap = StrokeCap.Round)
                }

                "at_sign" -> {
                    drawCircle(color, radius = 3.2f * s, center = pt(12f, 12f), style = stroke)
                    val outer = Path().apply {
                        arcTo(
                            rect = Rect(x(3.8f), y(3.8f), x(20.2f), y(20.2f)),
                            startAngleDegrees = 40f,
                            sweepAngleDegrees = 310f,
                            forceMoveTo = true
                        )
                        lineTo(x(15.2f), y(15.2f))
                    }
                    drawPath(outer, color, style = stroke)
                }

                "facebook" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(3.6f, 3.6f),
                        size = Size(16.8f * s, 16.8f * s),
                        cornerRadius = CornerRadius(4.2f * s, 4.2f * s),
                        style = stroke
                    )
                    val fPath = Path().apply {
                        moveTo(x(13.0f), y(20.0f))
                        lineTo(x(13.0f), y(10.6f))
                        cubicTo(x(13.0f), y(8.4f), x(14.2f), y(7.6f), x(16.0f), y(7.6f))
                    }
                    drawPath(fPath, color, style = stroke)
                    drawLine(color, pt(10.2f, 12.6f), pt(15.8f, 12.6f), strokeWidth = strokePx, cap = StrokeCap.Round)
                }

                "gamepad" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(2.8f, 6.8f),
                        size = Size(18.4f * s, 10.6f * s),
                        cornerRadius = CornerRadius(5.2f * s, 5.2f * s),
                        style = stroke
                    )
                    drawLine(color, pt(6.6f, 12.1f), pt(10.2f, 12.1f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawLine(color, pt(8.4f, 10.3f), pt(8.4f, 13.9f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawCircle(color, radius = 1.0f * s, center = pt(15.0f, 10.9f))
                    drawCircle(color, radius = 1.0f * s, center = pt(17.2f, 13.1f))
                }

                "shopping" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(4.4f, 7.6f),
                        size = Size(15.2f * s, 12.8f * s),
                        cornerRadius = CornerRadius(2.8f * s, 2.8f * s),
                        style = stroke
                    )
                    val handle = Path().apply {
                        arcTo(
                            rect = Rect(x(8.4f), y(3.6f), x(15.6f), y(11.2f)),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 180f,
                            forceMoveTo = true
                        )
                    }
                    drawPath(handle, color, style = stroke)
                }

                "wallet" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(3.4f, 5.6f),
                        size = Size(17.2f * s, 13.0f * s),
                        cornerRadius = CornerRadius(3.0f * s, 3.0f * s),
                        style = stroke
                    )
                    drawRoundRect(
                        color = color,
                        topLeft = pt(14.2f, 10.0f),
                        size = Size(6.4f * s, 4.4f * s),
                        cornerRadius = CornerRadius(1.6f * s, 1.6f * s),
                        style = thinStroke
                    )
                    drawCircle(color, radius = 0.9f * s, center = pt(16.6f, 12.2f))
                }

                "bank" -> {
                    val roof = Path().apply {
                        moveTo(x(3.4f), y(9.2f))
                        lineTo(x(12.0f), y(4.0f))
                        lineTo(x(20.6f), y(9.2f))
                        close()
                    }
                    drawPath(roof, color, style = stroke)
                    drawLine(color, pt(6.6f, 10.2f), pt(6.6f, 17.6f), strokeWidth = strokePx * 0.9f, cap = StrokeCap.Round)
                    drawLine(color, pt(12.0f, 10.2f), pt(12.0f, 17.6f), strokeWidth = strokePx * 0.9f, cap = StrokeCap.Round)
                    drawLine(color, pt(17.4f, 10.2f), pt(17.4f, 17.6f), strokeWidth = strokePx * 0.9f, cap = StrokeCap.Round)
                    drawLine(color, pt(3.6f, 19.6f), pt(20.4f, 19.6f), strokeWidth = strokePx, cap = StrokeCap.Round)
                }

                "ride" -> {
                    drawCircle(color, radius = 8.4f * s, center = pt(12f, 12f), style = stroke)
                    drawCircle(color, radius = 2.1f * s, center = pt(12f, 12f), style = thinStroke)
                    drawLine(color, pt(4.2f, 10.8f), pt(10.0f, 11.4f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawLine(color, pt(19.8f, 10.8f), pt(14.0f, 11.4f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                    drawLine(color, pt(12f, 14.2f), pt(12f, 20.0f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                }

                "ai" -> {
                    // Clean 4-point editorial star sparkle
                    val star = Path().apply {
                        moveTo(x(12f), y(3.0f))
                        quadraticBezierTo(x(12.8f), y(11.2f), x(21.0f), y(12.0f))
                        quadraticBezierTo(x(12.8f), y(12.8f), x(12.0f), y(21.0f))
                        quadraticBezierTo(x(11.2f), y(12.8f), x(3.0f), y(12.0f))
                        quadraticBezierTo(x(11.2f), y(11.2f), x(12.0f), y(3.0f))
                        close()
                    }
                    drawPath(star, color, style = stroke)
                }

                "code" -> {
                    val left = Path().apply {
                        moveTo(x(8.8f), y(7.0f))
                        lineTo(x(3.8f), y(12.0f))
                        lineTo(x(8.8f), y(17.0f))
                    }
                    val right = Path().apply {
                        moveTo(x(15.2f), y(7.0f))
                        lineTo(x(20.2f), y(12.0f))
                        lineTo(x(15.2f), y(17.0f))
                    }
                    drawPath(left, color, style = stroke)
                    drawPath(right, color, style = stroke)
                    drawLine(color, pt(13.4f, 5.8f), pt(10.6f, 18.2f), strokeWidth = strokePx * 0.85f, cap = StrokeCap.Round)
                }

                "weather" -> {
                    drawCircle(color, radius = 4.2f * s, center = pt(15.0f, 8.6f), style = thinStroke)
                    val cloud = Path().apply {
                        moveTo(x(6.2f), y(18.6f))
                        lineTo(x(15.6f), y(18.6f))
                        cubicTo(x(18.2f), y(18.6f), x(19.0f), y(15.6f), x(17.2f), y(14.0f))
                        cubicTo(x(16.0f), y(13.0f), x(14.8f), y(13.2f), x(14.2f), y(13.2f))
                        cubicTo(x(13.6f), y(10.2f), x(10.2f), y(9.2f), x(8.2f), y(11.4f))
                        cubicTo(x(7.4f), y(12.2f), x(7.2f), y(13.2f), x(7.2f), y(13.6f))
                        cubicTo(x(4.4f), y(13.8f), x(3.6f), y(18.6f), x(6.2f), y(18.6f))
                        close()
                    }
                    drawPath(cloud, color, style = stroke)
                }

                "compass" -> {
                    drawCircle(color, radius = 8.6f * s, center = pt(12f, 12f), style = stroke)
                    val needle = Path().apply {
                        moveTo(x(15.6f), y(8.4f))
                        lineTo(x(13.4f), y(13.4f))
                        lineTo(x(8.4f), y(15.6f))
                        lineTo(x(10.6f), y(10.6f))
                        close()
                    }
                    drawPath(needle, color, style = thinStroke)
                }

                "shield" -> {
                    val shield = Path().apply {
                        moveTo(x(12f), y(3.2f))
                        lineTo(x(19.2f), y(6.2f))
                        lineTo(x(19.2f), y(12.2f))
                        cubicTo(x(19.2f), y(16.4f), x(16.0f), y(19.2f), x(12f), y(20.8f))
                        cubicTo(x(8.0f), y(19.2f), x(4.8f), y(16.4f), x(4.8f), y(12.2f))
                        lineTo(x(4.8f), y(6.2f))
                        close()
                    }
                    drawPath(shield, color, style = stroke)
                    val check = Path().apply {
                        moveTo(x(9.0f), y(12.0f))
                        lineTo(x(11.2f), y(14.2f))
                        lineTo(x(15.4f), y(9.8f))
                    }
                    drawPath(check, color, style = thinStroke)
                }

                "contacts" -> {
                    drawCircle(color, radius = 3.6f * s, center = pt(12f, 8.2f), style = stroke)
                    val shoulders = Path().apply {
                        moveTo(x(5.0f), y(19.6f))
                        cubicTo(x(5.4f), y(15.2f), x(8.4f), y(13.6f), x(12f), y(13.6f))
                        cubicTo(x(15.6f), y(13.6f), x(18.6f), y(15.2f), x(19.0f), y(19.6f))
                    }
                    drawPath(shoulders, color, style = stroke)
                }

                "mic" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(9.0f, 3.6f),
                        size = Size(6.0f * s, 10.0f * s),
                        cornerRadius = CornerRadius(3.0f * s, 3.0f * s),
                        style = stroke
                    )
                    val cup = Path().apply {
                        arcTo(
                            rect = Rect(x(6.0f), y(6.6f), x(18.0f), y(16.8f)),
                            startAngleDegrees = 0f,
                            sweepAngleDegrees = 180f,
                            forceMoveTo = true
                        )
                    }
                    drawPath(cup, color, style = stroke)
                    drawLine(color, pt(12f, 16.8f), pt(12f, 20.4f), strokeWidth = strokePx, cap = StrokeCap.Round)
                    drawLine(color, pt(9.0f, 20.4f), pt(15.0f, 20.4f), strokeWidth = strokePx, cap = StrokeCap.Round)
                }

                "heart" -> {
                    val heart = Path().apply {
                        moveTo(x(12f), y(19.6f))
                        cubicTo(x(4.4f), y(14.6f), x(3.6f), y(9.2f), x(6.4f), y(6.4f))
                        cubicTo(x(8.4f), y(4.4f), x(11.0f), y(5.6f), x(12f), y(7.6f))
                        cubicTo(x(13.0f), y(5.6f), x(15.6f), y(4.4f), x(17.6f), y(6.4f))
                        cubicTo(x(20.4f), y(9.2f), x(19.6f), y(14.6f), x(12f), y(19.6f))
                        close()
                    }
                    drawPath(heart, color, style = stroke)
                }

                "book" -> {
                    val leftPage = Path().apply {
                        moveTo(x(12f), y(6.2f))
                        cubicTo(x(9.4f), y(4.6f), x(6.2f), y(4.6f), x(3.6f), y(5.6f))
                        lineTo(x(3.6f), y(18.2f))
                        cubicTo(x(6.2f), y(17.2f), x(9.4f), y(17.4f), x(12f), y(19.0f))
                        close()
                    }
                    val rightPage = Path().apply {
                        moveTo(x(12f), y(6.2f))
                        cubicTo(x(14.6f), y(4.6f), x(17.8f), y(4.6f), x(20.4f), y(5.6f))
                        lineTo(x(20.4f), y(18.2f))
                        cubicTo(x(17.8f), y(17.2f), x(14.6f), y(17.4f), x(12f), y(19.0f))
                        close()
                    }
                    drawPath(leftPage, color, style = stroke)
                    drawPath(rightPage, color, style = stroke)
                }

                "download" -> {
                    drawLine(color, pt(12f, 4.0f), pt(12f, 15.2f), strokeWidth = strokePx, cap = StrokeCap.Round)
                    val arrow = Path().apply {
                        moveTo(x(7.6f), y(11.4f))
                        lineTo(x(12f), y(15.8f))
                        lineTo(x(16.4f), y(11.4f))
                    }
                    drawPath(arrow, color, style = stroke)
                    val tray = Path().apply {
                        moveTo(x(4.4f), y(16.2f))
                        lineTo(x(4.4f), y(19.4f))
                        lineTo(x(19.6f), y(19.4f))
                        lineTo(x(19.6f), y(16.2f))
                    }
                    drawPath(tray, color, style = stroke)
                }

                "qr" -> {
                    // 4 crisp corner brackets + center scan line
                    val corners = Path().apply {
                        moveTo(x(4.0f), y(8.2f)); lineTo(x(4.0f), y(4.0f)); lineTo(x(8.2f), y(4.0f))
                        moveTo(x(15.8f), y(4.0f)); lineTo(x(20.0f), y(4.0f)); lineTo(x(20.0f), y(8.2f))
                        moveTo(x(4.0f), y(15.8f)); lineTo(x(4.0f), y(20.0f)); lineTo(x(8.2f), y(20.0f))
                        moveTo(x(15.8f), y(20.0f)); lineTo(x(20.0f), y(20.0f)); lineTo(x(20.0f), y(15.8f))
                    }
                    drawPath(corners, color, style = stroke)
                    drawLine(color, pt(6.4f, 12f), pt(17.6f, 12f), strokeWidth = strokePx * 0.9f, cap = StrokeCap.Round)
                }

                "palette" -> {
                    drawCircle(color, radius = 8.4f * s, center = pt(12f, 12f), style = stroke)
                    drawCircle(color, radius = 1.3f * s, center = pt(8.8f, 9.2f))
                    drawCircle(color, radius = 1.3f * s, center = pt(13.6f, 8.2f))
                    drawCircle(color, radius = 1.3f * s, center = pt(16.2f, 12.2f))
                    drawCircle(color, radius = 1.8f * s, center = pt(11.6f, 15.2f), style = thinStroke)
                }

                "plane" -> {
                    val plane = Path().apply {
                        moveTo(x(12f), y(3.2f))
                        lineTo(x(12f), y(20.2f))
                        moveTo(x(4.0f), y(13.2f))
                        lineTo(x(12f), y(8.4f))
                        lineTo(x(20.0f), y(13.2f))
                        moveTo(x(8.6f), y(19.2f))
                        lineTo(x(12f), y(17.0f))
                        lineTo(x(15.4f), y(19.2f))
                    }
                    drawPath(plane, color, style = stroke)
                }

                "bolt" -> {
                    val bolt = Path().apply {
                        moveTo(x(13.4f), y(3.2f))
                        lineTo(x(5.6f), y(13.0f))
                        lineTo(x(11.6f), y(13.0f))
                        lineTo(x(10.6f), y(20.8f))
                        lineTo(x(18.4f), y(11.0f))
                        lineTo(x(12.4f), y(11.0f))
                        close()
                    }
                    drawPath(bolt, color, style = stroke)
                }

                "chart" -> {
                    val line = Path().apply {
                        moveTo(x(3.8f), y(17.0f))
                        lineTo(x(9.4f), y(11.6f))
                        lineTo(x(13.2f), y(14.8f))
                        lineTo(x(20.0f), y(7.0f))
                    }
                    drawPath(line, color, style = stroke)
                    val head = Path().apply {
                        moveTo(x(15.6f), y(7.0f))
                        lineTo(x(20.0f), y(7.0f))
                        lineTo(x(20.0f), y(11.4f))
                    }
                    drawPath(head, color, style = stroke)
                }

                "radio" -> {
                    drawCircle(color, radius = 1.6f * s, center = pt(12f, 12f))
                    val innerL = Path().apply {
                        arcTo(Rect(x(7.4f), y(7.4f), x(16.6f), y(16.6f)), 135f, 90f, true)
                    }
                    val innerR = Path().apply {
                        arcTo(Rect(x(7.4f), y(7.4f), x(16.6f), y(16.6f)), -45f, 90f, true)
                    }
                    val outerL = Path().apply {
                        arcTo(Rect(x(3.8f), y(3.8f), x(20.2f), y(20.2f)), 135f, 90f, true)
                    }
                    val outerR = Path().apply {
                        arcTo(Rect(x(3.8f), y(3.8f), x(20.2f), y(20.2f)), -45f, 90f, true)
                    }
                    drawPath(innerL, color, style = thinStroke)
                    drawPath(innerR, color, style = thinStroke)
                    drawPath(outerL, color, style = thinStroke)
                    drawPath(outerR, color, style = thinStroke)
                }

                "remote" -> {
                    drawRoundRect(
                        color = color,
                        topLeft = pt(3.2f, 4.4f),
                        size = Size(17.6f * s, 12.6f * s),
                        cornerRadius = CornerRadius(2.8f * s, 2.8f * s),
                        style = stroke
                    )
                    drawLine(color, pt(8.4f, 19.6f), pt(15.6f, 19.6f), strokeWidth = strokePx, cap = StrokeCap.Round)
                }

                else -> return false
            }
        }
        return true
    }
}
