package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class JumpHistoryStackTest {

    @Test
    fun pushesAndPopsLifoAcrossInternalJumps() {
        var stack = JumpHistoryStack()
        stack = stack.push(JumpEntry(pageIndex = 13, zoomScale = 1.5f), destinationPageIndex = 141)
        stack = stack.push(JumpEntry(pageIndex = 141, zoomScale = 2.0f), destinationPageIndex = 310)

        assertThat(stack.peek()?.pageIndex).isEqualTo(141)
        val (firstPop, s1) = stack.pop()
        assertThat(firstPop).isEqualTo(JumpEntry(pageIndex = 141, zoomScale = 2.0f))

        val (secondPop, s2) = s1.pop()
        assertThat(secondPop).isEqualTo(JumpEntry(pageIndex = 13, zoomScale = 1.5f))
        assertThat(s2.isEmpty).isTrue()
    }

    @Test
    fun ignoresSamePageJumpAndConsecutiveDuplicateOrigin() {
        var stack = JumpHistoryStack()
        stack = stack.push(JumpEntry(pageIndex = 5), destinationPageIndex = 5)
        assertThat(stack.isEmpty).isTrue()

        stack = stack.push(JumpEntry(pageIndex = 5), destinationPageIndex = 20)
        stack = stack.push(JumpEntry(pageIndex = 5), destinationPageIndex = 30)
        assertThat(stack.entries).hasSize(1)
    }

    @Test
    fun trimsOldestEntriesBeyondMaxDepth() {
        var stack = JumpHistoryStack(maxDepth = 3)
        for (p in 0..4) {
            stack = stack.push(JumpEntry(pageIndex = p), destinationPageIndex = p + 10)
        }
        assertThat(stack.entries.map { it.pageIndex }).containsExactly(2, 3, 4).inOrder()
    }
}
