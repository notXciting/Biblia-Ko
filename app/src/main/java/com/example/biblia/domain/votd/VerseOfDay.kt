package com.example.biblia.domain.votd

/** Today's verse, resolved against the currently open Bible. */
data class VerseOfDay(
    val book: Int,
    val chapter: Int,
    val verse: Int,
    val spanEnd: Int,
    val text: String,
    val reference: String,
    /** Short book form ("1 Cor 16:14") for the 2×2 widget's narrow pill. */
    val shortReference: String,
    val versionId: String,
    val versionShortName: String,
    val uiLocaleTag: String,
) {
    /** The verse in quotes, then the reference and version on their own line. */
    fun shareText(): String = "“$text”\n$reference · $versionShortName"
}
