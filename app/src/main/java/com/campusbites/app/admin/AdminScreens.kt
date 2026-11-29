package com.campusbites.app.admin

import com.campusbites.app.ui.*
import com.campusbites.app.config.SchoolConfig
import com.campusbites.app.profile.PasswordForm
import com.campusbites.app.seller.ListingStates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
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
        Triple("Approved sellers",w.sellers.size,"students"),
        Triple("Pending applications",w.applications.count {it.status=="Pending"},"applications"),
        Triple("Public listings",w.products.count {w.orderable(it)},"listings"),
        Triple("Pending orders",w.orders.count {it.status=="Pending"},"adminOrders"),
        Triple("Completed orders",w.orders.count {it.status=="Completed"},"adminOrders")
    )
    val scale=androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns=androidx.compose.foundation.lazy.grid.GridCells.Adaptive((170*scale).dp),
        contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        item(span={androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan)}) {Heading("Campus overview",w.settings?.campus.orEmpty())}
        item(span={androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan)}) {Info("Review seller applications, manage listings and keep your campus marketplace running smoothly.")}
        items(metrics.size) {i->val (label,count,target)=metrics[i]; Panel(label,{go(target)}) {Text(count.toString(),style=MaterialTheme.typography.headlineLarge)}}
        item(span={androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan)}) {Text("Student and seller totals include suspended accounts. Public listings exclude removed, hidden, sold-out and suspended-owner listings.")}
    }
}
@Composable
fun AdminStudents(vm: CampusViewModel,w: World) {
    var query by rememberSaveable {mutableStateOf("")}
    var status by rememberSaveable {mutableStateOf("All")}
    var sellerStatus by rememberSaveable {mutableStateOf("All")}
    var selected by rememberSaveable {mutableStateOf<String?>(null)}
    BackHandler(selected!=null) {selected=null}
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
fun AdminApplications(vm: CampusViewModel,w: World) {
    var selected by rememberSaveable {mutableStateOf<String?>(null)}
    var filter by rememberSaveable {mutableStateOf("Pending")}
    val app=w.applications.firstOrNull {it.id==selected}
    BackHandler(selected!=null) {selected=null}
    Screen {
        Heading("Seller applications")
        if(app==null) {
            Choices("Status",listOf("Pending","All","Approved","Rejected"),filter){filter=it}
            val list=w.applications.filter {filter=="All" || it.status==filter}
            if(list.isEmpty()) Empty("No applications to show")
            list.forEach {a->Panel(a.shop,{selected=a.id}) {Text(a.name+" · "+a.studentId);Status(a.status);Text(date(a.submittedAt))}}
        } else {
            Secondary("Back to applications") {selected=null}
            Panel(app.shop) {
                Status(app.status)
                Text(app.name);Text(app.studentId);Text(app.email)
                Text("Categories: "+app.categories.replace("|",", "))
                Text(app.reason)
                Text("Submitted "+date(app.submittedAt))
                Text("Rules version "+app.agreementVersion+" agreed "+date(app.acceptedAt))
                app.decidedAt?.let {Text("Reviewed "+date(it))}
                app.reviewer?.let {Text("Reviewer: "+w.person(it)?.name)}
                if(app.rejection.isNotBlank()) Text("Rejection reason: "+app.rejection)
            }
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
    BackHandler(selected!=null) {selected=null}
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
