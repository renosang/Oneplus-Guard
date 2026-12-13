package com.oneplusguard.app

import com.oneplusguard.app.data.AppLanguage
import com.oneplusguard.app.ui.components.MarkdownBlock
import com.oneplusguard.app.ui.components.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parseHeadingsListsDividerAndTable() {
        val sample = """
            # OnePlus Guard v1.3.0

            ---

            ### ✨ Bổ sung
            - Thêm **Tùy biến** với `LSPosed`
            - Hỗ trợ **vuốt ngang (`HorizontalPager`)**

            | File | Size |
            |---|---|
            | `OnePlusGuard-v1.3.0.apk` | 22.17 MB |
        """.trimIndent()

        val blocks = MarkdownParser.parse(sample)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(1, (blocks[0] as MarkdownBlock.Heading).level)
        assertEquals("OnePlus Guard v1.3.0", (blocks[0] as MarkdownBlock.Heading).text)

        assertTrue(blocks[1] is MarkdownBlock.Divider)

        assertTrue(blocks[2] is MarkdownBlock.Heading)
        assertEquals(3, (blocks[2] as MarkdownBlock.Heading).level)

        assertTrue(blocks[3] is MarkdownBlock.BulletItem)
        assertTrue(blocks[4] is MarkdownBlock.BulletItem)

        val table = blocks[5] as MarkdownBlock.Table
        assertEquals(listOf("File", "Size"), table.headers)
        assertEquals(1, table.rows.size)
        assertEquals("22.17 MB", table.rows[0][1])
    }

    @Test
    fun filterBilingualChangelogKeepsMatchingLanguageAndCommonFooter() {
        val bilingual = """
            # 🛡️ OnePlus Guard v1.3.0

            ---

            ## 🇻🇳 Tiếng Việt
            ### ✨ Bổ sung
            - Tính năng mới

            ---

            ## 🇬🇧 English
            ### ✨ Added
            - New feature

            ---

            ## 📦 Download & Verification
            | File | Size |
            |---|---|
            | `app.apk` | 22 MB |
        """.trimIndent()

        val vi = MarkdownParser.filterBilingualChangelog(bilingual, AppLanguage.VI)
        assertTrue(vi.contains("Tiếng Việt"))
        assertTrue(vi.contains("Tính năng mới"))
        assertFalse(vi.contains("New feature"))
        assertTrue(vi.contains("Download & Verification"))

        val en = MarkdownParser.filterBilingualChangelog(bilingual, AppLanguage.EN)
        assertTrue(en.contains("English"))
        assertTrue(en.contains("New feature"))
        assertFalse(en.contains("Tính năng mới"))
        assertTrue(en.contains("Download & Verification"))
    }
}
