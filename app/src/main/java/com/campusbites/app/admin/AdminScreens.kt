package com.campusbites.app.admin

import com.campusbites.app.ui.*
import com.campusbites.app.config.SchoolConfig
import com.campusbites.app.profile.PasswordForm
import com.campusbites.app.seller.ListingStates
import com.campusbites.app.seller.SellerApplicationSummary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusbites.app.domain.*

@Composable
fun AdminDashboard(w: World,go: (String)->Unit) {
    val metrics=listOf(
        Triple("Registered students",w.people.count {it.role=="Student"},"students"),
        Triple("Approved sellers",w.sellers.size,"applications/Approved"),
        Triple("Pending applications",w.applications.count {it.status=="Pending"},"applications/Pending"),
        Triple("Public listings",w.products.count {w.orderable(it)},"listings"),
        Triple("Pending orders",w.orders.count {it.status=="Pending"},"adminOrders/Pending"),
        Triple("Completed orders",w.orders.count {it.status=="Completed"},"adminOrders/Completed")
    )
    val pending=w.applications.count {it.status=="Pending"}
    val metricIcons=listOf(Icons.Outlined.People,Icons.Outlined.Storefront,Icons.Outlined.Store,
        Icons.Outlined.Restaurant,Icons.Outlined.Schedule,Icons.Outlined.CheckCircle)
    Screen {
        Heading("Admin dashboard",w.settings?.campus.orEmpty()+" · Campus marketplace")
        Card(modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("Seller applications",style=MaterialTheme.typography.labelLarge)
                Text(if(pending==0) "You're all caught up" else "$pending awaiting review",
                    style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                Text(if(pending==0) "New seller requests will appear here." else "Review student shops before they start selling.",
                    style=MaterialTheme.typography.bodyMedium)
                TextButton(onClick={go("applications/Pending")},colors=ButtonDefaults.textButtonColors(contentColor=Ink)) {
                    Text("Review applications")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,Modifier.size(18.dp))
                }
            }
        }
        Text("Marketplace overview",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
        BoxWithConstraints {
            val columns=if(maxWidth<340.dp || LocalDensity.current.fontScale>1.2f) 1 else 2
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                metrics.withIndex().chunked(columns).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        rowItems.forEach { (index,metric) ->
                            val (label,count,target)=metric
                            Card(onClick={go(target)},modifier=Modifier.weight(1f).fillMaxHeight(),
                                colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                                        verticalAlignment=Alignment.CenterVertically) {
                                        Icon(metricIcons[index],null,Modifier.size(22.dp),tint=MaterialTheme.colorScheme.secondary)
                                        Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,Modifier.size(18.dp),
                                            tint=MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(label,style=MaterialTheme.typography.bodyMedium,minLines=if(columns==2) 2 else 1)
                                    Text(count.toString(),style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        Text("Administration",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
        Panel {
            Text("Activity & settings",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
            Text("View moderation history or manage your administrator account.",style=MaterialTheme.typography.bodyMedium)
            Secondary("View activity logs") {go("logs")}
            Secondary("Administrator settings") {go("settings")}
        }
        Text("Student and seller totals include suspended accounts. Public listings exclude removed, hidden, sold-out and suspended-owner listings.",
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
private fun AdminDetailBack(enabled: Boolean,onBack: ()->Unit) {
    val register=LocalBackInterceptor.current
    val currentBack by rememberUpdatedState(onBack)
    DisposableEffect(enabled,register) {
        register(if(enabled) ({currentBack()}) else null)
        onDispose {register(null)}
    }
    BackHandler(enabled) {currentBack()}
}

@Composable
fun AdminStudents(vm: CampusViewModel,w: World) {
    var query by rememberSaveable {mutableStateOf("")}
    var status by rememberSaveable {mutableStateOf("All")}
    var sellerStatus by rememberSaveable {mutableStateOf("All")}
    var selected by rememberSaveable {mutableStateOf<String?>(null)}
    AdminDetailBack(selected!=null) {selected=null}
    fun capability(id: String): String = if(w.sellers.any {it.userId==id}) "Approved" else w.applications.firstOrNull {it.userId==id}?.status ?: "Not applied"
    val student=w.people.firstOrNull {it.id==selected && it.role=="Student"}
    Screen {
        Heading("Students")
        if(student!=null) {
            Secondary("Back to students") {selected=null}
            Panel(student.name) {
                Text(student.studentId.orEmpty());Text(student.email)
                Text("Registered "+date(student.createdAt))
                Status(if(student.active) "Active" else "Suspended")
                Text("Seller: "+capability(student.id))
                if(w.shop(student.id).isNotBlank()) Text(w.shop(student.id))
                if(student.reason.isNotBlank()) Text("Suspension reason: "+student.reason)
                ConfirmAction(if(student.active) "Suspend student" else "Reactivate student",
                    student.name+" · "+student.studentId+". Existing orders and messages will be preserved.",
                    reasonRequired=student.active) {reason,close->
                    vm.action("Account updated",close) {moderateUser(it,student.id,student.active,reason)}
                }
            }
        } else {
            OutlinedTextField(query,{query=it},label={Text("Search name, ID, email or shop")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            Choices("Account",listOf("All","Active","Suspended"),status){status=it}
            Choices("Seller status",listOf("All","Not applied","Pending","Rejected","Approved"),sellerStatus){sellerStatus=it}
            val students=w.people.filter {u->u.role=="Student" &&
                (status=="All" || u.active==(status=="Active")) && (sellerStatus=="All" || capability(u.id)==sellerStatus) &&
                listOf(u.name,u.email,u.studentId.orEmpty(),w.shop(u.id)).any {it.contains(query.trim(),true)}}
            if(students.isEmpty()) Empty("No matching students")
            students.forEach {u->Panel(u.name,{selected=u.id}) {Text(u.studentId.orEmpty()+" · "+u.email);Status(if(u.active) "Active" else "Suspended");Text("Seller: "+capability(u.id))}}
        }
    }
}
@Composable
fun AdminApplications(vm: CampusViewModel,w: World,initialFilter: String="Pending") {
    var selected by rememberSaveable {mutableStateOf<String?>(null)}
    var filter by rememberSaveable {mutableStateOf(initialFilter)}
    val app=w.applications.firstOrNull {it.id==selected}
    AdminDetailBack(selected!=null) {selected=null}
    Screen {
        Heading(if(app==null) "Seller applications" else "Review seller application",if(app==null) "Review applications before students can sell." else "Check the proposed shop, categories and marketplace agreement.")
        if(app==null) {
            Choices("Status",listOf("Pending","All","Approved","Rejected"),filter){filter=it}
            val list=w.applications.filter {filter=="All" || it.status==filter}
            if(list.isEmpty()) Empty("No applications to show")
            list.forEach {a->Panel(a.shop,{selected=a.id}) {Text(a.name+" · "+a.studentId);Status(a.status);Text(date(a.submittedAt))}}
        } else {
            Secondary("Back to applications") {selected=null}
            Panel("Applicant details") {
                Status(app.status)
                Text(app.name);Text(app.studentId);Text(app.email)
                Text("Submitted "+date(app.submittedAt))
                app.decidedAt?.let {Text("Reviewed "+date(it))}
                app.reviewer?.let {Text("Reviewer: "+w.person(it)?.name)}
                if(app.rejection.isNotBlank()) Text("Rejection reason: "+app.rejection)
            }
            SellerApplicationSummary(app)
            val active=w.person(app.userId)?.active==true
            if(!active) Info("Reactivate the applicant before approving or rejecting.")
            if(app.status=="Pending") {
                ConfirmAction("Approve seller",app.name+" will be able to create listings without per-product approval.",enabled=active) {_,close->
                    vm.action("Seller approved",close) {reviewApplication(it,app.id,true)}
                }
                ConfirmAction("Reject application","The applicant will see this reason and may reapply.",true,active) {reason,close->
                    vm.action("Application rejected",close) {reviewApplication(it,app.id,false,reason)}
                }
            }
        }
    }
}
@Composable
fun AdminListings(vm: CampusViewModel,w: World) {
    var selected by rememberSaveable {mutableStateOf<String?>(null)}
    var query by rememberSaveable {mutableStateOf("")}
    var category by rememberSaveable {mutableStateOf("All")}
    var lifecycle by rememberSaveable {mutableStateOf("All")}
    var moderation by rememberSaveable {mutableStateOf("All")}
    val p=w.products.firstOrNull {it.id==selected}
    AdminDetailBack(selected!=null) {selected=null}
    Screen {
        Heading("Food listings")
        if(p==null) {
            OutlinedTextField(query,{query=it},label={Text("Search product, seller or shop")},modifier=Modifier.fillMaxWidth(),singleLine=true)
            Choices("Category",listOf("All")+categories,category){category=it}
            Choices("Listing",listOf("All","Active","Removed"),lifecycle){lifecycle=it}
            Choices("Moderation",listOf("All","Visible","Hidden"),moderation){moderation=it}
            val list=w.products.filter {p->
                (category=="All" || p.category==category) && (lifecycle=="All" || p.removed==(lifecycle=="Removed")) &&
                    (moderation=="All" || p.hidden==(moderation=="Hidden")) &&
                    listOf(p.name,w.person(p.ownerId)?.name.orEmpty(),w.shop(p.ownerId)).any {it.contains(query.trim(),true)}
            }
            if(list.isEmpty()) Empty("No matching listings")
            list.forEach {product->Panel(product.name,{selected=product.id}) {Text(w.shop(product.ownerId)+" · "+money(product.price));ListingStates(product,w)}}
        } else {
            Secondary("Back to listings") {selected=null}
            FoodImage(p.image)
            Panel(p.name) {
                Text(w.person(p.ownerId)?.name.orEmpty()+" · "+w.shop(p.ownerId));Text(p.category)
                Text(p.description);Text(money(p.price))
                Text("Available: "+p.availableStock+" · Reserved: "+p.reservedStock)
                Text(p.pickup);Text(p.instructions)
                ListingStates(p,w)
                p.moderatedAt?.let {Text("Last moderation "+date(it))}
                Text("Administrator cannot edit product content or inventory.")
            }
            ConfirmAction(if(p.hidden) "Restore visibility" else "Hide listing",
                p.name+". Existing orders and independent listing restrictions remain unchanged.",reasonRequired=!p.hidden) {reason,close->
                vm.action("Moderation saved",close) {moderateProduct(it,p.id,!p.hidden,reason)}
            }
        }
    }
}
@Composable
fun AdminLogs(w: World) {
    var action by rememberSaveable {mutableStateOf("All")}
    var target by rememberSaveable {mutableStateOf("")}
    var day by rememberSaveable {mutableStateOf("")}
    Screen {
        Heading("Activity logs","Read-only administrative history")
        Choices("Action",listOf("All","Approve","Reject","Hide","Restore","Suspend","Reactivate"),action){action=it}
        OutlinedTextField(target,{target=it},label={Text("Target type or ID")},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(day,{day=it},label={Text("Date (YYYY-MM-DD, optional)")},modifier=Modifier.fillMaxWidth())
        val parsed=runCatching {java.time.LocalDate.parse(day.trim())}.getOrNull()
        if(day.isNotBlank() && parsed==null) Text("Enter a date as YYYY-MM-DD.",color=Red)
        val logs=w.logs.filter {l->
            (action=="All" || l.action==action) && (l.targetType+" "+l.targetId).contains(target.trim(),true) &&
                (day.isBlank() || java.time.Instant.ofEpochMilli(l.at).atZone(java.time.ZoneId.systemDefault()).toLocalDate()==parsed)
        }
        if(logs.isEmpty()) Empty("No matching activity")
        logs.forEach {l->Panel(l.action+" · "+l.targetType) {
            Text(l.targetId);Text("By "+w.person(l.actorId)?.name);Text(date(l.at))
            if(l.reason.isNotBlank()) Text(l.reason)
        }}
    }
}
@Composable
fun AdminSettings(vm: CampusViewModel,w: World) {
    Screen {
        Heading("Administrator settings")
        Info("Manage your administrator profile and password.")
        Panel("Administrator") {
            Text(w.me?.email.orEmpty()+" (read only)")
            Form(listOf(Input("Display name",w.me?.name.orEmpty())),"Save display name") {v->vm.action {profile(it,v[0],"")}}
        }
        Panel("School") {
            Text(SchoolConfig.NAME,style=MaterialTheme.typography.titleLarge)
            Text("Student email · @"+SchoolConfig.STUDENT_EMAIL_DOMAIN)
        }
        PasswordForm(vm)
        Text("There is no built-in password recovery or backup. Clearing app data or uninstalling loses all local records.")
        Action("Logout",onClick=vm::logout)
    }
}
