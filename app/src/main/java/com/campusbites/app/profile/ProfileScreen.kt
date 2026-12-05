package com.campusbites.app.profile

import com.campusbites.app.ui.*

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusbites.app.domain.*

@Composable
fun ProfileScreen(vm: CampusViewModel,w: World,go: (String)->Unit) {
    val me=w.me ?: return
    val seller=w.sellers.firstOrNull {it.userId==me.id}
    val application=w.applications.firstOrNull {it.userId==me.id}
    Screen {
        Heading("Profile")
        Panel {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Avatar(me.name,60.dp,neutral=true)
                Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text(me.name,style=MaterialTheme.typography.headlineSmall.copy(fontSize=22.sp))
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(if(seller!=null) "Student seller" else "Student",style=MaterialTheme.typography.bodyMedium,color=Muted)
                        Status(if(me.active) "Active" else "Suspended")
                    }
                }
            }
            var name by rememberSaveable(me.name) {mutableStateOf(me.name)}
            Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                LabeledField("Display name",name,{name=it},Modifier.weight(1f))
                Action("Save name",name.trim().isNotEmpty() && name.trim()!=me.name,Modifier.padding(bottom=4.dp)) {
                    vm.action("Name saved") {profile(it,name,seller?.shop.orEmpty())}
                }
            }
            Text("Shown to sellers and buyers in orders and messages",style=MaterialTheme.typography.bodySmall,color=Muted)
            HorizontalDivider(color=Line)
            Row {
                LabelValue("Student ID",me.studentId.orEmpty(),Modifier.weight(1f))
                LabelValue("School email",me.email,Modifier.weight(1.4f))
            }
        }
        Panel("Activity") {
            val rows=listOf("Purchases" to w.orders.count {it.buyerId==me.id},"Sales" to w.orders.count {it.sellerId==me.id},
                "Current listings" to w.products.count {it.ownerId==me.id && w.orderable(it)})
            rows.forEachIndexed {i,(label,count)->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
                    Text(count.toString(),style=MaterialTheme.typography.titleLarge)
                }
                if(i<rows.lastIndex) HorizontalDivider(color=Line)
            }
            Text("Counts include cancelled and rejected orders",style=MaterialTheme.typography.labelSmall,color=Muted)
        }
        Panel("Selling",trailing={Status(when {seller!=null -> "Approved"; application!=null -> application.status; else -> "Not applied"})}) {
            if(seller!=null) {
                Text("You run "+seller.shop+". Manage listings and incoming orders from Sell.",style=MaterialTheme.typography.bodyMedium,color=Muted)
                var shop by rememberSaveable(seller.shop) {mutableStateOf(seller.shop)}
                Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    LabeledField("Shop name",shop,{shop=it},Modifier.weight(1f))
                    Action("Save",shop.trim().isNotEmpty() && shop.trim()!=seller.shop,Modifier.padding(bottom=4.dp)) {
                        vm.action("Shop name saved") {profile(it,me.name,shop)}
                    }
                }
            } else {
                Text(when(application?.status) {
                    "Pending" -> "Your application is waiting for an admin to review it."
                    "Rejected" -> "Your last application was not approved. Review the feedback and apply again."
                    else -> "Apply once. After an admin approves you, you can post your own food."
                },style=MaterialTheme.typography.bodyMedium,color=Muted)
            }
            Secondary(when {
                seller!=null -> "Open your shop"
                application?.status=="Pending" -> "View application"
                application?.status=="Rejected" -> "Review feedback"
                else -> "Apply to sell"
            },modifier=Modifier) {go("sell")}
        }
        PasswordForm(vm)
        Secondary("Logout",icon=Icons.AutoMirrored.Outlined.Logout,onClick=vm::logout)
    }
}

@Composable
fun PasswordForm(vm: CampusViewModel) {
    var expanded by rememberSaveable {mutableStateOf(false)}
    if(!expanded) Secondary("Change password",icon=Icons.Outlined.Lock) {expanded=true}
    else Panel("Change password") {
        Form(listOf(Input("Current password",password=true),Input("New password",password=true,hint="At least 8 characters"),Input("Confirm new password",password=true)),"Save password") {v->
            vm.action("Password changed",{expanded=false}) { password(it,v[0],v[1],v[2]) }
        }
        Secondary("Cancel") {expanded=false}
    }
}
