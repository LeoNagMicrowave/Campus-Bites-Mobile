package com.campusbites.app.profile

import com.campusbites.app.ui.*

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.campusbites.app.domain.*
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(vm: CampusViewModel,w: World,go: (String)->Unit) {
    val me=w.me ?: return
    val seller=w.sellers.firstOrNull {it.userId==me.id}
    val application=w.applications.firstOrNull {it.userId==me.id}
    Screen {
        Heading("Your profile")
        Panel(me.name) {
            Text(me.studentId.orEmpty()); Text(me.email)
            Status(if(seller==null) "Buyer" else "Approved seller")
            if(seller==null) application?.let { application->
                Text("Seller application",style=MaterialTheme.typography.labelLarge)
                Status(application.status)
                if(application.rejection.isNotBlank()) Text(application.rejection)
            }
        }
        Panel("Your campus activity") {
            Text("Purchases · "+w.orders.count {it.buyerId==me.id && it.status=="Completed"})
            Text("Sales · "+w.orders.count {it.sellerId==me.id && it.status=="Completed"})
            Text("Public listings · "+w.products.count {it.ownerId==me.id && w.orderable(it)})
        }
        Secondary("History") {go("history")}
        Secondary(when {
            seller!=null -> "Open seller dashboard"
            application?.status=="Pending" -> "View application status"
            application?.status=="Rejected" -> "Review application feedback"
            else -> "Apply to Sell"
        }) {go("sell")}
        Panel("Edit profile") {
            Form(listOf(Input("Full name",me.name))+(if(seller!=null) listOf(Input("Shop name",seller.shop)) else emptyList()),"Save profile") {v->
                vm.action {profile(it,v[0],v.getOrElse(1){""})}
            }
        }
        PasswordForm(vm)
        Action("Logout",onClick=vm::logout)
    }
}
@Composable
fun PasswordForm(vm: CampusViewModel) {
    var expanded by rememberSaveable {mutableStateOf(false)}
    Secondary("Change password") {expanded=!expanded}
    if(expanded) Panel("Change password") {
        Form(listOf(Input("Current password",password=true),Input("New password",password=true),Input("Confirm new password",password=true)),"Save password") {v->
            vm.action("Password changed",{expanded=false}) { password(it,v[0],v[1],v[2]) }
        }
    }
}
