package com.rojasdev.apprecconproject.domain.model

/** Which farmer illustration a collector shows. Always chosen by the user, never inferred from the name. */
enum class CollectorAvatar(val key: String) {
    MALE("m"),
    FEMALE("f");

    companion object {
        /** Null for a missing or unknown key: the UI then falls back to the initial. */
        fun fromKey(key: String?): CollectorAvatar? = entries.firstOrNull { it.key == key }
    }
}

/** "1:m,2:f" storage format of the id -> choice map (ids are integers, keys have no separators). */
fun encodeCollectorAvatars(map: Map<Int, CollectorAvatar>): String =
    map.entries.joinToString(",") { "${it.key}:${it.value.key}" }

fun decodeCollectorAvatars(raw: String?): Map<Int, CollectorAvatar> =
    raw.orEmpty().split(',').mapNotNull { pair ->
        val (id, key) = pair.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
        val avatar = CollectorAvatar.fromKey(key) ?: return@mapNotNull null
        (id.toIntOrNull() ?: return@mapNotNull null) to avatar
    }.toMap()
