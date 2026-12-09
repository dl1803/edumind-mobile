package com.edumind.app.ui.ai.summary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryBlocksTest {

    @Test
    fun parse_withBulletMarkers_returnsBulletsWithoutMarkers() {
        val raw = "- Một\n* Hai\n• Ba\n1. Bốn\n2) Năm"

        val blocks = parseSummaryBlocks(raw)

        assertEquals(
            listOf(
                SummaryBlock.Bullet("Một"),
                SummaryBlock.Bullet("Hai"),
                SummaryBlock.Bullet("Ba"),
                SummaryBlock.Bullet("Bốn"),
                SummaryBlock.Bullet("Năm")
            ),
            blocks
        )
    }

    @Test
    fun parse_withBlankLinesAndCrlf_skipsBlankLines() {
        val blocks = parseSummaryBlocks("Đoạn một\r\n\r\n- Ý chính\r\n")

        assertEquals(
            listOf(SummaryBlock.Paragraph("Đoạn một"), SummaryBlock.Bullet("Ý chính")),
            blocks
        )
    }

    @Test
    fun parse_withHeading_returnsParagraphWithoutHashes() {
        assertEquals(
            listOf(SummaryBlock.Paragraph("Tóm tắt")),
            parseSummaryBlocks("## Tóm tắt")
        )
    }

    @Test
    fun parse_withBoldOrNumbersWithoutSpace_keepsParagraph() {
        assertEquals(
            listOf(
                SummaryBlock.Paragraph("**Đậm** và thường"),
                SummaryBlock.Paragraph("-5 độ C"),
                SummaryBlock.Paragraph("3.14 là số pi")
            ),
            parseSummaryBlocks("**Đậm** và thường\n-5 độ C\n3.14 là số pi")
        )
    }

    @Test
    fun parse_withMarkerOnly_dropsLine() {
        assertTrue(parseSummaryBlocks("-\n*\n1.").isEmpty())
    }

    @Test
    fun parse_withBlankInput_returnsEmpty() {
        assertTrue(parseSummaryBlocks("  \n \n").isEmpty())
    }
}
