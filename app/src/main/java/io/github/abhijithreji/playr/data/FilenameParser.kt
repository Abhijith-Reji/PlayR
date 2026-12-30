package io.github.abhijithreji.playr.data

object FilenameParser {
    private val seasonEpisodeRegex = Regex("""(?i)\bS(\d{1,2})\D*E(\d{1,3})\b""")
    private val altEpisodeRegex = Regex("""(?i)\b(?:EP|E|Episode|-|\^)\s*(\d{1,3})\b""")
    private val yearRegex = Regex("""\b(19\d\d|20\d\d)\b""")
    private val bracketedTextRegex = Regex("""[\[(].*?[])]""")
    private val repeatedWhitespaceRegex = Regex("""\s+""")
    private val releaseTokenRegex = Regex(
        pattern = """(?i)^(?:\d{3,4}p|[xh]\.?26[45]|hevc|avc|10bit|8bit|web-?dl|webrip|web|bluray|brrip|hdr|hdr10|dv|dolby|ddp\d?.*|aac\d?.*|dts.*|truehd|atmos|proper|repack|extended|remux|yts|rarbg|eac3|nf|amzn|zee5|hindi|dual|sub|subs|dub|dubbed|eng|english|jap|japanese|lat|spa|fre|subsplease|psa|eraifs|tgx|vostfr|multi|complete|season|seasons|bdrip|dvdrip|cam|ts|tc|scr)$"""
    )

    fun parse(folderName: String, fileName: String): ParsedFilename {
        val baseName = fileName.substringBeforeLast('.', fileName)
        val normalizedFile = normalizeSeparators(baseName)
        val normalizedFolder = normalizeSeparators(folderName)

        val seMatch = seasonEpisodeRegex.find(normalizedFile) ?: seasonEpisodeRegex.find(normalizedFolder)
        val altMatch = if (seMatch == null) altEpisodeRegex.find(normalizedFile) else null

        val season: Int?
        val episode: Int?
        val matchRange: IntRange?
        val sourceStr: String?

        if (seMatch != null) {
            season = seMatch.groupValues[1].toIntOrNull()
            episode = seMatch.groupValues[2].toIntOrNull()
            matchRange = seMatch.range
            sourceStr = if (seMatch.range.first >= 0 && seMatch.range.last < normalizedFile.length && normalizedFile.substring(seMatch.range) == seMatch.value) normalizedFile else normalizedFolder
        } else if (altMatch != null) {
            season = 1
            episode = altMatch.groupValues[1].toIntOrNull()
            matchRange = altMatch.range
            sourceStr = normalizedFile
        } else {
            season = null
            episode = null
            matchRange = null
            sourceStr = null
        }

        val rawTitleSource = if (matchRange != null && sourceStr != null) {
            sourceStr.substring(0, matchRange.first)
        } else {
            normalizedFolder
        }

        val (cleanTitle, year) = extractYearAndClean(rawTitleSource.ifBlank { normalizedFolder })
        
        val cleanEpisodeTitle = if (matchRange != null) {
            if (sourceStr == normalizedFile) {
                cleanReleaseTail(normalizedFile.substring(matchRange.last + 1)).ifBlank { null }
            } else {
                cleanReleaseTail(normalizedFile).ifBlank { null }
            }
        } else {
            null
        }

        return ParsedFilename(
            title = cleanTitle,
            year = year,
            season = season,
            episode = episode,
            episodeTitle = cleanEpisodeTitle
        )
    }

    fun cleanTitle(value: String): String =
        extractYearAndClean(value).first

    fun extractYearAndClean(value: String): Pair<String, Int?> {
        val normalized = normalizeSeparators(value)
        val yearMatches = yearRegex.findAll(normalized).toList()
        val yearMatch = yearMatches.lastOrNull { match ->
            val y = match.value.toIntOrNull() ?: 0
            y in 1920..2030
        }
        val (titleCandidate, year) = if (yearMatch != null) {
            val beforeYear = normalized.substring(0, yearMatch.range.first)
            val cleanedBefore = cleanReleaseTail(beforeYear)
            if (cleanedBefore.isNotBlank()) {
                cleanedBefore to yearMatch.value.toInt()
            } else {
                cleanReleaseTail(normalized) to null
            }
        } else {
            cleanReleaseTail(normalized) to null
        }
        return titleCandidate.ifBlank { normalized.trim() } to year
    }

    private fun normalizeSeparators(value: String): String =
        value
            .replace(bracketedTextRegex, " ")
            .replace(Regex("""[._]+"""), " ")
            .replace(Regex("""\s+-\s+"""), " ")
            .replace(repeatedWhitespaceRegex, " ")
            .trim()

    private fun cleanReleaseTail(value: String): String {
        val words = normalizeSeparators(value)
            .split(' ')
            .filter { it.isNotBlank() }

        val cleanWords = words.takeWhile { word ->
            val normalized = word.trim('-', '[', ']', '(', ')')
            normalized.isNotBlank() && !releaseTokenRegex.matches(normalized)
        }

        return cleanWords
            .joinToString(" ")
            .replace(repeatedWhitespaceRegex, " ")
            .trim(' ', '-', '.')
    }
}
