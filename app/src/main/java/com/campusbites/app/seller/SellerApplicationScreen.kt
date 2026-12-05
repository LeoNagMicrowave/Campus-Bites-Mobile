package com.campusbites.app.seller

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusbites.app.data.ApplicationRecord
import com.campusbites.app.domain.Person
import com.campusbites.app.domain.categories
import com.campusbites.app.ui.*

private val ruleChecks=listOf("Accurate food and stock details","Handle food safely","Respect fellow students","Show up for agreed pickups")

@Composable
fun SellerApplicationScreen(
    applicant: Person,
    latest: ApplicationRecord?,
    onSubmit: (String, Set<String>, String, Boolean) -> Unit
) {
    val pending=latest?.status=="Pending"
    var reapplying by rememberSaveable(applicant.id,latest?.id) {mutableStateOf(false)}
    val showRejection=latest?.status=="Rejected" && !reapplying
    Screen {
        Heading("Sell food","Apply once. After an admin approves you, you can post listings")
        if(pending) {
            Panel("Application under review",trailing={Status("Pending")}) {
                Text("An admin is checking your application. You can keep buying while you wait; listings unlock once you're approved.",
                    style=MaterialTheme.typography.bodyMedium,color=Muted)
                ApplicationDetails(latest)
                Text("Submitted "+date(latest.submittedAt),style=MaterialTheme.typography.bodySmall,color=Muted)
            }
            HowSellingWorks(1)
            return@Screen
        }
        if(showRejection) {
            Panel("Application not approved",trailing={Status("Rejected")}) {
                Inset {
                    Text("Admin feedback",style=MaterialTheme.typography.labelMedium,color=Muted)
                    Text(latest.rejection,style=MaterialTheme.typography.bodyLarge)
                }
                Text("Review the feedback and submit a new application when you are ready.",style=MaterialTheme.typography.bodyMedium,color=Muted)
                ApplicationDetails(latest)
                Action("Apply again") {reapplying=true}
            }
            HowSellingWorks(0)
            return@Screen
        }
        var shop by rememberSaveable(applicant.id,latest?.id) {mutableStateOf("")}
        var selected by rememberSaveable(applicant.id,latest?.id) {mutableStateOf("")}
        var reason by rememberSaveable(applicant.id,latest?.id) {mutableStateOf("")}
        var agreed by rememberSaveable(applicant.id,latest?.id) {mutableStateOf(false)}
        val busy=LocalBusy.current
        val selectedCategories=selected.split('|').filter {it in categories}.toSet()
        val shopValid=shop.trim().length in 3..60
        val reasonValid=reason.trim().length in 10..1000
        Panel("Seller application",trailing={Status("Not applied")}) {
            Inset {
                Row {
                    LabelValue("Student",applicant.name+" · "+applicant.studentId.orEmpty(),Modifier.weight(1f))
                }
                LabelValue("School email",applicant.email)
            }
            LabeledField("Shop name",shop,{shop=it},placeholder="e.g. "+applicant.name.substringBefore(' ')+"'s Sweets",
                counter=shop.trim().length.toString()+"/60",isError=shop.isNotEmpty() && !shopValid)
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("What will you sell",style=MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    categories.forEach {category->
                        TogglePill(category,category in selectedCategories) {include->
                            val next=if(include) selectedCategories+category else selectedCategories-category
                            selected=categories.filter {it in next}.joinToString("|")
                        }
                    }
                }
            }
            LabeledField("Why would you like to sell",reason,{reason=it},placeholder="Tell the admin what you plan to make and when you are on campus",
                counter=reason.trim().length.toString()+"/1,000",multiline=true,isError=reason.isNotEmpty() && !reasonValid)
            Surface(color=Color.White,shape=MaterialTheme.shapes.small,border=androidx.compose.foundation.BorderStroke(1.dp,Line)) {
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("Marketplace rules",style=MaterialTheme.typography.titleSmall)
                    ruleChecks.forEach {rule->
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Check,null,Modifier.size(16.dp),tint=Green)
                            Text(rule,style=MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Text("Payment is cash on pickup only. No delivery or online payments. Buyers can cancel only while an order is Pending, and you must give a reason when you reject one.",
                        style=MaterialTheme.typography.bodySmall,color=Muted)
                    Row(Modifier.fillMaxWidth().toggleable(value=agreed,enabled=!busy,role=Role.Checkbox,onValueChange={agreed=it}).padding(vertical=6.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(checked=agreed,onCheckedChange=null,colors=CheckboxDefaults.colors(checkedColor=Ink,uncheckedColor=LineStrong))
                        Text("I agree to the marketplace rules.",Modifier.weight(1f).padding(start=12.dp),style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Medium)
                    }
                }
            }
            Action("Submit application",shopValid && selectedCategories.isNotEmpty() && reasonValid && agreed) {
                onSubmit(shop,selectedCategories,reason,agreed)
            }
            if(reapplying) Secondary("Back to application status") {reapplying=false}
        }
        HowSellingWorks(0)
    }
}

@Composable
private fun HowSellingWorks(current: Int) {
    Panel("How selling works") {
        listOf("Apply" to "Fill in this form once.","Admin review" to "An admin checks your application.","Post your food" to "Add listings, set stock and pickup spots.")
            .forEachIndexed {i,(title,detail)->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(if(i==current) Ink else Soft),contentAlignment=Alignment.Center) {
                        Text((i+1).toString(),color=if(i==current) Color.White else Ink,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.SemiBold)
                    }
                    Column {
                        Text(title+if(i==current) " · now" else "",style=MaterialTheme.typography.titleSmall)
                        Text(detail,style=MaterialTheme.typography.bodySmall,color=Muted)
                    }
                }
            }
        HorizontalDivider(color=Line)
        Text("Buyers reserve your stock in the app, then pay you in cash when they pick it up on campus.",style=MaterialTheme.typography.bodySmall,color=Muted)
    }
}

@Composable
private fun ApplicationDetails(application: ApplicationRecord) {
    Inset {
        LabelValue("Shop name",application.shop)
        Text("Will sell",style=MaterialTheme.typography.labelMedium,color=Muted)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) { application.categories.split('|').filter {it.isNotBlank()}.forEach {Tag(it)} }
        Text("Why would you like to sell",style=MaterialTheme.typography.labelMedium,color=Muted)
        Text(application.reason,style=MaterialTheme.typography.bodyMedium)
    }
}

/** Full application record, used by the administrator review screen. */
@Composable
fun SellerApplicationSummary(application: ApplicationRecord) {
    Panel("Application details") {
        ApplicationDetails(application)
        Text("Marketplace rules agreed · version "+application.agreementVersion,style=MaterialTheme.typography.bodySmall,color=Muted)
        Text(date(application.acceptedAt),style=MaterialTheme.typography.bodySmall,color=Muted)
    }
}
