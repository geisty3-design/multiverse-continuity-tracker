package com.multiverse.continuity.core.qr

import java.util.Base64

/**
 * Frozen 184-entry canonical seed index (`multiverse_seed.json` v1) enabling ultra-compact
 * 36-character `MCT2:` bitset Co-Watch QR codes (`33x33` QR Version 4) and compact `#hex`
 * watchlist QR tokens while preserving 100% lossless round-tripping for custom/discovered TMDB IDs.
 */
object CanonicalSeedQrIndex {

    val SEED_TMDB_IDS: List<String> = listOf(
        "movie:1003596", "movie:1003598", "movie:100402", "movie:10138", "movie:10195",
        "movie:102382", "movie:102899", "movie:10658", "movie:118340", "movie:1250",
        "movie:127585", "movie:13056", "movie:166424", "movie:1724", "movie:1726",
        "movie:1771", "movie:1927", "movie:1930", "movie:1979", "movie:2080",
        "movie:24428", "movie:246655", "movie:263115", "movie:271110", "movie:283995",
        "movie:284052", "movie:284053", "movie:284054", "movie:293660", "movie:299534",
        "movie:299536", "movie:299537", "movie:315635", "movie:31909", "movie:320288",
        "movie:324857", "movie:335983", "movie:340102", "movie:363088", "movie:36586",
        "movie:36647", "movie:36648", "movie:36657", "movie:36658", "movie:36668",
        "movie:383498", "movie:429617", "movie:447365", "movie:453395", "movie:49538",
        "movie:497698", "movie:505642", "movie:524434", "movie:526896", "movie:533535",
        "movie:539972", "movie:557", "movie:558", "movie:559", "movie:566525",
        "movie:569094", "movie:580489", "movie:609681", "movie:616037", "movie:617126",
        "movie:634492", "movie:634649", "movie:640146", "movie:68721", "movie:71676",
        "movie:7220", "movie:76170", "movie:76338", "movie:822119", "movie:8867",
        "movie:912649", "movie:9480", "movie:969681", "movie:9738", "movie:986056",
        "movie:9947", "movie:99861", "short:119569", "short:211387", "short:253980",
        "short:76122", "short:76535", "special:774752", "special:894205", "tv:114461:s1",
        "tv:114471:s1", "tv:114471:s1:e2-5", "tv:114471:s2", "tv:114472:s1", "tv:122226:s1",
        "tv:138501:s1", "tv:138502:s1", "tv:138502:s2", "tv:138502:s3", "tv:138503:s1",
        "tv:138503:s2", "tv:138504:s1", "tv:1403:s1", "tv:1403:s1:e17-22", "tv:1403:s1:e8-16",
        "tv:1403:s2", "tv:1403:s2:e20-22", "tv:1403:s3", "tv:1403:s3:e20-22", "tv:1403:s4",
        "tv:1403:s4:e16-22", "tv:1403:s4:e9-15", "tv:1403:s5", "tv:1403:s5:e11-18", "tv:1403:s5:e19-22",
        "tv:1403:s6", "tv:1403:s7", "tv:1403:s7:e13", "tv:1403:s7:e3-4", "tv:1403:s7:e5-12",
        "tv:15447:s1", "tv:197189:s1", "tv:202555:s1", "tv:202555:s2", "tv:202555:s3",
        "tv:226637:s1", "tv:241259:s1", "tv:33623:s1", "tv:33623:s2", "tv:38472:s1",
        "tv:38472:s2", "tv:38472:s3", "tv:3854:s1", "tv:3854:s2", "tv:4574:s1",
        "tv:4574:s1:e27-57", "tv:4574:s1:e58-76", "tv:61550:s1", "tv:61550:s2", "tv:61889:s1",
        "tv:61889:s2", "tv:61889:s2:e5-13", "tv:61889:s3", "tv:62126:s1", "tv:62126:s1:e7-13",
        "tv:62126:s2", "tv:62126:s2:e11-13", "tv:62127:s1", "tv:62127:s2", "tv:62285:s1",
        "tv:66190:s1", "tv:66190:s2", "tv:67178:s1", "tv:67178:s2", "tv:67195:s1",
        "tv:67195:s2", "tv:67195:s3", "tv:67466:s1", "tv:67466:s2", "tv:67466:s3",
        "tv:67466:s3:e5-10", "tv:68716:s1", "tv:69060:s1", "tv:69629:s1", "tv:69629:s2",
        "tv:84958:s1", "tv:84958:s2", "tv:85271:s1", "tv:88329:s1", "tv:88396:s1",
        "tv:888:s1", "tv:888:s1:e17-18", "tv:888:s1:e19-52", "tv:888:s1:e53-65", "tv:88987:s1",
        "tv:91363:s1", "tv:91363:s2", "tv:91363:s3", "tv:92749:s1", "tv:92782:s1",
        "tv:92783:s1", "tv:93288:s1", "tv:93288:s2", "tv:93289:s1"
    )

    private val INDEX_BY_ID: Map<String, Int> = SEED_TMDB_IDS
        .mapIndexed { index, id -> id to index }
        .toMap()

    fun encodeBitsetAndExtras(ids: Collection<String>): Pair<String, List<String>> {
        val byteLen = (SEED_TMDB_IDS.size + 7) / 8
        val bitset = ByteArray(byteLen)
        val extras = mutableListOf<String>()
        for (raw in ids) {
            val clean = raw.trim()
            if (clean.isEmpty()) continue
            val idx = INDEX_BY_ID[clean]
            if (idx != null) {
                bitset[idx ushr 3] = (bitset[idx ushr 3].toInt() or (1 shl (idx and 7))).toByte()
            } else {
                extras.add(clean)
            }
        }
        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(bitset)
        return b64 to extras.distinct().sorted()
    }

    fun decodeBitset(base64UrlBitset: String): Set<String> {
        if (base64UrlBitset.isBlank()) return emptySet()
        val bytes = Base64.getUrlDecoder().decode(base64UrlBitset.trim())
        val out = LinkedHashSet<String>()
        for (idx in SEED_TMDB_IDS.indices) {
            val bytePos = idx ushr 3
            if (bytePos < bytes.size) {
                val isSet = ((bytes[bytePos].toInt() ushr (idx and 7)) and 1) != 0
                if (isSet) out.add(SEED_TMDB_IDS[idx])
            }
        }
        return out
    }

    fun encodeOrderedIdToken(tmdbId: String): String {
        val clean = tmdbId.trim()
        val idx = INDEX_BY_ID[clean]
        return if (idx != null) "#${idx.toString(36)}" else clean
    }

    fun decodeOrderedIdToken(token: String): String {
        val clean = token.trim()
        if (clean.startsWith("#")) {
            val idx = clean.drop(1).toIntOrNull(36)
            if (idx != null && idx in SEED_TMDB_IDS.indices) {
                return SEED_TMDB_IDS[idx]
            }
        }
        return clean
    }
}
