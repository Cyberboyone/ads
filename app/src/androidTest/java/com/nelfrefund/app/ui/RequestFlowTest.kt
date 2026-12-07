package com.nelfrefund.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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

    @Test
    fun otherUniversityUsesGenericTemplateAndInsertsSchoolNameIntoNotice() {
        chooseSchool("Other university - general template")

        composeRule.onNodeWithText("University name *").performScrollTo().performTextInput("Example State University")
        composeRule.onNodeWithText("Academic session").performScrollTo().performClick()
        val nextYear = Calendar.getInstance().get(Calendar.YEAR) + 1
        composeRule.onNodeWithText("$nextYear/${nextYear + 1}").performClick()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Fee details").assertIsDisplayed()
        composeRule.onNodeWithText("Refund amount entered by student (NGN) *")
            .performScrollTo().performTextInput("12500")
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Bank details").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Eligibility and attachments").assertIsDisplayed()
        composeRule.onNodeWithText("Review request").performClick()

        composeRule.onNodeWithText("REVIEW").assertIsDisplayed()
        composeRule.onNodeWithText("Prepared with an unofficial tool. Not an official Example State University or NELFUND document.")
            .assertIsDisplayed()
    }

    @Test
    fun studentCanEnterFukRefundAmountAndReviewWithoutCalculation() {
        chooseSchool("Federal University Kashere (FUK)")

        composeRule.onNodeWithText("Student details").assertIsDisplayed()
        composeRule.onNodeWithText("Phone number *").performScrollTo().performTextInput("08012345678")
        composeRule.onNodeWithText("Continue").performClick()

        composeRule.onNodeWithText("Fee details").assertIsDisplayed()
        composeRule.onNodeWithText("Amount paid before NELFUND disbursement (NGN)")
            .performScrollTo().performTextInput("12500")
        composeRule.onNodeWithText("Refund amount entered by student (NGN) *")
            .performScrollTo().performTextInput("12500")
        composeRule.onNodeWithText("Continue").performClick()

        composeRule.onNodeWithText("Bank details").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()

        composeRule.onNodeWithText("Eligibility and attachments").assertIsDisplayed()
        composeRule.onNodeWithText("Review request").performClick()

        composeRule.onNodeWithText("REVIEW").assertIsDisplayed()
        composeRule.onNodeWithText("AMOUNTS ARE ENTERED BY YOU").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Prepared with an unofficial tool. Not an official Federal University Kashere or NELFUND document.")
            .assertIsDisplayed()
    }
}
