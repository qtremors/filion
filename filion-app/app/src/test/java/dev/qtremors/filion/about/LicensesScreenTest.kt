package dev.qtremors.filion.about

import org.junit.Assert.assertEquals
import org.junit.Test

class LicensesScreenTest {
    @Test
    fun `reflowLicenseText joins wrapped prose while preserving paragraphs lists and indents`() {
        val raw = """
            Apache License
            Version 2.0

            TERMS AND CONDITIONS
            FOR USE, REPRODUCTION,
            AND DISTRIBUTION.

            1. Definitions.

               "License" shall mean the terms and conditions.

            - First bullet
            - Second bullet
        """.trimIndent()

        val expected = listOf(
            "Apache License Version 2.0",
            "",
            "TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION.",
            "1. Definitions.",
            "\"License\" shall mean the terms and conditions.",
            "- First bullet",
            "- Second bullet"
        ).joinToString("\n")

        assertEquals(expected, reflowLicenseText(raw))
    }
}
