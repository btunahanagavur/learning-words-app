package com.snapword.app.domain.sync

data class Part(val json: String, val at: Long)

/** parts: "content" (anlam, örnek), "personal" (not, etiket), "srs" (tekrar durumu). Her parça ayrı değişir. */
data class SyncWord(val key: String, val parts: Map<String, Part>, val deletedAt: Long = 0L) {
    val isDeleted: Boolean get() = deletedAt > 0L && deletedAt >= (parts.values.maxOfOrNull { it.at } ?: 0L)
}

object SyncMerge {
    private val NEWEST = compareBy<Part>({ it.at }, { it.json }) // Saat eşitse her cihaz aynısını seçsin

    fun merge(a: SyncWord, b: SyncWord): SyncWord {
        require(a.key == b.key)
        return SyncWord(
            key = a.key,
            parts = (a.parts.keys + b.parts.keys).associateWith { p ->
                listOfNotNull(a.parts[p], b.parts[p]).maxWith(NEWEST)
            },
            deletedAt = maxOf(a.deletedAt, b.deletedAt)
        )
    }

    fun mergeAll(sources: List<Collection<SyncWord>>): Map<String, SyncWord> =
        sources.asSequence().flatten().groupingBy { it.key }.reduce { _, x, y -> merge(x, y) }
}
