package com.example.biblia.domain.votd

/** One curated verse reference used by the Verse of the Day rotation. */
data class VotdReference(
    val book: Int,
    val chapter: Int,
    val verse: Int,
)
