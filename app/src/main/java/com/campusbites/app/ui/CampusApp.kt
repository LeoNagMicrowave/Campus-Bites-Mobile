package com.campusbites.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.campusbites.app.admin.*
import com.campusbites.app.auth.AuthScreen
import com.campusbites.app.domain.*
import com.campusbites.app.marketplace.*
import com.campusbites.app.messaging.*
import com.campusbites.app.orders.*
import com.campusbites.app.profile.ProfileScreen
import com.campusbites.app.seller.*
import kotlinx.coroutines.launch

private data class Tab(val route: String,val label: String,val icon: ImageVector)
private val studentTabs=listOf(
    Tab("home","Browse",Icons.Outlined.Home),
    Tab("orders","Orders",Icons.Outlined.Description),
    Tab("sell","Sell",Icons.Outlined.LocalOffer),
    Tab("history","History",Icons.Outlined.Schedule),
    Tab("messages","Messages",Icons.AutoMirrored.Outlined.Chat),
    Tab("profile","Profile",Icons.Outlined.Person))
private val adminTabs=listOf(
    Tab("dashboard","Dashboard",Icons.Outlined.GridView),
    Tab("students","Students",Icons.Outlined.People),
    Tab("applications","Seller Applications",Icons.Outlined.AssignmentTurnedIn),
    Tab("listings","Food Listings",Icons.Outlined.LocalOffer),
    Tab("adminOrders","Orders",Icons.Outlined.ReceiptLong),
    Tab("logs","Activity Logs",Icons.Outlined.MonitorHeart),
    Tab("settings","Settings",Icons.Outlined.Tune))

