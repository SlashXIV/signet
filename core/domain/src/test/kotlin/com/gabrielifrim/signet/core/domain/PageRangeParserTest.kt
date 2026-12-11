package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PageRangeParserTest {

    @Test
    fun parsesSingleRangeMultipleTokensAndEnDash() {
        val res = PageRangeParser.parseSingleSelection("1, 3, 140–145, 5-6", pageCount = 1000)
        assertThat(res).isInstanceOf(PageRangeParseResult.Valid::class.java)
        val valid = res as PageRangeParseResult.Valid
        assertThat(valid.zeroBasedPages).containsExactly(0, 2, 4, 5, 139, 140, 141, 142, 143, 144).inOrder()
        assertThat(valid.normalizedLabel).isEqualTo("1, 3, 5–6, 140–145")
    }

    @Test
    fun rejectsEmptySyntaxOutOfBoundsAndReversedRanges() {
        assertThat(PageRangeParser.parseSingleSelection("   ", 10))
            .isEqualTo(PageRangeParseResult.Invalid(PageRangeError.EMPTY))
        assertThat(PageRangeParser.parseSingleSelection("1-2-3", 10))
            .isEqualTo(PageRangeParseResult.Invalid(PageRangeError.SYNTAX))
        assertThat(PageRangeParser.parseSingleSelection("0-3", 10))
            .isEqualTo(PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS))
        assertThat(PageRangeParser.parseSingleSelection("8-11", 10))
            .isEqualTo(PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS))
        assertThat(PageRangeParser.parseSingleSelection("9-4", 10))
            .isEqualTo(PageRangeParseResult.Invalid(PageRangeError.REVERSED_RANGE))
    }

    @Test
    fun computesDescendingDeletionIndicesForExtractionAndRemoval() {
        val toDeleteExtract = PageRangeParser.pagesToDeleteForExtraction(
            pageCount = 6,
            pagesToKeep = setOf(1, 3, 4),
        )
        assertThat(toDeleteExtract).containsExactly(5, 2, 0).inOrder()

        val toDeleteRemove = PageRangeParser.pagesToDeleteForRemoval(
            pageCount = 6,
            pagesToRemove = setOf(0, 4),
        )
        assertThat(toDeleteRemove).containsExactly(4, 0).inOrder()

        // Refus de vider complètement le document
        assertThat(PageRangeParser.pagesToDeleteForRemoval(3, setOf(0, 1, 2))).isNull()
    }

    @Test
    fun parsesMultiPartSplitSpecification() {
        val split = PageRangeParser.parseSplitParts("1-3 ; 4-6; 10", pageCount = 12)
        assertThat(split).isInstanceOf(MultiRangeParseResult.Valid::class.java)
        val valid = split as MultiRangeParseResult.Valid
        assertThat(valid.parts).containsExactly(
            listOf(0, 1, 2),
            listOf(3, 4, 5),
            listOf(9),
        ).inOrder()
    }

    @Test
    fun orderedKeepsTypedOrderAndOmitsMissingPages() {
        assertThat(PageRangeParser.parseOrdered("3, 1-2, 5", 5)).containsExactly(2, 0, 1, 4).inOrder()
        assertThat(PageRangeParser.parseOrdered("2, 2", 3)).containsExactly(1, 1).inOrder()
        assertThat(PageRangeParser.parseOrdered("4", 3)).isNull()
        assertThat(PageRangeParser.parseOrdered(" ", 3)).isNull()
    }
}
