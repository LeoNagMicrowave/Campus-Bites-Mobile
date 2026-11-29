package com.campusbites.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusbites.app.data.*
import com.campusbites.app.domain.*
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

abstract class MarketplaceScenarios {
    private lateinit var db: CampusDatabase
    private lateinit var service: CampusService
    private lateinit var admin: Session
    private lateinit var seller: Session
    private lateinit var buyer: Session
    private lateinit var product: Product
    private val password="Classroom 123"
    @Before fun prepare() = runBlocking {
        db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),CampusDatabase::class.java).addCallback(DatabaseInvariants).build()
        service=CampusService(db)
        service.setup("Operator","admin@ciit.edu.ph",password,password)
        service.login("admin@ciit.edu.ph",password)
        admin=service.session.value!!
        service.register("Student Seller","SELL-1","seller@ciit.edu.ph",password,password)
        service.register("Student Buyer","BUY-1","buyer@ciit.edu.ph",password,password)
        service.logout();service.login("seller@ciit.edu.ph",password);seller=service.session.value!!
        service.apply(seller,"Snack Shop",setOf("Snacks"),"Fresh snacks for classmates",true)
        val application=service.snapshot().applications.single()
        service.logout();service.login("admin@ciit.edu.ph",password);admin=service.session.value!!
        service.reviewApplication(admin,application.id,true)
        service.logout();service.login("seller@ciit.edu.ph",password);seller=service.session.value!!
        val id=service.saveProduct(seller,null,ProductDraft("Banana bread","Freshly baked banana bread","Snacks","35.00","10","Cafeteria","","",null))
        product=service.snapshot().products.single {it.id==id}
        service.logout();service.login("buyer@ciit.edu.ph",password);buyer=service.session.value!!
    }
    @After fun close() {db.close()}
    private suspend fun rejected(block: suspend ()->Unit) {
        try {block();fail("Expected a business rule rejection")} catch(expected: RuleViolation) {assertFalse(expected.message.isNullOrBlank())}
    }
    private fun review(quantity: Int=3)=PurchaseReview(product,"Student Seller","Snack Shop",quantity)
    @Test fun idempotenceAndReleaseAreAtomic() = runBlocking {
        val r=review()
        val id=service.place(buyer,r)
        assertEquals(id,service.place(buyer,r))
        var p=db.dao().product(product.id)!!
        assertEquals(7L,p.availableStock);assertEquals(3L,p.reservedStock)
        assertEquals(1,db.dao().orders().size)
        service.transition(buyer,id,"Pending","Cancelled")
        rejected {service.transition(buyer,id,"Pending","Cancelled")}
        p=db.dao().product(product.id)!!
        assertEquals(10L,p.availableStock);assertEquals(0L,p.reservedStock)
        assertEquals(2,db.dao().events().size)
    }
    @Test fun simultaneousLocalPlacementsDoNotOversell() = runBlocking {
        val results=coroutineScope {(1..6).map {async {runCatching {service.place(buyer,review(3))}}}.awaitAll()}
        assertEquals(3,results.count {it.isSuccess})
        assertEquals(Stock(1,9),db.dao().product(product.id)!!.let {Stock(it.availableStock,it.reservedStock)})
        assertEquals(3,db.dao().orders().size)
    }
    @Test fun committedRetryWorksAfterSellout() = runBlocking {
        val r=review(10);val id=service.place(buyer,r)
        assertEquals(id,service.place(buyer,r))
        assertEquals(0L,db.dao().product(product.id)!!.availableStock)
    }
    @Test fun staleSessionAndAdminOrderOverrideAreRejected() = runBlocking {
        val id=service.place(buyer,review())
        service.logout();service.login("admin@ciit.edu.ph",password);admin=service.session.value!!
        rejected {service.place(buyer,review())}
        rejected {service.transition(admin,id,"Pending","Accepted")}
        assertEquals("Pending",db.dao().order(id)!!.status)
    }
    @Test fun contentEditCannotOverwriteStockAndOldReviewIsRejected() = runBlocking {
        service.place(buyer,review())
        service.logout();service.login("seller@ciit.edu.ph",password);seller=service.session.value!!
        service.saveProduct(seller,product,ProductDraft("Banana bread","Updated description of freshly baked bread","Snacks","36.00","10","Cafeteria","","",null))
        assertEquals(7L,db.dao().product(product.id)!!.availableStock)
        rejected {service.setStock(seller,product.id,product.inventoryRevision,"10")}
        service.logout();service.login("buyer@ciit.edu.ph",password);buyer=service.session.value!!
        rejected {service.place(buyer,review())}
        assertEquals(1,db.dao().orders().size)
        assertEquals(3500L,db.dao().orders().single().unitPrice)
    }
    @Test fun releasedStockMayExceedManualCap() = runBlocking {
        val id=service.place(buyer,review())
        service.logout();service.login("seller@ciit.edu.ph",password);seller=service.session.value!!
        val current=db.dao().product(product.id)!!
        service.setStock(seller,product.id,current.inventoryRevision,"100000")
        service.logout();service.login("buyer@ciit.edu.ph",password);buyer=service.session.value!!
        service.transition(buyer,id,"Pending","Cancelled")
        assertEquals(100003L,db.dao().product(product.id)!!.availableStock)
    }
    @Test fun hiddenListingStillAllowsExistingFulfillmentAndSnapshotsSurvive() = runBlocking {
        val id=service.place(buyer,review())
        service.logout();service.login("admin@ciit.edu.ph",password);admin=service.session.value!!
        service.moderateProduct(admin,product.id,true,"Check product description")
        service.logout();service.login("seller@ciit.edu.ph",password);seller=service.session.value!!
        service.transition(seller,id,"Pending","Accepted")
        service.transition(seller,id,"Accepted","Preparing")
        service.transition(seller,id,"Preparing","Ready for Pickup")
        rejected {service.transition(seller,id,"Ready for Pickup","Completed")}
        service.transition(seller,id,"Ready for Pickup","Completed",cashConfirmed=true)
        val p=db.dao().product(product.id)!!
        assertTrue(p.hidden);assertEquals(Stock(7,0),Stock(p.availableStock,p.reservedStock))
        assertEquals(10500L,db.dao().order(id)!!.total)
        assertNotNull(db.dao().order(id)!!.completedAt)
    }
    @Test fun messagesArePrivateAndSuspensionPausesSending() = runBlocking {
        val conversation=service.startConversation(buyer,product.id)
        val token=newId()
        service.send(buyer,conversation,"Hello",token)
        service.send(buyer,conversation,"Hello",token)
        assertEquals(1,service.snapshot().messages.size)
        service.logout();service.login("admin@ciit.edu.ph",password);admin=service.session.value!!
        assertTrue(service.snapshot().messages.isEmpty())
        rejected {service.send(admin,conversation,"Admin message",newId())}
        service.moderateUser(admin,seller.userId,true,"Classroom account restriction")
        service.logout();service.login("buyer@ciit.edu.ph",password);buyer=service.session.value!!
        assertEquals(1,service.snapshot().messages.size)
        rejected {service.send(buyer,conversation,"Are you there?",newId())}
    }
    @Test fun placementFailureRollsBackStockOrderAndHistory() = runBlocking {
        val r=review()
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_event BEFORE INSERT ON events BEGIN SELECT RAISE(ABORT, 'Simulated write failure'); END")
        assertTrue(runCatching {service.place(buyer,r)}.isFailure)
        assertEquals(Stock(10,0),db.dao().product(product.id)!!.let {Stock(it.availableStock,it.reservedStock)})
        assertTrue(db.dao().orders().isEmpty())
        assertTrue(db.dao().events().isEmpty())
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_event")
        service.place(buyer,r)
        assertEquals(1,db.dao().orders().size)
    }
    @Test fun rejectedApplicationsAndAuditRollbackPreserveHistory() = runBlocking {
        service.register("New Applicant","NEW-1","new@ciit.edu.ph",password,password)
        service.logout();service.login("new@ciit.edu.ph",password)
        var applicant=service.session.value!!
        service.apply(applicant,"New Food Shop",setOf("Meals"),"I prepare fresh food for students",true)
        val first=service.snapshot().applications.first()
        service.logout();service.login("admin@ciit.edu.ph",password);admin=service.session.value!!
        service.reviewApplication(admin,first.id,false,"Please clarify your ingredients")
        service.logout();service.login("new@ciit.edu.ph",password);applicant=service.session.value!!
        assertEquals("Please clarify your ingredients",service.snapshot().applications.first().rejection)
        service.apply(applicant,"New Food Shop",setOf("Meals"),"My revised application includes ingredients",true)
        val second=service.snapshot().applications.first {it.status=="Pending"}
        rejected {service.apply(applicant,"Other Shop",setOf("Meals"),"Another application for the same student",true)}
        service.logout();service.login("admin@ciit.edu.ph",password);admin=service.session.value!!
        val before=db.dao().logs().size
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_log BEFORE INSERT ON logs BEGIN SELECT RAISE(ABORT, 'Simulated log failure'); END")
        assertTrue(runCatching {service.reviewApplication(admin,second.id,true)}.isFailure)
        assertNull(db.dao().seller(applicant.userId))
        assertEquals("Pending",db.dao().application(second.id)!!.status)
        assertEquals(before,db.dao().logs().size)
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_log")
        service.reviewApplication(admin,second.id,true)
        rejected {service.reviewApplication(admin,second.id,true)}
        assertEquals(before+1,db.dao().logs().size)
        assertEquals(2,db.dao().applications().count {it.userId==applicant.userId})
    }
    @Test fun suspensionAndListingRestrictionsStayIndependent() = runBlocking {
        val id=service.place(buyer,review())
        service.logout();service.login("seller@ciit.edu.ph",password);seller=service.session.value!!
        service.removeProduct(seller,product.id,true)
        service.logout();service.login("admin@ciit.edu.ph",password);admin=service.session.value!!
        service.moderateProduct(admin,product.id,true,"Listing requires clarification")
        service.moderateUser(admin,seller.userId,true,"Temporary classroom suspension")
        service.moderateUser(admin,seller.userId,false)
        assertTrue(db.dao().product(product.id)!!.hidden)
        service.moderateProduct(admin,product.id,false)
        assertTrue(db.dao().product(product.id)!!.removed)
        assertNotNull(db.dao().seller(seller.userId))
        assertEquals("Pending",db.dao().order(id)!!.status)
        service.moderateUser(admin,seller.userId,true,"Temporary classroom suspension")
        service.logout();service.login("buyer@ciit.edu.ph",password);buyer=service.session.value!!
        assertTrue(service.snapshot().products.isEmpty())
        service.transition(buyer,id,"Pending","Cancelled")
        assertEquals(10L,db.dao().product(product.id)!!.availableStock)
    }
    @Test fun studentReadsExcludeOtherStudentsPrivateFields() = runBlocking {
        val w=service.snapshot()
        val owner=w.people.single {it.id==product.ownerId}
        assertEquals("",owner.email)
        assertNull(owner.studentId)
        assertEquals("",owner.reason)
        rejected {service.saveProduct(buyer,product,ProductDraft("Other name","Other description for a product","Meals","1.00","0","Cafeteria","","",null))}
        rejected {service.moderateProduct(buyer,product.id,true,"Unauthorized hiding request")}
        rejected {service.setStock(buyer,product.id,product.inventoryRevision,"0")}
    }
    @Test fun bundledSchoolPolicyOverridesLegacySettingsAndRejectsOtherDomains() = runBlocking {
        val settings=db.dao().settings()!!
        db.dao().update(settings.copy(campus="Old Campus",domain=""))
        val world=service.snapshot()
        assertEquals("CIIT",world.settings!!.campus)
        assertEquals("ciit.edu.ph",world.settings.domain)
        listOf("student@gmail.com","student@notciit.edu.ph","student@students.ciit.edu.ph","student@ciit.edu.ph.evil").forEachIndexed {i,email->
            rejected {service.register("Wrong Domain","BAD-$i",email,password,password)}
            assertNull(db.dao().byEmail(email))
        }
        service.register("CIIT Student","CIIT-NEW"," New.Student@CIIT.EDU.PH ",password,password)
        assertNotNull(db.dao().byEmail("new.student@ciit.edu.ph"))
        assertEquals(4,db.dao().users().size)
    }
    @Test fun setupUniquenessAndRegistrationDomain() = runBlocking {
        rejected {service.setup("Other Admin","other@ciit.edu.ph",password,password)}
        rejected {service.register("Invalid Student","BAD-1","buyer@ciit.edu.ph.evil",password,password)}
        assertEquals(1,db.dao().users().count {it.role=="Admin"})
    }
}
