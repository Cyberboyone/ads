package com.nelfrefund.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.nelfrefund.app.MainActivity
import java.util.Calendar
import org.junit.Rule
import org.junit.Test

class RequestFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun chooseSchool(schoolName: String) {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(schoolName))
        composeRule.onNodeWithText(schoolName).assertIsDisplayed()
        composeRule.onNode(hasText("Start a request") and hasAnySibling(hasText(schoolName)))
            .performScrollTo()
            .performClick()
    }

    private fun waitForText(text: String) {
        // "Continue" saves the draft to Room before it changes step. The form
        // also reuses its scroll state between steps, so bring the next step's
        // heading into view before asserting that navigation completed.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun otherUniversityFlowReachesReviewWithoutNotice() {
        chooseSchool("Other university — general template")

        composeRule.onNodeWithText("University name *").performScrollTo().performTextInput("Example State University")
        composeRule.onNodeWithText("Academic session").performScrollTo().performClick()
        val nextYear = Calendar.getInstance().get(Calendar.YEAR) + 1
        composeRule.onNodeWithText("$nextYear/${nextYear + 1}").performClick()
        composeRule.onNodeWithText("Continue").performClick()

        waitForText("Fee details")
        composeRule.onNodeWithText("School fees paid by student (NGN) *")
            .performScrollTo().performTextInput("12500")
        composeRule.onNodeWithText("Continue").performClick()

        // The Other template has no eligibility step, so Bank details is the last step.
        waitForText("Bank details")
        composeRule.onNodeWithText("Review request").performClick()

        waitForText("REVIEW")
        composeRule.onNodeWithText("NOT SUBMITTED").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun fukFlowHasOneAmountFieldAndReviewsWithoutAttachments() {
        chooseSchool("Federal University Kashere (FUK)")

        waitForText("Student details")
        composeRule.onNodeWithText("Phone number *").performScrollTo().performTextInput("08012345678")
        composeRule.onNodeWithText("Continue").performClick()

        waitForText("Fee details")
        composeRule.onNodeWithText("School fees paid by student (NGN) *")
            .performScrollTo().performTextInput("12500")
        composeRule.onNodeWithText("Continue").performClick()

        waitForText("Bank details")
        composeRule.onNodeWithText("Review request").performClick()

        waitForText("REVIEW")
        composeRule.onNodeWithText("AMOUNTS ARE ENTERED BY YOU").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("NOT SUBMITTED").performScrollTo().assertIsDisplayed()
    }
}
