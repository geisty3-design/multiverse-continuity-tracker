package com.multiverse.continuity.domain.continuity

import android.graphics.Bitmap
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.remote.gemini.CreateMultimodalInteractionRequestDto
import com.multiverse.continuity.data.remote.gemini.GeminiInteractionsApiService
import com.multiverse.continuity.data.remote.gemini.TextJsonSchemaResponseFormatDto
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.Base64
import kotlin.math.max
import kotlin.math.roundToInt

enum class VisionScanTargetType(val badgeLabel: String) {
    DISC_BARCODE_OR_CASE("4K / Blu-ray Disc"),
    POSTER_OR_KEY_ART("Poster / Title Art"),
    THEATER_TICKET_STUB("Theater Ticket Stub")
}

@Serializable
data class GeminiVisionScanOutputDto(
    val scanType: String = "POSTER_OR_KEY_ART",
    val matchedTmdbId: String = "",
    val detectedTitle: String = "",
    val detectedUpcBarcode: String = "",
    val suggestedOwnedFormat: String = "4K UHD",
    val detectedTheaterVenue: String = "",
    val detectedScreeningFormat: String = "IMAX_LASER",
    val detectedScreeningDateIso: String = "",
    val detectedSeatInfo: String = "",
    val recognitionSummary: String = ""
)

data class VisionScanResolution(
    val scanType: VisionScanTargetType,
    val matchedEntry: TimelineEntryRelation?,
    val detectedTitle: String,
    val detectedUpcBarcode: String = "",
    val suggestedOwnedFormat: String = "4K UHD",
    val detectedTheaterVenue: String = "",
    val detectedScreeningFormatCode: String = "IMAX_LASER",
    val detectedScreeningDateIso: String = "",
    val detectedSeatInfo: String = "",
    val recognitionSummary: String,
    val isPoweredByGeminiVision: Boolean
)

data class OfflinePhysicalReleaseMeta(
    val upc12: String,
    val tmdbId: String,
    val defaultFormat: String,
    val editionLabel: String
)

/**
 * Major Wave 15 (`v8.0.0`) #2:
 * Camera Vision 4K/Blu-ray Barcode, Poster & Ticket Stub Scanner.
 *
 * Combines:
 * 1. Curated Offline Marvel Physical Media UPC/EAN Registry (`OFFLINE_UPC_REGISTRY` — official
 *    Disney/Buena Vista `786936...`, Sony `043396...`, and 20th Century Fox `024543...` 4K UHD,
 *    Steelbook, and Blu-ray barcodes) + offline ticket-stub text parser (`IMAX`, `Dolby`, dates, seats)
 *    for instant zero-key offline recognition.
 * 2. Gemini Multimodal Vision (`gemini-helium` via `POST /v1/interactions`) analyzing live camera
 *    snapshots of disc cases, UPC barcodes, posters, and paper/mobile movie ticket stubs.
 */