@Composable
fun CampusApp(vm: CampusViewModel) {
    val world by vm.world.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalBusy provides busy,LocalNotice provides notice) {
        if(!world.ready) {
            Scaffold(containerColor=Cream) { p->
                Column(Modifier.padding(p).fillMaxSize().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterVertically)) {
                    BearLogo(64.dp); CircularProgressIndicator(color=Ink,trackColor=Soft); Text("Opening Campus Bites…",color=Muted)
                    notice?.let { Text(it); Secondary("Retry",onClick=vm::retry) }
                }
            }
            return@CompositionLocalProvider
        }
        key(session?.generation ?: "signed-out") {
            val me=world.me
            if(me==null) {
                Scaffold(containerColor=Cream) { p->
                    Column(Modifier.padding(p).consumeWindowInsets(p).imePadding()) {
                        Notice(notice,vm)
                        AuthScreen(vm,world.settings==null)
                    }
                }
            } else if(!me.active) {
                Scaffold(containerColor=Cream,topBar={ TopBar(me,{},null) }) { p->Column(Modifier.padding(p)) {
                    Screen {
                        Heading("Account suspended",me.name)
                        Panel("Reason",trailing={Status("Suspended")}) { Text(me.reason) }
                        Info("Your data and existing orders are preserved. The administrator must reactivate this account before you can continue.")
                        Action("Logout",onClick=vm::logout)
                    }
                } }
            } else {
                val nav=rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val route=entry?.destination?.route.orEmpty()
                val admin=me.role=="Admin"
                val start=if(admin) "dashboard" else "home"
                val top=route in studentTabs.map {it.route}+adminTabs.map {it.route}
                var requestBack by remember { mutableStateOf<(() -> Unit)?>(null) }
                val registerBack=remember { { callback: (() -> Unit)? -> requestBack=callback } }
                val drawer=rememberDrawerState(DrawerValue.Closed)
                val scope=rememberCoroutineScope()
                fun go(target: String) {
                    if(route==target) return
                    nav.navigate(target) {
                        if(!admin && target in studentTabs.map {it.route}) {
                            popUpTo(start) {saveState=true}
                            restoreState=true
                        }
                        if(admin && target.substringBefore("/") in adminTabs.map {it.route}) popUpTo("dashboard")
                        launchSingleTop=true
                    }
                }
                val readyOrders=world.orders.count {it.buyerId==me.id && it.status=="Ready for Pickup"}+
                    world.orders.count {it.sellerId==me.id && it.status=="Pending"}
                val bellCount=if(admin) world.applications.count {it.status=="Pending"} else readyOrders
                val awaitingReply=world.conversations.any {c->world.messages.lastOrNull {it.conversationId==c.id}?.let {it.senderId!=me.id}==true}
                val back: (()->Unit)?=when {
                    admin && route!="dashboard" -> {{
                        val b=requestBack
                        if(b!=null) b() else if(route=="order/{id}") nav.popBackStack() else go("dashboard")
                    }}
                    !admin && !top -> {{ requestBack?.invoke() ?: nav.popBackStack() }}
                    else -> null
                }
                ModalNavigationDrawer(drawerState=drawer,gesturesEnabled=admin,drawerContent={
                    if(admin) ModalDrawerSheet(drawerContainerColor=Sidebar,drawerContentColor=Ink,drawerShape=RoundedCornerShape(topEnd=20.dp,bottomEnd=20.dp)) {
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical=12.dp)) {
                            Box(Modifier.padding(horizontal=24.dp,vertical=16.dp)) { Brand("Administrator") }
                            adminTabs.forEach { t->
                                NavigationDrawerItem(label={Text(t.label)},icon={Icon(t.icon,null,Modifier.size(20.dp))},
                                    selected=route.substringBefore("/")==t.route,onClick={go(t.route);scope.launch {drawer.close()}},
                                    colors=drawerColors(),shape=RoundedCornerShape(12.dp),modifier=Modifier.padding(horizontal=12.dp,vertical=2.dp))
                            }
                            HorizontalDivider(Modifier.padding(horizontal=24.dp,vertical=12.dp),color=Line)
                            NavigationDrawerItem(label={Text("Logout")},icon={Icon(Icons.AutoMirrored.Outlined.Logout,null,Modifier.size(20.dp))},
                                selected=false,onClick=vm::logout,colors=drawerColors(),shape=RoundedCornerShape(12.dp),modifier=Modifier.padding(horizontal=12.dp))
                        }
                    }
                }) {
                    Scaffold(containerColor=Cream,topBar={
                        TopBar(me,onBell={ go(if(admin) "applications" else "orders") },back=back,bellCount=bellCount,
                            menu=if(admin) ({ scope.launch {drawer.open()} }) else null)
                    },bottomBar={
                        if(!admin && top) BottomTabs(route,awaitingReply,::go)
                    }) { p->
                        Column(Modifier.fillMaxSize().padding(p).consumeWindowInsets(p).imePadding()) {
                            Notice(notice,vm)
                            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth(),color=Ink,trackColor=Soft)
                            CompositionLocalProvider(LocalBackInterceptor provides registerBack) {
                                NavHost(nav,startDestination=start,modifier=Modifier.weight(1f)) {
                                    composable("home") { Marketplace(world) { go("product/"+it) } }
                                    composable("product/{id}") { ProductDetails(vm,world,it.arguments?.getString("id").orEmpty(),::go) }
                                    composable("orders") { OrdersList(world,"buyer",::go) }
                                    composable("history") { HistoryScreen(world,::go) }
                                    composable("order/{id}") { OrderDetails(vm,world,it.arguments?.getString("id").orEmpty(),::go) }
                                    composable("sell") { SellerScreen(vm,world,::go) }
                                    composable("edit/{id}") { ListingEditor(vm,world,it.arguments?.getString("id").orEmpty()) {nav.popBackStack()} }
                                    composable("messages") { ConversationsScreen(world,::go) }
                                    composable("chat/{id}") { ChatScreen(vm,world,it.arguments?.getString("id").orEmpty()) }
                                    composable("profile") { ProfileScreen(vm,world,::go) }
                                    composable("dashboard") { AdminDashboard(world,::go) }
                                    composable("students") { AdminStudents(vm,world) }
                                    composable("applications") { AdminApplications(vm,world,"Pending") }
                                    composable("applications/{status}") { AdminApplications(vm,world,it.arguments?.getString("status") ?: "Pending") }
                                    composable("listings") { AdminListings(vm,world) }
                                    composable("adminOrders") { OrdersList(world,"admin",::go) }
                                    composable("adminOrders/{status}") { OrdersList(world,"admin",::go,it.arguments?.getString("status")) }
                                    composable("logs") { AdminLogs(world) }
                                    composable("settings") { AdminSettings(vm,world) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Bear (or back arrow) on the left; "Name · Role" and the bell on the right. */
@Composable
private fun TopBar(me: Person,onBell: ()->Unit,back: (()->Unit)?,bellCount: Int=0,menu: (()->Unit)?=null) {
    Row(Modifier.fillMaxWidth().background(Cream).statusBarsPadding().padding(start=12.dp,end=20.dp,top=8.dp,bottom=8.dp),
        verticalAlignment=Alignment.CenterVertically) {
        if(menu!=null) IconButton(menu) { Icon(Icons.Outlined.Menu,"Open navigation",tint=Ink) }
        if(back!=null) IconButton(back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack,"Back",tint=Ink) }
        else Box(Modifier.padding(start=if(menu==null) 8.dp else 0.dp)) { BearLogo(40.dp) }
        Spacer(Modifier.weight(1f))
        val first=me.name.trim().substringBefore(' ')
        Text(if(me.role=="Admin") "Campus · Administrator" else "$first · Student",
            style=MaterialTheme.typography.bodyMedium,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis,
            modifier=Modifier.padding(horizontal=12.dp))
        SquareIconButton(Icons.Outlined.NotificationsNone,"Notifications",bellCount,onBell)
    }
}

/** Mobile version of the desktop sidebar: selected item sits on a white rounded square. */
@Composable
private fun BottomTabs(route: String,unread: Boolean,go: (String)->Unit) {
    Row(Modifier.fillMaxWidth().background(Sidebar).drawTopLine().navigationBarsPadding().padding(horizontal=6.dp,vertical=6.dp),
        horizontalArrangement=Arrangement.SpaceEvenly) {
        studentTabs.forEach { t->
            val selected=route==t.route
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).selectable(selected,role=Role.Tab) {go(t.route)}.padding(vertical=4.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Box {
                    Surface(Modifier.size(width=46.dp,height=34.dp),color=if(selected) Color.White else Color.Transparent,
                        shape=RoundedCornerShape(11.dp),border=if(selected) BorderStroke(1.dp,Line) else null) {
                        Box(contentAlignment=Alignment.Center) { Icon(t.icon,null,Modifier.size(20.dp),tint=if(selected) Ink else Muted) }
                    }
                    if(t.route=="messages" && unread) Box(Modifier.align(Alignment.TopEnd).padding(top=5.dp,end=9.dp).size(7.dp).clip(CircleShape).background(Yellow))
                }
                Text(t.label,fontSize=11.sp,color=if(selected) Ink else Muted,fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
            }
        }
    }
}

@Composable
fun Notice(notice: String?,vm: CampusViewModel) {
    if(notice!=null) Surface(Modifier.padding(horizontal=16.dp,vertical=6.dp),color=Ink,contentColor=Color.White,shape=RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start=16.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(notice,Modifier.weight(1f).padding(vertical=12.dp),style=MaterialTheme.typography.bodyMedium)
            TextButton(vm::clearNotice) {Text("Dismiss",color=Yellow)}
        }
    }
}

@Composable
private fun drawerColors()=NavigationDrawerItemDefaults.colors(selectedContainerColor=Color.White,unselectedContainerColor=Sidebar,
    selectedTextColor=Ink,unselectedTextColor=Ink,selectedIconColor=Ink,unselectedIconColor=Muted)

/** A hairline across the top of the bottom tabs. */
private fun Modifier.drawTopLine()=this.then(Modifier.drawBehind {
    drawLine(Line,Offset(0f,0f),Offset(size.width,0f),strokeWidth=1.dp.toPx())
})
