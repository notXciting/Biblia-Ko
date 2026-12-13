package com.example.biblia.data.votd

import android.content.Context
import com.example.biblia.domain.votd.VotdReference
import com.example.biblia.domain.votd.VotdReferenceParser

/** Loads the curated Verse of the Day rotation from assets. */
object VerseOfDayReferences {

    private const val ASSET = "votd/verses.txt"

    fun load(context: Context): List<VotdReference> {
        val lines = context.assets.open(ASSET).bufferedReader().use { it.readLines() }
        return VotdReferenceParser.parse(lines)
    }
}
