package com.waleve.player.domain.model

/**
 * Turns YouTube-style names into clean ones:
 * "ইছামতী | বিভূতিভূষণ বন্দ্যোপাধ্যায় | Bengali Audiobook | #SundaySuspense 🎧"
 *   → title "ইছামতী", author "বিভূতিভূষণ বন্দ্যোপাধ্যায়".
 * Normal song / album names pass through unchanged.
 */
object TitleCleaner {

    data class Parts(
        /** The name without part / episode info (a book's name). */
        val title: String,
        /** "Part 2", "পর্ব ৩"… when the name had one. */
        val part: String?,
        /** The writer, when the name was "Title | Author | …". */
        val author: String?,
    ) {
        /** What to show for one file: "Nishi Daak · Part 2". */
        val display: String get() = if (part != null) "$title · $part" else title
    }

    private val SEPARATORS = Regex("""\s*(?:\|\||[|｜¦]|\s//\s)\s*""")
    private val HASHTAG = Regex("""(?<![\w&])#[\p{L}\p{M}\p{N}_]+""")
    private val EMOJI = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{FE0F}\\x{200D}\\x{20E3}]")
    private val BRACKETED = Regex("""\s*[(\[【「]([^)\]】」]*)[)\]】」]""")
    private val NOISE_IN_BRACKETS = Regex(
        """(?i)^\s*(official|lyric|lyrics|lyrical|audio|video|hd|hq|4k|8k|full|visuali[sz]er|music video|""" +
            """bengali|bangla|audio ?book|audio ?story|audio ?drama|golpo|galpo|new|latest|explicit|clean|""" +
            """\d{4}|অডিওবুক|অডিও গল্প|গল্প|অডিও)(?:\s.*)?$"""
    )
    /** A whole part that is only a label ("Bengali Audiobook", "Sunday Suspense", "গল্প"). */
    private val NOISE_SEGMENT = Regex(
        """(?i)^(?:(?:new|latest|best|full|bengali|bangla|bengla)\s+)*""" +
            """(?:audio\s*-?\s*books?|audio\s*(?:story|stories|drama|golpo|galpo)|golpo|galpo|stories|story|kahini|""" +
            """sunday\s*suspense|suspense(?:\s+special)?|thriller|horror|detective|classics?(?:\s+shorts)?|shorts?|""" +
            """podcast|full|hd|hq|4k|new|bengali|bangla|audio|video|""" +
            """অডিওবুক|অডিও\s*গল্প|অডিও|বাংলা\s*অডিও(?:\s.*)?|গল্প|ভৌতিক(?:\s.*)?|রহস্য(?:\s.*)?|থ্রিলার|সানডে\s*সাসপেন্স|ভূতের\s*গল্প)$"""
    )
    /** Channel / station names, only after the first part ("Mirchi Bangla", "Radio 98.3 FM"). */
    private val NOISE_LATER = Regex(
        """(?i)^(?:mirchi.*|radio\b.*|.*\bfm\b.*|.*\b\d{2,3}\.\d\b.*|.*official.*|.*\bchannel\b.*|.*\bstudios?\b.*|""" +
            """.*\brecords\b.*|.*\bsuspense\b.*|.*audio\s*books?.*|.*\bgolpo\b.*|.*\bclassics?\b.*|.*\bpodcast\b.*|""" +
            """.*অডিও.*|.*গল্প.*)$"""
    )
    private val PART = Regex(
        """(?i)^(?:part|pt|episode|ep|chapter|ch|vol|volume|পর্ব|খণ্ড|খন্ড|অধ্যায়|পার্ট)\s*[.:#-]?\s*[\d০-৯]+.*$|""" +
            """^[\d০-৯]+\s*(?:st|nd|rd|th)?\s*(?:part|episode|পর্ব|খণ্ড)$"""
    )
    private val DIGITS = Regex("[0-9০-৯]")

    fun parse(raw: String?, channel: String? = null): Parts {
        val original = raw?.trim().orEmpty()
        if (original.isEmpty()) return Parts(original, null, null)
        // Emojis, hashtags and "(Official Video)"-style noise go first
        var s = original.replace(EMOJI, " ").replace(HASHTAG, " ")
        s = BRACKETED.replace(s) { m -> if (NOISE_IN_BRACKETS.matches(m.groupValues[1])) " " else m.value }
        s = s.replace('_', ' ').replace(Regex("""\s{2,}"""), " ").trim().trim('-', '–', '—', ':', '|', ' ')

        val channelNorm = channel?.trim()?.lowercase()?.removeSuffix(" - topic")
        val segments = s.split(SEPARATORS).map { it.trim().trim('-', '–', '—', ':', ' ') }.filter { it.isNotEmpty() }
        var part: String? = null
        val kept = segments.filterIndexed { i, seg ->
            when {
                PART.matches(seg) -> { if (part == null) part = seg; false }
                NOISE_SEGMENT.matches(seg) -> false
                i > 0 && NOISE_LATER.matches(seg) -> false
                channelNorm != null && seg.lowercase() == channelNorm -> false
                else -> true
            }
        }
        // Nothing but labels (e.g. just "Chapter 1"): keep the first part as the name
        if (kept.isEmpty()) return Parts(segments.firstOrNull() ?: s.ifBlank { original }, null, null)
        val author = kept.getOrNull(1)?.takeIf { looksLikeName(it) }
        return Parts(kept.first(), part, author)
    }

    /** One file's display name ("Nishi Daak · Part 2"). */
    fun display(raw: String?, channel: String? = null): String = parse(raw, channel).display.ifBlank { raw.orEmpty() }

    /** YouTube's auto channels are called "Artist - Topic". */
    fun cleanArtist(raw: String): String = raw.removeSuffix(" - Topic").trim().ifBlank { raw }

    private fun looksLikeName(s: String): Boolean =
        s.length in 2..48 && s.split(' ').size <= 6 && !DIGITS.containsMatchIn(s)
}
