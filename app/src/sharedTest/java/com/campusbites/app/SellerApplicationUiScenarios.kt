package com.campusbites.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.campusbites.app.data.*
import com.campusbites.app.domain.*
import com.campusbites.app.seller.SellerApplicationScreen
import com.campusbites.app.ui.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

abstract class SellerApplicationUiScenarios {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    private fun loginThroughUi(email: String) {
        compose.waitUntil(10000) {compose.onAllNodesWithText("Email").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Email").performTextInput(email)
        compose.onNodeWithText("Password").performTextInput("Classroom 123")
        compose.onNodeWithText("Login",useUnmergedTree=true).performScrollTo().performClick()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("Fresh from your campus").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Admin dashboard").fetchSemanticsNodes().isNotEmpty()
        }
    }
    private suspend fun cannotList(service: CampusService) {
        val result=runCatching {
            service.saveProduct(service.session.value!!,null,ProductDraft("Rice bowl","Fresh rice and vegetables","Meals","50.00","5","Cafeteria","","",null))
        }
        assertTrue(result.exceptionOrNull() is RuleViolation)
    }
    @Test fun applicationRequiresRulesAgreementAndAdminReviewBeforeSelling() {
        val app=ApplicationProvider.getApplicationContext<android.app.Application>()
        val db=Room.inMemoryDatabaseBuilder(app,CampusDatabase::class.java).addCallback(DatabaseInvariants).build()
        val service=CampusService(db)
        runBlocking {
            service.setup("Operator","operator@ciit.edu.ph","Classroom 123","Classroom 123")
            service.register("Alex Santos","CIIT-001","alex@ciit.edu.ph","Classroom 123","Classroom 123")
            service.login("alex@ciit.edu.ph","Classroom 123")
            cannotList(service)
        }
        val model=CampusViewModel(app,service,db)
        try {
            compose.setContent {CampusTheme {CampusApp(model)}}
            compose.waitUntil(10000) {compose.onAllNodesWithText("Fresh from your campus").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Sell Food").performClick()
            compose.onNodeWithText("Become a campus seller").assertExists()
            compose.onNodeWithText("Add listing").assertDoesNotExist()
            compose.onNodeWithText("Submit application").assertIsNotEnabled()
            compose.onNodeWithText("Proposed shop name").performScrollTo().performTextInput("CIIT Lunch Club")
            compose.onNode(hasText("Meals") and isToggleable()).performScrollTo().performClick()
            compose.onNodeWithText("Why would you like to sell").performScrollTo().performTextInput("I want to offer fresh meals to other CIIT students.")
            compose.onNodeWithText("Submit application").performScrollTo().assertIsNotEnabled()
            compose.onNode(hasText("I agree to the marketplace rules.") and isToggleable()).performScrollTo().performClick()
            compose.onNodeWithText("Submit application").performScrollTo().assertIsEnabled().performClick()
            compose.waitUntil(15000) {compose.onAllNodesWithText("Application under review").fetchSemanticsNodes().isNotEmpty()}
            compose.onNode(hasText("Proposed shop name") and hasSetTextAction()).assertDoesNotExist()
            compose.onNodeWithText("Add listing").assertDoesNotExist()
            runBlocking {
                cannotList(service)
                val application=service.snapshot().applications.single()
                assertEquals("CIIT Lunch Club",application.shop)
                assertEquals("Meals",application.categories)
                assertEquals("Pending",application.status)
                assertEquals(1,application.agreementVersion)
                assertTrue(application.acceptedAt>0)
                assertNull(db.dao().seller(application.userId))
            }
            compose.onNodeWithText("Profile").performClick()
            compose.onNodeWithText("Logout").performScrollTo().performClick()
            loginThroughUi("operator@ciit.edu.ph")
            compose.onNodeWithContentDescription("Open navigation").performClick()
            compose.onNodeWithText("Seller Applications").performClick()
            compose.onNodeWithText("CIIT Lunch Club").performScrollTo().performClick()
            compose.onNodeWithText("Review seller application").assertExists()
            compose.onNodeWithText("Why would you like to sell").assertExists()
            compose.onNodeWithText("Marketplace rules agreed · version 1").performScrollTo().assertExists()
            compose.onNodeWithText("Approve seller").performScrollTo().performClick()
            compose.onNodeWithText("Confirm").performClick()
            compose.waitUntil(10000) {compose.onAllNodesWithText("Approved").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Seller applications").assertExists()
            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Admin dashboard").assertExists()
            compose.onNodeWithContentDescription("Open navigation").performClick()
            compose.onNodeWithText("Logout").performScrollTo().performClick()
            loginThroughUi("alex@ciit.edu.ph")
            compose.onNodeWithText("Sell Food").performClick()
            compose.onNodeWithText("CIIT Lunch Club").assertExists()
            compose.onNodeWithText("My Listings").performScrollTo().performClick()
            compose.onNodeWithText("My Listings").assertIsSelected()
            compose.onNodeWithText("Add listing").assertExists()
            runBlocking {
                val id=service.saveProduct(service.session.value!!,null,ProductDraft("Rice bowl","Fresh rice and vegetables","Meals","50.00","5","Cafeteria","","",null))
                assertNotNull(db.dao().product(id))
            }
        } finally {
            model.viewModelScope.cancel()
            db.close()
        }
    }
    @Test fun rejectedApplicationShowsFeedbackBeforeAFreshApplication() {
        val person=Person("student","Alex Santos","alex@ciit.edu.ph","CIIT-001","Student",true,"",0)
        val rejected=ApplicationRecord("application",person.id,person.name,person.studentId!!,person.email,"First Shop","Meals",
            "I would like to offer meals to students",acceptedAt=1,submittedAt=1,status="Rejected",pendingOwner=null,
            rejection="Please describe your ingredients more clearly")
        var submitted=false
        compose.setContent {CampusTheme {SellerApplicationScreen(person,rejected) {_,_,_,_->submitted=true}}}
        compose.onNodeWithText("Application not approved").assertExists()
        compose.onNodeWithText(rejected.rejection).assertExists()
        compose.onNodeWithText("Add listing").assertDoesNotExist()
        compose.onNodeWithText("Apply again").performScrollTo().performClick()
        compose.onNodeWithText("Proposed shop name").assertExists()
        compose.onNodeWithText("Submit application").performScrollTo().assertIsNotEnabled()
        compose.onNode(hasText("I agree to the marketplace rules.") and isToggleable()).assertIsOff()
        assertFalse(submitted)
    }
}
