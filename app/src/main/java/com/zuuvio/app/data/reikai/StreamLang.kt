package com.zuuvio.app.data.reikai

import com.zuuvio.app.model.StreamSource

/**
 * Preferred audio language matching from stream labels & titles (skips subtitle mentions and title words).
 */
enum class StreamLang(val label: String, val code: String, pattern: String) {
    ANY("Any language", "", ""),
    ENGLISH("English", "en", "english|eng|🇬🇧|🇺🇸"),
    HINDI("Hindi", "hi", "hindi|hin|हिन्दी|हिंदी"),
    TAMIL("Tamil", "ta", "tamil|tam"),
    TELUGU("Telugu", "te", "telugu|tel"),
    MALAYALAM("Malayalam", "ml", "malayalam"),
    KANNADA("Kannada", "kn", "kannada"),
    BENGALI("Bengali", "bn", "bengali|bangla"),
    JAPANESE("Japanese", "ja", "japanese|jpn|jap|🇯🇵"),
    KOREAN("Korean", "ko", "korean|kor|🇰🇷"),
    CHINESE("Chinese", "zh", "chinese|mandarin|chi|🇨🇳"),
    SPANISH("Spanish", "es", "spanish|español|espanol|latino|castellano|spa|🇪🇸|🇲🇽"),
    FRENCH("French", "fr", "french|français|francais|vff|truefrench|fre|🇫🇷"),
    GERMAN("German", "de", "german|deutsch|ger|🇩🇪");

    private val rx = if (pattern.isEmpty()) null else Regex("(?<![\\p{L}])(?:$pattern)(?![\\p{L}])", RegexOption.IGNORE_CASE)

    fun matches(s: StreamSource, titleName: String?): Boolean {
        if (this == ANY || rx == null) return true
        var t = "${s.title}\n${s.description}"
        if (!titleName.isNullOrBlank()) {
            val words = titleName.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
            if (words.isNotEmpty()) {
                t = t.replace(Regex(words.joinToString("[^\\p{L}\\p{N}]+") { Regex.escape(it) }, RegexOption.IGNORE_CASE), " ")
            }
        }
        t = t.replace(subsRx, " ")
        return rx.containsMatchIn(t)
    }

    companion object {
        private val subsRx = Regex(
            "(?:\\b(?:english|eng|multi)[ ._-]*)?\\be?subs?(?:titles?|bed)?\\b(?:\\s*:[^\\n|\\]\\)]*)?|\\b\\p{L}+[ ._-]+sub(?:s|bed|titles?)?\\b",
            RegexOption.IGNORE_CASE
        )

        fun of(code: String): StreamLang = entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ANY
    }
}
