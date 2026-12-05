package com.campusbites.app.admin

import com.campusbites.app.ui.*
import com.campusbites.app.config.SchoolConfig
import com.campusbites.app.profile.PasswordForm
import com.campusbites.app.seller.ListingStates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusbites.app.data.ApplicationRecord
import com.campusbites.app.domain.*

/** A tappable list row: leading visual, two lines of text, trailing tag. */
@Composable
private fun ListRow(title: String,subtitle: String,onClick: ()->Unit,leading: @Composable ()->Unit,trailing: @Composable ()->Unit={}) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role=Role.Button,onClick=onClick).padding(horizontal=8.dp,vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        leading()
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,style=MaterialTheme.typography.titleSmall.copy(fontSize=15.sp),maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(subtitle,style=MaterialTheme.typography.bodySmall,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
private fun RowsCard(footer: String="",content: @Composable ColumnScope.()->Unit) {
    Panel(padding=8.dp) {
        Column(verticalArrangement=Arrangement.spacedBy(2.dp),content=content)
        if(footer.isNotBlank()) {
            HorizontalDivider(color=Line)
            Text(footer,Modifier.padding(horizontal=8.dp,vertical=4.dp),style=MaterialTheme.typography.labelSmall,color=Muted)
        }
    }
}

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
    val metricIcons=listOf(Icons.Outlined.People,Icons.Outlined.Storefront,Icons.Outlined.AssignmentTurnedIn,
        Icons.Outlined.LocalOffer,Icons.Outlined.Schedule,Icons.Outlined.CheckCircle)
    Screen {
        Heading("Admin dashboard",w.settings?.campus.orEmpty()+" · Campus marketplace")
        Panel(onClick={go("applications/Pending")}) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text("Seller applications",style=MaterialTheme.typography.labelLarge,color=Muted)
                    Text(if(pending==0) "You're all caught up" else "$pending awaiting review",style=MaterialTheme.typography.headlineSmall)
                    Text(if(pending==0) "New seller requests will appear here." else "Review student shops before they start selling.",
                        style=MaterialTheme.typography.bodyMedium,color=Muted)
                }
                if(pending>0) Status("Pending")
            }
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Review applications",style=MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,Modifier.size(16.dp))
            }
        }
        Text("Marketplace overview",style=MaterialTheme.typography.titleLarge.copy(fontSize=19.sp))
        BoxWithConstraints {
            val columns=if(maxWidth<340.dp || LocalDensity.current.fontScale>1.2f) 1 else 2
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                metrics.withIndex().chunked(columns).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        rowItems.forEach { (index,metric) ->
                            val (label,count,target)=metric
                            Panel(onClick={go(target)},modifier=Modifier.weight(1f).fillMaxHeight(),padding=16.dp) {
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                    Icon(metricIcons[index],null,Modifier.size(20.dp),tint=Muted)
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,Modifier.size(16.dp),tint=Muted)
                                }
                                Text(label,style=MaterialTheme.typography.bodyMedium,color=Muted,minLines=if(columns==2) 2 else 1)
                                Text(count.toString(),style=MaterialTheme.typography.headlineMedium)
                            }
                        }
                    }
                }
            }
        }
        Panel("Activity & settings") {
            Text("View moderation history or manage your administrator account.",style=MaterialTheme.typography.bodyMedium,color=Muted)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Secondary("Activity logs",modifier=Modifier.weight(1f)) {go("logs")}
                Secondary("Settings",modifier=Modifier.weight(1f)) {go("settings")}
            }
        }
        Text("Student and seller totals include suspended accounts. Public listings exclude removed, hidden, sold-out and suspended-owner listings.",
            style=MaterialTheme.typography.bodySmall,color=Muted)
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
        if(student!=null) {
            Heading("Student","Account details and moderation")
            Panel {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    Avatar(student.name,56.dp)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(student.name,style=MaterialTheme.typography.headlineSmall.copy(fontSize=22.sp))
                        Text(student.studentId.orEmpty()+" · "+student.email,style=MaterialTheme.typography.bodySmall,color=Muted)
                    }
                }
                Row {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text("Account",style=MaterialTheme.typography.labelMedium,color=Muted); Status(if(student.active) "Active" else "Suspended")
                    }
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text("Seller",style=MaterialTheme.typography.labelMedium,color=Muted); Status(capability(student.id))
                    }
                }
                LabelValue("Registered",date(student.createdAt))
                if(w.shop(student.id).isNotBlank()) LabelValue("Shop",w.shop(student.id))
                if(student.reason.isNotBlank()) Inset { Text("Suspension reason",style=MaterialTheme.typography.labelMedium,color=Muted); Text(student.reason) }
                ConfirmAction(if(student.active) "Suspend student" else "Reactivate student",
                    student.name+" · "+student.studentId+". Existing orders and messages will be preserved.",
                    reasonRequired=student.active,danger=student.active,primary=!student.active) {reason,close->
                    vm.action("Account updated",close) {moderateUser(it,student.id,student.active,reason)}
                }
            }
        } else {
            Heading("Students","Everyone registered on campus")
            SearchBox(query,{query=it},"Search name, ID, email or shop")
            Choices("Account",listOf("All","Active","Suspended"),status){status=it}
            Choices("Seller status",listOf("All","Not applied","Pending","Rejected","Approved"),sellerStatus){sellerStatus=it}
            val students=w.people.filter {u->u.role=="Student" &&
                (status=="All" || u.active==(status=="Active")) && (sellerStatus=="All" || capability(u.id)==sellerStatus) &&
                listOf(u.name,u.email,u.studentId.orEmpty(),w.shop(u.id)).any {it.contains(query.trim(),true)}}
            if(students.isEmpty()) Empty("No matching students")
            else RowsCard(students.size.toString()+" of "+w.people.count {it.role=="Student"}+" students") {
                students.forEach {u->
                    ListRow(u.name,u.studentId.orEmpty()+" · "+u.email,{selected=u.id},leading={Avatar(u.name,36.dp)}) {
                        Status(if(!u.active) "Suspended" else if(capability(u.id)=="Approved") "Approved" else "Active")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminApplications(vm: CampusViewModel,w: World,initialFilter: String="Pending") {
    var selected by rememberSaveable {mutableStateOf<String?>(null)}
    var filter by rememberSaveable {mutableStateOf(initialFilter)}
    var query by rememberSaveable {mutableStateOf("")}
    val app=w.applications.firstOrNull {it.id==selected}
    // Applications are numbered in the order they were submitted, like "#7".
    val numbers=w.applications.sortedWith(compareBy<ApplicationRecord> {it.submittedAt}.thenBy {it.id}).withIndex().associate {(i,a)->a.id to i+1}
    AdminDetailBack(selected!=null) {selected=null}
    Screen {
        if(app==null) {
            Heading("Seller applications","Review who can sell on campus")
            SearchBox(query,{query=it},"Search name, shop or ID")
            val statuses=listOf("All","Pending","Approved","Rejected")
            Choices("",statuses,filter,counts=statuses.associateWith {s->if(s=="All") w.applications.size else w.applications.count {it.status==s}}) {filter=it}
            val list=w.applications.filter {a->(filter=="All" || a.status==filter) &&
                listOf(a.name,a.shop,a.studentId,"#"+numbers[a.id]).any {it.contains(query.trim(),true)}}
            if(list.isEmpty()) Empty("No applications to show","New seller applications will appear here.")
            else RowsCard(list.size.toString()+" of "+w.applications.size+" applications · newest first") {
                list.forEach {a->
                    ListRow(a.shop,"#"+numbers[a.id]+" · "+a.name+" · "+shortDate(a.submittedAt)+", "+time(a.submittedAt),{selected=a.id},
                        leading={Avatar(a.name,36.dp)}) { Status(a.status) }
                }
            }
        } else {
            Heading("Review seller application")
            val active=w.person(app.userId)?.active==true
            Panel {
                Row(verticalAlignment=Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text("Application #"+numbers[app.id],style=MaterialTheme.typography.labelMedium,color=Muted)
                        Text(app.shop,style=MaterialTheme.typography.headlineSmall.copy(fontSize=24.sp))
                    }
                    Status(app.status)
                }
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Avatar(app.name,46.dp)
                    Column {
                        Text(app.name,style=MaterialTheme.typography.titleMedium)
                        Text(app.studentId+" · "+app.email,style=MaterialTheme.typography.bodySmall,color=Muted)
                    }
                }
                Row {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text("Will sell",style=MaterialTheme.typography.labelMedium,color=Muted)
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            app.categories.split('|').filter {it.isNotBlank()}.forEach {Tag(it)}
                        }
                    }
                    LabelValue("Submitted",shortDate(app.submittedAt)+", "+time(app.submittedAt),Modifier.weight(1f))
                }
                Row {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text("Marketplace rules",style=MaterialTheme.typography.labelMedium,color=Muted)
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Check,null,Modifier.size(16.dp),tint=Green)
                            Text("Accepted",color=Green,style=MaterialTheme.typography.bodyMedium)
                        }
                    }
                    LabelValue("Decision",when(app.status) {
                        "Pending" -> "Waiting for review"
                        else -> app.status+(app.decidedAt?.let {" · "+shortDate(it)} ?: "")
                    },Modifier.weight(1f))
                }
                Text("Why they want to sell",style=MaterialTheme.typography.labelMedium,color=Muted)
                Inset { Text(app.reason,style=MaterialTheme.typography.bodyLarge) }
                if(app.rejection.isNotBlank()) Inset {
                    Text("Rejection reason",style=MaterialTheme.typography.labelMedium,color=Red); Text(app.rejection)
                }
                Text("Marketplace rules agreed · version "+app.agreementVersion,style=MaterialTheme.typography.labelSmall,color=Muted)
                app.reviewer?.let {Text("Reviewed by "+w.person(it)?.name.orEmpty(),style=MaterialTheme.typography.labelSmall,color=Muted)}
                if(!active) Info("Reactivate the applicant before approving or rejecting.")
                if(app.status=="Pending") Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    ConfirmAction("Approve seller",app.name+" will be able to create listings without per-product approval.",enabled=active,
                        primary=true,icon=Icons.Outlined.Check,modifier=Modifier.weight(1.5f)) {_,close->
                        vm.action("Seller approved",close) {reviewApplication(it,app.id,true)}
                    }
                    ConfirmAction("Reject","The applicant will see this reason and may reapply.",true,active,danger=true,modifier=Modifier.weight(1f)) {reason,close->
                        vm.action("Application rejected",close) {reviewApplication(it,app.id,false,reason)}
                    }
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
        if(p==null) {
            Heading("Food listings","Everything posted by campus sellers")
            SearchBox(query,{query=it},"Search product, seller or shop")
            Choices("Category",listOf("All")+categories,category){category=it}
            Choices("Listing",listOf("All","Active","Removed"),lifecycle){lifecycle=it}
            Choices("Moderation",listOf("All","Visible","Hidden"),moderation){moderation=it}
            val list=w.products.filter {p->
                (category=="All" || p.category==category) && (lifecycle=="All" || p.removed==(lifecycle=="Removed")) &&
                    (moderation=="All" || p.hidden==(moderation=="Hidden")) &&
                    listOf(p.name,w.person(p.ownerId)?.name.orEmpty(),w.shop(p.ownerId)).any {it.contains(query.trim(),true)}
            }
            if(list.isEmpty()) Empty("No matching listings")
            else RowsCard(list.size.toString()+" of "+w.products.size+" listings") {
                list.forEach {product->
                    ListRow(product.name,w.shop(product.ownerId)+" · "+peso(product.price)+" · "+product.availableStock+" left",{selected=product.id},
                        leading={FoodTile(product.category,product.image,Modifier.size(40.dp),iconSize=20.dp,corner=10.dp)}) {
                        Status(if(product.hidden) "Hidden" else if(product.removed) "Removed" else "Active")
                    }
                }
            }
        } else {
            Heading(p.name,w.shop(p.ownerId)+" · "+w.person(p.ownerId)?.name.orEmpty())
            FoodImage(p.image,category=p.category)
            Panel {
                Row {
                    Text(p.category,Modifier.weight(1f),style=MaterialTheme.typography.labelLarge,color=Muted)
                    Text(peso(p.price),style=MaterialTheme.typography.titleLarge)
                }
                if(p.description.isNotBlank()) Text(p.description)
                Row {
                    LabelValue("Available",p.availableStock.toString(),Modifier.weight(1f))
                    LabelValue("Reserved",p.reservedStock.toString(),Modifier.weight(1f))
                }
                LabelValue("Pickup",p.pickup)
                if(p.instructions.isNotBlank()) Text(p.instructions,style=MaterialTheme.typography.bodySmall,color=Muted)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) { ListingStates(p,w) }
                p.moderatedAt?.let {Text("Last moderation "+date(it),style=MaterialTheme.typography.labelSmall,color=Muted)}
                Text("Administrators cannot edit product content or inventory.",style=MaterialTheme.typography.labelSmall,color=Muted)
            }
            ConfirmAction(if(p.hidden) "Restore visibility" else "Hide listing",
                p.name+". Existing orders and independent listing restrictions remain unchanged.",reasonRequired=!p.hidden,danger=!p.hidden) {reason,close->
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
        SearchBox(target,{target=it},"Target type or ID")
        OutlinedTextField(day,{day=it},placeholder={Text("Date (YYYY-MM-DD, optional)",color=Muted)},singleLine=true,
            leadingIcon={Icon(Icons.Outlined.CalendarToday,null,Modifier.size(18.dp),tint=Muted)},
            shape=RoundedCornerShape(12.dp),colors=campusFieldColors(),modifier=Modifier.fillMaxWidth())
        val parsed=runCatching {java.time.LocalDate.parse(day.trim())}.getOrNull()
        if(day.isNotBlank() && parsed==null) Text("Enter a date as YYYY-MM-DD.",color=Red)
        val logs=w.logs.filter {l->
            (action=="All" || l.action==action) && (l.targetType+" "+l.targetId).contains(target.trim(),true) &&
                (day.isBlank() || java.time.Instant.ofEpochMilli(l.at).atZone(java.time.ZoneId.systemDefault()).toLocalDate()==parsed)
        }
        if(logs.isEmpty()) Empty("No matching activity")
        else Panel(padding=14.dp) {
            logs.forEachIndexed {i,l->
                Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Tag(l.action)
                        Text(l.targetType,style=MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.weight(1f))
                        Text(shortDate(l.at)+", "+time(l.at),style=MaterialTheme.typography.labelSmall,color=Muted)
                    }
                    Text(l.targetId+" · by "+w.person(l.actorId)?.name.orEmpty(),style=MaterialTheme.typography.bodySmall,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
                    if(l.reason.isNotBlank()) Text(l.reason,style=MaterialTheme.typography.bodySmall)
                }
                if(i<logs.lastIndex) HorizontalDivider(color=Line)
            }
        }
    }
}

@Composable
fun AdminSettings(vm: CampusViewModel,w: World) {
    Screen {
        Heading("Settings","Your administrator profile and password")
        Panel("Administrator") {
            LabelValue("Login email",w.me?.email.orEmpty())
            Form(listOf(Input("Display name",w.me?.name.orEmpty())),"Save display name") {v->vm.action {profile(it,v[0],"")}}
        }
        Panel("School") {
            LabelValue("Campus",SchoolConfig.NAME)
            LabelValue("Student email","@"+SchoolConfig.STUDENT_EMAIL_DOMAIN)
        }
        PasswordForm(vm)
        Info("There is no built-in password recovery or backup. Clearing app data or uninstalling loses all local records.",Icons.Outlined.Lock)
        Secondary("Logout",icon=Icons.AutoMirrored.Outlined.Logout,onClick=vm::logout)
    }
}
