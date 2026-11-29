package com.campusbites.app

import com.campusbites.app.domain.*
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    @Test fun reservationReleaseAndCompletionConserveUnits() {
        val start=Stock(10,0)
        val reserved=start.reserve(3)
        assertEquals(Stock(7,3),reserved)
        assertEquals(start,reserved.release(3))
        assertEquals(Stock(7,0),reserved.consume(3))
    }
    @Test fun releaseCanExceedManualInputLimit() {
        assertEquals(Stock(100003,0),Stock(100000,3).release(3))
    }
    @Test fun stockRejectsOversellingAndDoubleRelease() {
        assertThrows(RuleViolation::class.java) {Stock(2,0).reserve(3)}
        assertThrows(RuleViolation::class.java) {Stock(10,0).release(3)}
        assertThrows(RuleViolation::class.java) {Stock(10,0).consume(3)}
    }
    @Test fun priceIsExactAndBounded() {
        assertEquals(3501L,priceRule("35.01"))
        assertEquals("PHP 0.01",money(1))
        assertEquals("PHP 100000.00",money(10000000))
        listOf("0","-1","1.001","NaN","100000.01","1e2").forEach { value->
            assertThrows(RuleViolation::class.java) {priceRule(value)}
        }
    }
    @Test fun exhaustiveTransitionMatrix() {
        val seller=setOf("Pending:Accepted","Pending:Rejected","Accepted:Preparing","Preparing:Ready for Pickup","Ready for Pickup:Completed")
        orderStatuses.forEach {from->orderStatuses.forEach {to->
            assertEquals(seller.contains("$from:$to"),allowedTransition(from,to,false))
            assertEquals(from=="Pending" && to=="Cancelled",allowedTransition(from,to,true))
        }}
    }
    @Test fun identityNormalizationAndExactDomainAreExplicit() {
        assertEquals("AB-123",studentIdRule(" ab-123 "))
        assertEquals("student@school.edu",emailRule(" Student@School.EDU "))
        assertEquals("school.edu",domainRule(" School.EDU "))
        assertThrows(RuleViolation::class.java) {studentIdRule("ab 123")}
        assertThrows(RuleViolation::class.java) {domainRule("@school.edu")}
    }
    @Test fun saltedPasswordsPreserveWhitespaceAndCase() {
        val password=" passWord 123 "
        val first=Passwords.hash(password); val second=Passwords.hash(password)
        assertNotEquals(first,second)
        assertTrue(Passwords.verify(password,first))
        assertFalse(Passwords.verify(password.trim(),first))
        assertFalse(Passwords.verify(password.lowercase(),first))
    }
}
