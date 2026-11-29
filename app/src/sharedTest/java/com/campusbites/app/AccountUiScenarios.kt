package com.campusbites.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusbites.app.data.CampusDatabase
import com.campusbites.app.domain.CampusService
import com.campusbites.app.ui.*
import com.campusbites.app.data.Conversation
import com.campusbites.app.data.Message
import com.campusbites.app.domain.Person
import com.campusbites.app.domain.World
import com.campusbites.app.messaging.ChatContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith

abstract class AccountUiScenarios {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    @Test fun loginLogoutAndAccountSwitchClearProtectedUi() {
        val app=ApplicationProvider.getApplicationContext<android.app.Application>()
        val db=Room.inMemoryDatabaseBuilder(app,CampusDatabase::class.java).build()
        val service=CampusService(db)
        runBlocking {
            service.setup("Operator","admin@ciit.edu.ph","Classroom 123","Classroom 123")
            service.register("First Student","FIRST-1","first@ciit.edu.ph","Classroom 123","Classroom 123")
            service.register("Second Student","SECOND-1","second@ciit.edu.ph","Classroom 123","Classroom 123")
        }
        val model=CampusViewModel(app,service,db)
        compose.setContent {CampusTheme {CampusApp(model)}}
        compose.waitUntil(10000) {compose.onAllNodesWithText("Email").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Email").performTextInput("first@ciit.edu.ph")
        compose.onNodeWithText("Password").performTextInput("Classroom 123")
        compose.onNodeWithText("Login",useUnmergedTree=true).performScrollTo().performClick()
        compose.waitUntil(15000) {compose.onAllNodesWithText("Fresh from your campus").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Profile").performClick()
        compose.onNodeWithText("first@ciit.edu.ph").assertExists()
        compose.onNodeWithText("Logout").performScrollTo().performClick()
        compose.waitUntil(10000) {compose.onAllNodesWithText("Email").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("first@ciit.edu.ph").assertDoesNotExist()
        compose.onNodeWithText("Email").performTextInput("second@ciit.edu.ph")
        compose.onNodeWithText("Password").performTextInput("Classroom 123")
        compose.onNodeWithText("Login",useUnmergedTree=true).performScrollTo().performClick()
        compose.waitUntil(15000) {compose.onAllNodesWithText("Fresh from your campus").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Profile").performClick()
        compose.onNodeWithText("second@ciit.edu.ph").assertExists()
        compose.onNodeWithText("first@ciit.edu.ph").assertDoesNotExist()
        model.viewModelScope.cancel()
        db.close()
    }

    @Test fun firstRunUsesCiitWithoutSchoolConfigurationFields() {
        val app=ApplicationProvider.getApplicationContext<android.app.Application>()
        val db=Room.inMemoryDatabaseBuilder(app,CampusDatabase::class.java).build()
        val service=CampusService(db)
        val model=CampusViewModel(app,service,db)
        compose.setContent {CampusTheme {CampusApp(model)}}
        compose.waitUntil(10000) {compose.onAllNodesWithText("Administrator details").fetchSemanticsNodes().isNotEmpty()}
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(4)
        compose.onNodeWithText("Campus name").assertDoesNotExist()
        compose.onNodeWithText("Student email domain (optional)").assertDoesNotExist()
        compose.onNodeWithText("Administrator name").performTextInput("School Operator")
        compose.onNodeWithText("Login email").performTextInput("operator@ciit.edu.ph")
        compose.onNodeWithText("Password").performTextInput("Classroom 123")
        compose.onNodeWithText("Confirm password").performTextInput("Classroom 123")
        compose.onNodeWithText("Create administrator").performScrollTo().performClick()
        compose.waitUntil(15000) {compose.onAllNodesWithText("Email").fetchSemanticsNodes().isNotEmpty()}
        runBlocking {
            org.junit.Assert.assertEquals("CIIT",service.snapshot().settings!!.campus)
            org.junit.Assert.assertEquals("ciit.edu.ph",service.snapshot().settings!!.domain)
        }
        compose.onNodeWithText("Create student account").performScrollTo().performClick()
        compose.onNodeWithText("Use your @ciit.edu.ph email to join CIIT.",substring=true).assertExists()
        model.viewModelScope.cancel()
        db.close()
    }

    @Test fun longConversationKeepsComposerReachable() {
        val buyer=Person("buyer","Alex","alex@ciit.edu.ph","CIIT-001","Student",true,"",0)
        val seller=Person("seller","Sam","sam@ciit.edu.ph","CIIT-002","Student",true,"",0)
        val world=World(ready=true,me=buyer,people=listOf(buyer,seller),
            conversations=listOf(Conversation("chat",buyer.id,seller.id,0,80)),
            messages=(1..80).map {Message("message-$it","token-$it","chat",seller.id,"Message $it",it.toLong())})
        var sent=""
        compose.setContent {
            CampusTheme {
                Box(Modifier.height(500.dp)) {
                    ChatContent(world,"chat",onRefresh={}) {body,_,saved->sent=body;saved()}
                }
            }
        }
        compose.onNodeWithText("Message 80").assertIsDisplayed()
        compose.onNodeWithText("Write a message").assertIsDisplayed().performTextInput("Pickup at noon?")
        compose.onNodeWithText("Send").assertIsDisplayed().performClick()
        compose.runOnIdle {org.junit.Assert.assertEquals("Pickup at noon?",sent)}
        val draft=compose.onNode(hasSetTextAction() and hasText("Write a message"))
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        org.junit.Assert.assertEquals("",draft)
    }

    @Test fun passwordsAreNotRestoredButEmailDraftIs() {
        val app=ApplicationProvider.getApplicationContext<android.app.Application>()
        val db=Room.inMemoryDatabaseBuilder(app,CampusDatabase::class.java).build()
        val service=CampusService(db)
        runBlocking { service.setup("Operator","admin@ciit.edu.ph","Classroom 123","Classroom 123") }
        val model=CampusViewModel(app,service,db)
        val restoration=StateRestorationTester(compose)
        restoration.setContent {CampusTheme {CampusApp(model)}}
        compose.waitUntil(10000) {compose.onAllNodesWithText("Email").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("Email").performTextInput("draft@ciit.edu.ph")
        compose.onNodeWithText("Password").performTextInput("Temporary secret")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Email").assertTextContains("draft@ciit.edu.ph")
        val password=compose.onNode(hasSetTextAction() and hasText("Password")).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        org.junit.Assert.assertEquals("",password)
        model.viewModelScope.cancel()
        db.close()
    }
}
