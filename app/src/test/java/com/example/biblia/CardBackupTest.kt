package com.example.biblia

import com.example.biblia.domain.backup.BackupCodec
import com.example.biblia.domain.backup.BackupData
import com.example.biblia.domain.card.CardAspect
import com.example.biblia.domain.card.CardLayout
import com.example.biblia.domain.card.CardTexture
import com.example.biblia.domain.card.CardTextSize
import com.example.biblia.domain.card.CardTheme
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.ReadingFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The last-used verse-card style survives a backup round-trip; old files keep defaults. */
class CardBackupTest {

    @Test
    fun cardStyleRoundTripsThroughBackup() {
        val settings = AppSettings(
            cardTheme = CardTheme.MIDNIGHT,
            cardLayout = CardLayout.QUOTE_MARKS,
            cardAspect = CardAspect.STORY,
            cardFont = ReadingFont.ATKINSON,
            cardTexture = CardTexture.SPECKLE,
            cardShowVersion = false,
            cardTextSize = CardTextSize.XLARGE,
        )
        val raw = BackupCodec.encode(BackupData(exportedAt = 1, appVersion = "1", settings = settings, highlights = emptyList(), notes = emptyList()))
        val back = BackupCodec.decode(raw).settings!!
        assertEquals(settings.cardStyle, back.cardStyle)
        assertEquals(CardTexture.SPECKLE, back.cardTexture)
        assertEquals(CardTextSize.XLARGE, back.cardTextSize)
    }

    @Test
    fun backupWithoutCardFieldsUsesDefaults() {
        val raw = """{"app":"biblia-ko","format":1,"exportedAt":1,"appVersion":"1","settings":{"readingFont":"LORA"}}"""
        val back = BackupCodec.decode(raw).settings!!
        assertEquals(ReadingFont.LORA, back.readingFont)
        assertEquals(ReadingFont.DEFAULT, back.cardFont)
        assertEquals(CardTheme.PAPER, back.cardTheme)
        assertEquals(CardLayout.CENTERED, back.cardLayout)
        assertEquals(CardAspect.SQUARE, back.cardAspect)
        assertEquals(CardTexture.PAPER_GRAIN, back.cardTexture)
        assertEquals(true, back.cardShowVersion)
        assertFalse(back.cardStyle.showVersion == false)
        assertEquals(CardTextSize.MEDIUM, back.cardTextSize)
        assertEquals(CardTextSize.MEDIUM, back.cardStyle.textSize)
    }
}
