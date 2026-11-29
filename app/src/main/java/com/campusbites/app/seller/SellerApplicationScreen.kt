package com.campusbites.app.seller

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusbites.app.config.SchoolConfig
import com.campusbites.app.data.ApplicationRecord
import com.campusbites.app.domain.Person
import com.campusbites.app.domain.categories
import com.campusbites.app.domain.marketplaceRules
import com.campusbites.app.ui.*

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
        Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=MaterialTheme.shapes.medium) {
            Icon(Icons.Outlined.Storefront,null,Modifier.padding(16.dp).size(32.dp))
        }
        Heading(
            if(pending) "Application under review" else if(showRejection) "Application not approved" else "Become a campus seller",
            "Sell food to the "+SchoolConfig.NAME+" community after administrator approval."
        )
        ApplicationSteps(pending)
        if(pending) {
            Status("Pending")
            Info("Your application is with the administrator for review. You can add food listings after it is approved. You can continue shopping while you wait.")
            SellerApplicationSummary(latest)
            Text("Submitted "+date(latest.submittedAt),style=MaterialTheme.typography.bodySmall)
            return@Screen
        }
        if(showRejection) {
            Panel("Administrator feedback") {
                Status("Rejected")
                Text(latest.rejection)
                Text("Review the feedback and submit a new application when you are ready.")
            }
            SellerApplicationSummary(latest)
            Action("Apply again") {reapplying=true}
            return@Screen
        }
        Info("Complete the application below. Submitting an application does not unlock selling; an administrator must approve it first.")
        Panel("Applicant details") {
            Text(applicant.name,fontWeight=FontWeight.SemiBold)
            Text(applicant.studentId.orEmpty())
            Text(applicant.email)
        }
        var shop by rememberSaveable(applicant.id,latest?.id) {mutableStateOf("")}
        var selected by rememberSaveable(applicant.id,latest?.id) {mutableStateOf("")}
        var reason by rememberSaveable(applicant.id,latest?.id) {mutableStateOf("")}
        var agreed by rememberSaveable(applicant.id,latest?.id) {mutableStateOf(false)}
        val busy=LocalBusy.current
        val selectedCategories=selected.split('|').filter {it in categories}.toSet()
        val shopValid=shop.trim().length in 3..60
        val reasonValid=reason.trim().length in 10..1000
        Panel("Tell us about your shop") {
            OutlinedTextField(
                value=shop,onValueChange={shop=it},label={Text("Proposed shop name")},
                supportingText={Text("3–60 characters · "+shop.trim().length+" / 60")},
                isError=shop.isNotEmpty() && !shopValid,
                singleLine=true,enabled=!busy,modifier=Modifier.fillMaxWidth()
            )
            Text("Intended food categories",style=MaterialTheme.typography.titleSmall)
            Text("Choose one or more categories.",style=MaterialTheme.typography.bodySmall)
            categories.forEach {category->
                val checked=category in selectedCategories
                Surface(
                    color=if(checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    shape=MaterialTheme.shapes.small,
                    border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),
                    modifier=Modifier.fillMaxWidth().toggleable(
                        value=checked,enabled=!busy,role=Role.Checkbox,
                        onValueChange={include->
                            val next=if(include) selectedCategories+category else selectedCategories-category
                            selected=categories.filter {it in next}.joinToString("|")
                        }
                    )
                ) {
                    Row(Modifier.padding(horizontal=12.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(checked=checked,onCheckedChange=null)
                        Text(category,Modifier.padding(start=12.dp,top=12.dp,bottom=12.dp))
                    }
                }
            }
            OutlinedTextField(
                value=reason,onValueChange={reason=it},
                label={Text("Why would you like to sell")},
                supportingText={Text("Tell us about your food and plans. 10–1000 characters · "+reason.trim().length+" / 1000")},
                isError=reason.isNotEmpty() && !reasonValid,
                minLines=4,enabled=!busy,modifier=Modifier.fillMaxWidth()
            )
        }
        Panel("Marketplace rules") {
            Text(marketplaceRules,style=MaterialTheme.typography.bodyMedium)
            HorizontalDivider()
            Text("Seller policies",style=MaterialTheme.typography.titleSmall)
            Text("• Cash payment at pickup.",style=MaterialTheme.typography.bodyMedium)
            Text("• Buyers may cancel only while an order is Pending.",style=MaterialTheme.typography.bodyMedium)
            Text("• Sellers must provide a reason when rejecting an order.",style=MaterialTheme.typography.bodyMedium)
            Text("• Sellers must honor accepted orders and communicate pickup problems through Messages.",style=MaterialTheme.typography.bodyMedium)
            Text("• Admin may hide listings or suspend accounts with a recorded reason.",style=MaterialTheme.typography.bodyMedium)
            Row(
                modifier=Modifier.fillMaxWidth().toggleable(value=agreed,enabled=!busy,role=Role.Checkbox,onValueChange={agreed=it}).padding(vertical=8.dp),
                verticalAlignment=Alignment.CenterVertically
            ) {
                Checkbox(checked=agreed,onCheckedChange=null)
                Text("I agree to the marketplace rules.",Modifier.weight(1f).padding(start=12.dp))
            }
        }
        Action("Submit application",shopValid && selectedCategories.isNotEmpty() && reasonValid && agreed) {
            onSubmit(shop,selectedCategories,reason,agreed)
        }
        Text("Your proposed shop and application answers will be sent to the administrator.",style=MaterialTheme.typography.bodySmall)
        if(reapplying) Secondary("Back to application status") {reapplying=false}
    }
}

@Composable
private fun ApplicationSteps(pending: Boolean) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("Apply","Admin review","Start selling").forEachIndexed {index,label->
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Surface(shape=CircleShape,color=if(index==if(pending) 1 else 0) Yellow else MaterialTheme.colorScheme.surfaceVariant) {
                    Text((index+1).toString(),Modifier.padding(horizontal=14.dp,vertical=10.dp),fontWeight=FontWeight.Bold)
                }
                Text(label,style=MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun SellerApplicationSummary(application: ApplicationRecord) {
    Panel("Application details") {
        Text("Proposed shop name",style=MaterialTheme.typography.labelLarge)
        Text(application.shop,style=MaterialTheme.typography.titleMedium)
        Text("Intended food categories",style=MaterialTheme.typography.labelLarge)
        Text(application.categories.replace("|",", "))
        Text("Why would you like to sell",style=MaterialTheme.typography.labelLarge)
        Text(application.reason)
        HorizontalDivider()
        Text("Marketplace rules agreed · version "+application.agreementVersion,style=MaterialTheme.typography.bodySmall)
        Text(date(application.acceptedAt),style=MaterialTheme.typography.bodySmall)
    }
}
