package com.snapword.app.domain.study

import kotlin.random.Random

data class StoryPlan(val genre: String, val setting: String, val twist: String, val narrator: String) {
    val key: String get() = listOf(genre, setting, twist, narrator).joinToString("|")

    companion object {
        fun fromKey(key: String): StoryPlan? {
            val parts = key.split('|')
            if (parts.size != 4 || parts.any { it.isBlank() }) return null
            return StoryPlan(parts[0], parts[1], parts[2], parts[3])
        }
    }
}

/** Son hikâyelerde kullanılan parçaları atlayarak her seferinde farklı bir kurgu seçer. */
object StoryPlanner {
    val GENRES = listOf("mystery", "comedy", "science fiction", "adventure", "slice of life", "fable", "news report", "diary entry", "sports story", "courtroom scene", "survival story", "dialogue between friends")
    val SETTINGS = mapOf(
        "genel" to listOf("a night train", "a small island café", "a school science fair", "a crowded airport", "an old bookshop", "a mountain village"),
        "biyoloji" to listOf("a rainforest research camp", "a hospital laboratory"), "kimya" to listOf("a chemistry lab after midnight", "a perfume workshop"),
        "fizik" to listOf("a particle physics centre", "a windy bridge test site"), "mühendislik" to listOf("a bridge construction site", "a robotics garage"),
        "hukuk" to listOf("a courthouse hallway", "a busy law office"), "tıp" to listOf("an emergency room", "a village clinic"),
        "matematik" to listOf("a maths olympiad", "a code-breaking room"), "denizcilik" to listOf("a cargo ship in fog", "a lighthouse"),
        "uzay" to listOf("a space station", "a Mars greenhouse"), "bilişim" to listOf("a start-up office", "a server room"), "ekonomi" to listOf("a street market", "a bank on a Monday")
    )
    val TWISTS = listOf("a small mistake turns out to be useful", "someone keeps a surprising secret", "the plan fails and they improvise", "a stranger helps at the last minute", "the ending reverses the first sentence", "an object is not what it seems", "two rivals must work together", "a joke becomes serious")
    val NARRATORS = listOf("first person", "third person", "a letter to a friend", "told by an unexpected object")

    fun next(fields: Set<String>, recent: List<StoryPlan>, random: Random): StoryPlan =
        next(fields = fields, recent = recent, random = random, preferredGenre = null)

    fun next(fields: Set<String>, recent: List<StoryPlan>, random: Random, preferredGenre: String? = null): StoryPlan {
        val settings = (SETTINGS.filterKeys { it in fields }.values.ifEmpty { listOf(SETTINGS.getValue("genel")) }).flatten() + SETTINGS.getValue("genel")
        fun pick(all: List<String>, memory: Int, used: (StoryPlan) -> String): String {
            val pool = all.distinct()
            val blocked = recent.takeLast(minOf(memory, pool.size - 1)).map(used).toSet()
            return pool.filterNot { it in blocked }.random(random)
        }
        val genre = preferredGenre?.takeIf { it in GENRES } ?: pick(GENRES, 6) { it.genre }
        return StoryPlan(genre, pick(settings, 5) { it.setting }, pick(TWISTS, 4) { it.twist }, pick(NARRATORS, 1) { it.narrator })
    }
}
