package shop.terramoor.github.io.settings

internal enum class LyricsProviderMode(val id: String, val title: Int = 0, val selectable: Boolean = true) {
    BUILTIN("builtin"),
    SUPER_LYRIC("super_lyric"),
    LYRIC_INFO("lyric_info"),
    LYRICON("lyricon");

    companion object {
        fun fromId(value: String?): LyricsProviderMode = entries.firstOrNull { it.id == value && it.selectable } ?: BUILTIN
    }
}
