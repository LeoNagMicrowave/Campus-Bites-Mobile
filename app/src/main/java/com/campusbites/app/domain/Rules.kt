package com.campusbites.app.domain

import java.math.BigDecimal
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class RuleViolation(message: String): IllegalArgumentException(message)
fun requireRule(value: Boolean, message: String) { if (!value) throw RuleViolation(message) }
val categories = listOf("Meals","Snacks","Desserts","Drinks","Other")
val pickupChoices = listOf("Main Gate","Cafeteria","Student Lounge","Library Entrance","Other")
val orderStatuses = listOf("Pending","Accepted","Preparing","Ready for Pickup","Completed","Rejected","Cancelled")
val terminalStatuses = setOf("Completed","Rejected","Cancelled")
const val marketplaceRules = "Sell only campus-appropriate food and drinks. Describe ingredients and allergens honestly. Keep prices, photos, availability and pickup details accurate. Maintain food hygiene. Honor accepted orders. Treat students respectfully. Admin may hide listings or suspend accounts with a recorded reason."

fun textRule(value: String, min: Int, max: Int, label: String): String =
    value.trim().also { requireRule(it.length in min..max, "$label must contain $min–$max characters.") }
fun emailRule(value: String): String = value.trim().lowercase(java.util.Locale.ROOT).also {
    requireRule(it.length <= 254 && Regex("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$").matches(it), "Enter a valid email address.")
}
fun studentIdRule(value: String): String = value.trim().uppercase(java.util.Locale.ROOT).also {
    requireRule(Regex("[A-Z0-9-]{3,30}").matches(it), "Student ID needs 3–30 letters, digits or hyphens.")
}
fun domainRule(value: String): String = value.trim().lowercase(java.util.Locale.ROOT).also {
    requireRule(it.isEmpty() || (runCatching { emailRule("student@$it") }.isSuccess && !it.contains('@')), "Enter a domain such as school.edu, or leave blank.")
}
fun priceRule(value: String): Long {
    requireRule(Regex("[0-9]+(\\.[0-9]{1,2})?").matches(value.trim()), "Use a price with at most two decimal places.")
    return runCatching { BigDecimal(value.trim()).movePointRight(2).longValueExact() }.getOrNull().also {
        requireRule(it != null && it in 1..10_000_000L, "Price must be PHP 0.01–100,000.00.")
    }!!
}
fun money(value: Long): String = "PHP " + BigDecimal.valueOf(value,2).toPlainString()
fun passwordRule(value: String) { requireRule(value.length in 8..128, "Password needs 8–128 characters.") }
object Passwords {
    private const val iterations = 600_000
    fun hash(password: String): String {
        passwordRule(password)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(password,salt,iterations)
        return listOf("pbkdf2-sha256",iterations.toString(),Base64.getEncoder().encodeToString(salt),Base64.getEncoder().encodeToString(hash)).joinToString("$")
    }
    private fun derive(password: String,salt: ByteArray,count: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(),salt,count,256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
    }
    fun verify(password: String, encoded: String): Boolean = runCatching {
        if (password.length !in 8..128) return false
        val parts=encoded.split('$')
        require(parts[0]=="pbkdf2-sha256")
        val count=parts[1].toInt()
        require(count in 100_000..2_000_000)
        MessageDigest.isEqual(derive(password,Base64.getDecoder().decode(parts[2]),count),Base64.getDecoder().decode(parts[3]))
    }.getOrDefault(false)
}
data class Stock(val available: Long,val reserved: Long) {
    init { requireRule(available>=0 && reserved>=0,"Invalid inventory balance.") }
    fun reserve(q: Int): Stock {
        requireRule(q in 1..999 && available>=q,"This quantity is no longer available.")
        return Stock(available-q,Math.addExact(reserved,q.toLong()))
    }
    fun release(q: Int): Stock {
        requireRule(q>0 && reserved>=q,"Reservation conflict. Refresh this order.")
        return Stock(Math.addExact(available,q.toLong()),reserved-q)
    }
    fun consume(q: Int): Stock {
        requireRule(q>0 && reserved>=q,"Reservation conflict. Refresh this order.")
        return Stock(available,reserved-q)
    }
}
fun allowedTransition(current: String,next: String,buyer: Boolean): Boolean =
    if(buyer) current=="Pending" && next=="Cancelled"
    else when(current) {
        "Pending" -> next=="Accepted" || next=="Rejected"
        "Accepted" -> next=="Preparing"
        "Preparing" -> next=="Ready for Pickup"
        "Ready for Pickup" -> next=="Completed"
        else -> false
    }