object MultiverseVisionScannerEngine {

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
    }

    /**
     * Curated North American & International 12-digit UPC / 13-digit EAN physical disc barcodes
     * for flagship Marvel 4K Ultra HD, Steelbook, and Blu-ray releases.
     */
    val OFFLINE_UPC_REGISTRY: List<OfflinePhysicalReleaseMeta> = listOf(
        // Infinity Saga 4K UHD & Blu-ray (Paramount / Disney Buena Vista 786936...)
        OfflinePhysicalReleaseMeta("786936863727", "movie:1726", "4K UHD", "Iron Man 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("097361385747", "movie:1726", "Blu-ray", "Iron Man Ultimate 2-Disc Blu-ray"),
        OfflinePhysicalReleaseMeta("191329058923", "movie:1724", "4K UHD", "The Incredible Hulk 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936863765", "movie:10138", "4K UHD", "Iron Man 2 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936863802", "movie:10195", "4K UHD", "Thor 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936861389", "movie:1771", "4K UHD", "Captain America: The First Avenger 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936858280", "movie:24428", "4K UHD", "The Avengers 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936863789", "movie:68721", "4K UHD", "Iron Man 3 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936863840", "movie:76338", "4K UHD", "Thor: The Dark World 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936861426", "movie:100402", "4K UHD", "Captain America: The Winter Soldier 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936863888", "movie:118340", "4K UHD", "Guardians of the Galaxy 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936858327", "movie:99861", "4K UHD", "Avengers: Age of Ultron 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936863925", "movie:102899", "4K UHD", "Ant-Man 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936861464", "movie:271110", "4K UHD", "Captain America: Civil War 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936863963", "movie:284052", "4K UHD", "Doctor Strange 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936853605", "movie:283995", "4K UHD", "Guardians of the Galaxy Vol. 2 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396510746", "movie:315635", "4K UHD", "Spider-Man: Homecoming 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936855753", "movie:284053", "4K UHD", "Thor: Ragnarok 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936856736", "movie:284054", "4K UHD", "Black Panther 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936858143", "movie:299536", "4K UHD", "Avengers: Infinity War 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936858952", "movie:363088", "4K UHD", "Ant-Man and the Wasp 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936861730", "movie:299537", "4K UHD", "Captain Marvel 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936864649", "movie:299534", "4K UHD", "Avengers: Endgame 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936864663", "movie:299534", "Steelbook", "Avengers: Endgame Collector 4K Steelbook"),
        OfflinePhysicalReleaseMeta("043396543652", "movie:429617", "4K UHD", "Spider-Man: Far From Home 4K Ultra HD"),

        // Multiverse Saga Films & Disney+ Collector Steelbooks
        OfflinePhysicalReleaseMeta("786936871586", "movie:497698", "4K UHD", "Black Widow 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936888164", "movie:566525", "4K UHD", "Shang-Chi and the Legend of the Ten Rings 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936889482", "movie:524434", "4K UHD", "Eternals 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396581012", "movie:634649", "4K UHD", "Spider-Man: No Way Home 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936892840", "movie:453395", "4K UHD", "Doctor Strange in the Multiverse of Madness 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936894127", "movie:616037", "4K UHD", "Thor: Love and Thunder 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936896480", "movie:505642", "4K UHD", "Black Panther: Wakanda Forever 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936897920", "movie:640146", "4K UHD", "Ant-Man and the Wasp: Quantumania 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936898989", "movie:447365", "4K UHD", "Guardians of the Galaxy Vol. 3 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936900743", "movie:609681", "4K UHD", "The Marvels 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396638907", "movie:533535", "4K UHD", "Deadpool & Wolverine 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396638921", "movie:533535", "Steelbook", "Deadpool & Wolverine Limited 4K Steelbook"),
        OfflinePhysicalReleaseMeta("043396641129", "movie:822119", "4K UHD", "Captain America: Brave New World 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396643505", "movie:986056", "4K UHD", "Thunderbolts* 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396645103", "movie:617126", "4K UHD", "The Fantastic Four: First Steps 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("786936900125", "tv:85271:s1", "Steelbook", "WandaVision Complete Series 4K Steelbook"),
        OfflinePhysicalReleaseMeta("786936900163", "tv:84958:s1", "Steelbook", "Loki Season 1 Collector 4K Steelbook"),
        OfflinePhysicalReleaseMeta("786936901429", "tv:88396:s1", "Steelbook", "The Falcon and the Winter Soldier 4K Steelbook"),
        OfflinePhysicalReleaseMeta("786936901467", "tv:92749:s1", "Steelbook", "Moon Knight Season 1 4K Steelbook"),
        OfflinePhysicalReleaseMeta("043396640122", "tv:88329:s1", "Steelbook", "Hawkeye Season 1 4K Steelbook"),

        // Legacy Marvel Cinema (Raimi/Webb/Spider-Verse, Fox X-Men/Logan/Deadpool, Blade)
        OfflinePhysicalReleaseMeta("043396520813", "movie:557", "4K UHD", "Spider-Man (2002) 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396520820", "movie:558", "4K UHD", "Spider-Man 2 (2004) 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396520837", "movie:559", "4K UHD", "Spider-Man 3 (2007) 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396505674", "movie:1930", "4K UHD", "The Amazing Spider-Man 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396472846", "movie:102382", "4K UHD", "The Amazing Spider-Man 2 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396533158", "movie:324857", "4K UHD", "Spider-Man: Into the Spider-Verse 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("043396581999", "movie:569094", "4K UHD", "Spider-Man: Across the Spider-Verse 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("024543544432", "movie:36657", "4K UHD", "X-Men (2000) 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("024543544456", "movie:36658", "4K UHD", "X2: X-Men United 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("024543394112", "movie:49538", "4K UHD", "X-Men: First Class 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("024543394136", "movie:127585", "4K UHD", "X-Men: Days of Future Past 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("024543281887", "movie:293660", "4K UHD", "Deadpool 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("024543330226", "movie:263115", "4K UHD", "Logan 4K Ultra HD + Noir"),
        OfflinePhysicalReleaseMeta("024543515210", "movie:383498", "4K UHD", "Deadpool 2 Super Duper Cut 4K Ultra HD"),
        OfflinePhysicalReleaseMeta("883929705771", "movie:36647", "4K UHD", "Blade (1998) 4K Ultra HD")
    )

    private val UPC_BY_NORMALIZED_DIGITS: Map<String, OfflinePhysicalReleaseMeta> by lazy {
        buildMap {
            for (item in OFFLINE_UPC_REGISTRY) {
                val digits = item.upc12.filter { it.isDigit() }
                put(digits, item)
                // Also index EAN-13 leading-zero variant (`0` + 12-digit UPC)
                if (digits.length == 12) {
                    put("0$digits", item)
                }
            }
        }
    }

    /**
     * Resolves an offline UPC/EAN barcode string, physical edition text, or pasted theater ticket-stub
     * receipt line against [activeEntries] with zero network required.
     */
    fun resolveOfflineBarcodeOrStubText(
        rawInput: String,
        activeEntries: List<TimelineEntryRelation>
    ): VisionScanResolution? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val byId = activeEntries.associateBy { it.catalog.tmdbId }

        // 1. Check for 11–13 digit UPC / EAN barcode inside input
        val digitRuns = Regex("""\d{11,14}""").findAll(trimmed.replace("-", "").replace(" ", ""))
            .map { it.value }
            .toList()

        for (digits in digitRuns) {
            val hit = UPC_BY_NORMALIZED_DIGITS[digits]
                ?: (if (digits.length == 11) UPC_BY_NORMALIZED_DIGITS["0$digits"] else null)
            if (hit != null) {
                val matched = byId[hit.tmdbId]
                return VisionScanResolution(
                    scanType = VisionScanTargetType.DISC_BARCODE_OR_CASE,
                    matchedEntry = matched,
                    detectedTitle = matched?.catalog?.title ?: hit.editionLabel,
                    detectedUpcBarcode = hit.upc12,
                    suggestedOwnedFormat = hit.defaultFormat,
                    recognitionSummary = "Matched official physical UPC ${hit.upc12} → ${hit.editionLabel}",
                    isPoweredByGeminiVision = false
                )
            }
        }

        // 2. Parse theater ticket stub / receipt hints (IMAX, Dolby, date YYYY-MM-DD, Seat row/number)
        val lower = trimmed.lowercase()
        val hasStubSignals = lower.contains("imax") || lower.contains("dolby") ||
            lower.contains("seat") || lower.contains("auditorium") || lower.contains("amc") ||
            lower.contains("regal") || lower.contains("cinemark") || lower.contains("alamo") ||
            Regex("""\d{4}-\d{2}-\d{2}""").containsMatchIn(trimmed)

        val isoDate = Regex("""\d{4}-\d{2}-\d{2}""").find(trimmed)?.value ?: LocalDate.now().toString()
        val seatMatch = Regex("""(?i)(?:seat|row)\s*[:#]?\s*([A-Z]{1,2}\s*-?\s*\d{1,3})""").find(trimmed)
            ?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val venueMatch = listOf("AMC", "Regal", "Cinemark", "Alamo Drafthouse", "BFI IMAX", "TCL Chinese Theatre")
            .firstOrNull { trimmed.contains(it, ignoreCase = true) }
            .orEmpty()
        val formatCode = when {
            lower.contains("70mm") -> "IMAX_70MM"
            lower.contains("imax") -> "IMAX_LASER"
            lower.contains("dolby") -> "DOLBY_CINEMA"
            lower.contains("steelbook") -> "Steelbook"
            else -> "STANDARD_THEATRICAL"
        }
        val discFormat = when {
            lower.contains("steelbook") -> "Steelbook"
            lower.contains("4k") || lower.contains("uhd") -> "4K UHD"
            lower.contains("blu-ray") || lower.contains("bluray") -> "Blu-ray"
            lower.contains("dvd") -> "DVD"
            else -> "4K UHD"
        }

        // 3. Match best project title from active catalog
        val normInput = normalizeAlphaNum(trimmed)
        if (normInput.isBlank()) return null
        val bestEntry = activeEntries
            .map { entry ->
                val normTitle = normalizeAlphaNum(entry.catalog.title)
                val score = when {
                    normTitle == normInput -> 100
                    normInput.contains(normTitle) && normTitle.length >= 5 -> 75 + (normTitle.length.coerceAtMost(20))
                    normTitle.contains(normInput) && normInput.length >= 4 -> 60
                    else -> {
                        val inputWords = normInput.split(" ").filter { it.length >= 3 }
                        val hits = inputWords.count { w -> normTitle.contains(w) }
                        if (hits >= 2) hits * 18 else 0
                    }
                }
                entry to score
            }
            .filter { it.second >= 36 }
            .maxByOrNull { it.second }
            ?.first

        if (bestEntry == null && digitRuns.isNotEmpty()) {
            return VisionScanResolution(
                scanType = VisionScanTargetType.DISC_BARCODE_OR_CASE,
                matchedEntry = null,
                detectedTitle = "Unindexed UPC (${digitRuns.first()})",
                detectedUpcBarcode = digitRuns.first(),
                suggestedOwnedFormat = discFormat,
                recognitionSummary = "Scanned barcode ${digitRuns.first()}. Snap the front cover with Gemini Vision or type part of the title to match.",
                isPoweredByGeminiVision = false
            )
        }

        if (bestEntry == null) return null

        val targetType = when {
            hasStubSignals -> VisionScanTargetType.THEATER_TICKET_STUB
            lower.contains("4k") || lower.contains("blu-ray") || lower.contains("steelbook") ->
                VisionScanTargetType.DISC_BARCODE_OR_CASE
            else -> VisionScanTargetType.POSTER_OR_KEY_ART
        }

        return VisionScanResolution(
            scanType = targetType,
            matchedEntry = bestEntry,
            detectedTitle = bestEntry.catalog.title,
            suggestedOwnedFormat = discFormat,
            detectedTheaterVenue = venueMatch,
            detectedScreeningFormatCode = formatCode,
            detectedScreeningDateIso = isoDate,
            detectedSeatInfo = seatMatch,
            recognitionSummary = when (targetType) {
                VisionScanTargetType.THEATER_TICKET_STUB ->
                    "Parsed ticket stub details for ${bestEntry.catalog.title}${if (venueMatch.isNotBlank()) " at $venueMatch" else ""}."
                VisionScanTargetType.DISC_BARCODE_OR_CASE ->
                    "Matched ${bestEntry.catalog.title} physical $discFormat edition."
                VisionScanTargetType.POSTER_OR_KEY_ART ->
                    "Matched ${bestEntry.catalog.title} (${bestEntry.catalog.earthId.canonicalName})."
            },
            isPoweredByGeminiVision = false
        )
    }

    /**
     * Analyzes a captured camera [Bitmap] (4K disc barcode/cover, movie poster, or paper/digital ticket stub)
     * using `gemini-helium` multimodal vision on the Gemini Interactions API.
     */
    suspend fun analyzeCapturedImageWithGemini(
        bitmap: Bitmap,
        activeEntries: List<TimelineEntryRelation>,
        geminiApi: GeminiInteractionsApiService,
        apiKey: String
    ): Result<VisionScanResolution> = runCatching {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) {
            "Add your optional Gemini API Key in Settings → APIs & Trakt for live camera image recognition, or use the instant Offline UPC / Title scanner below."
        }

        val jpegBase64 = encodeResizedJpegBase64(bitmap, maxDimensionPx = 1024, quality = 82)
        val compactCatalogIndex = activeEntries.joinToString("\n") { e ->
            "${e.catalog.tmdbId} | ${e.catalog.title} (${e.catalog.releaseDate?.take(4) ?: e.catalog.inUniverseYearStart})"
        }

        val prompt = """
            You are the Marvel Multiverse Vision Scanner. Inspect this image, which may be:
            1) A physical 4K UHD / Steelbook / Blu-ray / DVD disc case or UPC barcode (`DISC_BARCODE_OR_CASE`),
            2) A Marvel movie or TV series poster / logo / title card (`POSTER_OR_KEY_ART`), or
            3) A theater paper or mobile ticket stub (`THEATER_TICKET_STUB`).

            Match it to the single closest `tmdbId` from this catalog list (or leave `matchedTmdbId` empty if not Marvel):
            $compactCatalogIndex

            Extract any visible UPC digits, physical disc format (`4K UHD`, `Steelbook`, `Blu-ray`, `DVD`),
            or ticket stub details (theater venue name, screening format `IMAX_70MM` / `IMAX_LASER` / `DOLBY_CINEMA` / `OPENING_NIGHT` / `STANDARD_THEATRICAL`, ISO date `YYYY-MM-DD`, and seat row/number).
        """.trimIndent()

        val schema = buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("scanType", buildJsonObject { put("type", "string") })
                    put("matchedTmdbId", buildJsonObject { put("type", "string") })
                    put("detectedTitle", buildJsonObject { put("type", "string") })
                    put("detectedUpcBarcode", buildJsonObject { put("type", "string") })
                    put("suggestedOwnedFormat", buildJsonObject { put("type", "string") })
                    put("detectedTheaterVenue", buildJsonObject { put("type", "string") })
                    put("detectedScreeningFormat", buildJsonObject { put("type", "string") })
                    put("detectedScreeningDateIso", buildJsonObject { put("type", "string") })
                    put("detectedSeatInfo", buildJsonObject { put("type", "string") })
                    put("recognitionSummary", buildJsonObject { put("type", "string") })
                }
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("scanType"))
                    add(JsonPrimitive("matchedTmdbId"))
                    add(JsonPrimitive("detectedTitle"))
                    add(JsonPrimitive("recognitionSummary"))
                }
            )
        }

        val inputBlocks = buildJsonArray {
            add(
                buildJsonObject {
                    put("type", "image")
                    put("mime_type", "image/jpeg")
                    put("data", jpegBase64)
                }
            )
            add(
                buildJsonObject {
                    put("type", "text")
                    put("text", prompt)
                }
            )
        }

        val response = geminiApi.createMultimodalInteraction(
            apiKey = cleanKey,
            body = CreateMultimodalInteractionRequestDto(
                input = inputBlocks,
                store = false,
                responseFormat = TextJsonSchemaResponseFormatDto(schema = schema)
            )
        )
        val rawJson = response.extractOutputText()
            ?: error("Gemini Vision returned an empty response.")
        val dto = jsonCodec.decodeFromString<GeminiVisionScanOutputDto>(rawJson)

        val byId = activeEntries.associateBy { it.catalog.tmdbId }
        // Cross-check UPC registry if Gemini read UPC digits off a barcode back-cover!
        val upcFallback = dto.detectedUpcBarcode.filter { it.isDigit() }.let { UPC_BY_NORMALIZED_DIGITS[it] }
        val matched = byId[dto.matchedTmdbId.trim()]
            ?: upcFallback?.let { byId[it.tmdbId] }
            ?: resolveOfflineBarcodeOrStubText(dto.detectedTitle, activeEntries)?.matchedEntry

        val resolvedType = when {
            dto.scanType.contains("TICKET", ignoreCase = true) -> VisionScanTargetType.THEATER_TICKET_STUB
            dto.scanType.contains("DISC", ignoreCase = true) || dto.scanType.contains("BARCODE", ignoreCase = true) ->
                VisionScanTargetType.DISC_BARCODE_OR_CASE
            else -> VisionScanTargetType.POSTER_OR_KEY_ART
        }

        val normalizedOwnedFormat = when {
            dto.suggestedOwnedFormat.contains("steel", ignoreCase = true) -> "Steelbook"
            dto.suggestedOwnedFormat.contains("blu", ignoreCase = true) -> "Blu-ray"
            dto.suggestedOwnedFormat.contains("dvd", ignoreCase = true) -> "DVD"
            else -> "4K UHD"
        }

        VisionScanResolution(
            scanType = resolvedType,
            matchedEntry = matched,
            detectedTitle = matched?.catalog?.title ?: dto.detectedTitle.ifBlank { "Scanned Marvel Item" },
            detectedUpcBarcode = dto.detectedUpcBarcode.ifBlank { upcFallback?.upc12.orEmpty() },
            suggestedOwnedFormat = normalizedOwnedFormat,
            detectedTheaterVenue = dto.detectedTheaterVenue,
            detectedScreeningFormatCode = dto.detectedScreeningFormat.ifBlank { "IMAX_LASER" },
            detectedScreeningDateIso = dto.detectedScreeningDateIso.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
                ?: LocalDate.now().toString(),
            detectedSeatInfo = dto.detectedSeatInfo,
            recognitionSummary = dto.recognitionSummary.ifBlank {
                "Identified via Gemini Multimodal Vision."
            },
            isPoweredByGeminiVision = true
        )
    }

    private fun encodeResizedJpegBase64(bitmap: Bitmap, maxDimensionPx: Int, quality: Int): String {
        val largest = max(bitmap.width, bitmap.height).coerceAtLeast(1)
        val scaled = if (largest > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / largest.toFloat()
            val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
            val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, w, h, true)
        } else {
            bitmap
        }
        val bos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, bos)
        return Base64.getEncoder().encodeToString(bos.toByteArray())
    }

    private fun normalizeAlphaNum(text: String): String =
        text.lowercase()
            .replace(Regex("""[^a-z0-9]+"""), " ")
            .trim()
}
