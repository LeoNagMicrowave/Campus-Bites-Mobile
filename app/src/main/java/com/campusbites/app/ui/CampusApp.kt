package com.campusbites.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.campusbites.app.auth.AuthScreen
import com.campusbites.app.profile.ProfileScreen
import com.campusbites.app.marketplace.*
import com.campusbites.app.seller.*
import com.campusbites.app.orders.*
import com.campusbites.app.messaging.*
import com.campusbites.app.admin.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusApp(vm: CampusViewModel) {
    val world by vm.world.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalBusy provides busy,LocalNotice provides notice) {
        if(!world.ready) {
            Scaffold { p-> Column(Modifier.padding(p).padding(24.dp)) { CircularProgressIndicator(); Text("Opening Campus Bites…"); notice?.let { Text(it); Secondary("Retry",onClick=vm::retry) } } }
            return@CompositionLocalProvider
        }
        key(session?.generation ?: "signed-out") {
            val me=world.me
            if(me==null) {
                Scaffold(topBar={ TopAppBar(title={Text("Campus Bites")}) }) { p->
                    Column(Modifier.padding(p).consumeWindowInsets(p).imePadding()) {
                        Notice(notice,vm)
                        AuthScreen(vm,world.settings==null)
                    }
                }
            } else if(!me.active) {
                Scaffold(topBar={TopAppBar(title={Text("Account restricted")})}) { p->Column(Modifier.padding(p)) {
                    Screen {
                        Heading("Account suspended",me.name)
                        Status("Suspended")
                        Panel("Reason") { Text(me.reason) }
                        Info("Your data and existing orders are preserved. The administrator must reactivate this account before you can continue.")
                        Action("Logout",onClick=vm::logout)
                    }
                } }
            } else {
                val nav=rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val route=entry?.destination?.route.orEmpty()
                val admin=me.role=="Admin"
                val wide=with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() >= 840.dp }
                val start=if(admin) "dashboard" else "home"
                val top=route in listOf("home","orders","sell","messages","profile","dashboard","students","applications","listings","adminOrders","logs","settings")
                var requestBack by remember { mutableStateOf<(() -> Unit)?>(null) }
                val registerBack=remember { { callback: (() -> Unit)? -> requestBack=callback } }
                val drawer=rememberDrawerState(DrawerValue.Closed)
                val scope=rememberCoroutineScope()
                fun go(target: String) {
                    if(route==target) return
                    nav.navigate(target) {
                        if(!admin && target in listOf("home","orders","sell","messages","profile")) {
                            popUpTo(start) {saveState=true}
                            restoreState=true
                        }
                        if(admin && (target=="dashboard" || target.substringBefore("/") in
                            listOf("students","applications","listings","adminOrders","logs","settings"))) {
                            popUpTo("dashboard")
                        }
                        launchSingleTop=true
                    }
                }
                ModalNavigationDrawer(drawerState=drawer,gesturesEnabled=admin,drawerContent={
                    if(admin) ModalDrawerSheet {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("Campus Bites · Admin",Modifier.padding(24.dp),style=MaterialTheme.typography.titleLarge)
                        listOf("dashboard" to "Dashboard","students" to "Students","applications" to "Seller Applications","listings" to "Food Listings","adminOrders" to "Orders","logs" to "Activity Logs","settings" to "Settings").forEach { (target,label)->
                            NavigationDrawerItem(label={Text(label)},selected=route.substringBefore("/")==target,onClick={go(target);scope.launch {drawer.close()}},modifier=Modifier.padding(horizontal=12.dp))
                        }
                        NavigationDrawerItem(label={Text("Logout")},selected=false,onClick=vm::logout,modifier=Modifier.padding(12.dp))
                        }
                    }
                }) {
                    Scaffold(topBar={
                        TopAppBar(title={ Text(if(admin) "Campus Bites · Admin" else "Campus Bites") },
                            navigationIcon={
                                if(admin && route!="dashboard") IconButton({
                                    val back=requestBack
                                    if(back!=null) back()
                                    else if(route=="order/{id}") nav.popBackStack()
                                    else go("dashboard")
                                }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack,"Back") }
                                else if(!top) IconButton({ requestBack?.invoke() ?: nav.popBackStack() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack,"Back") }
                                else if(admin) IconButton({scope.launch {drawer.open()}}) {Icon(Icons.Outlined.Menu,"Open navigation")}
                            },
                            actions={
                                if(admin && route!="dashboard") IconButton({scope.launch {drawer.open()}}) {
                                    Icon(Icons.Outlined.Menu,"Open navigation")
                                }
                            })
                    },bottomBar={
                        if(!admin && top && !wide) NavigationBar(containerColor=MaterialTheme.colorScheme.surface) {
                            val labels=listOf("Home","Orders","Sell Food","Messages","Profile")
                            val routes=listOf("home","orders","sell","messages","profile")
                            val icons=listOf(Icons.Outlined.Home,Icons.AutoMirrored.Outlined.ReceiptLong,Icons.Outlined.Storefront,Icons.AutoMirrored.Outlined.Chat,Icons.Outlined.Person)
                            routes.forEachIndexed { i,target->
                                NavigationBarItem(selected=route==target,onClick={go(target)},icon={Icon(icons[i],null)},label={Text(labels[i])})
                            }
                        }
                    }) { p->
                        Row(Modifier.fillMaxSize().padding(p).consumeWindowInsets(p).imePadding()) {
                            if(wide && !admin && top) NavigationRail {
                                val labels=listOf("Home","Orders","Sell Food","Messages","Profile")
                                val routes=listOf("home","orders","sell","messages","profile")
                                val icons=listOf(Icons.Outlined.Home,Icons.AutoMirrored.Outlined.ReceiptLong,Icons.Outlined.Storefront,Icons.AutoMirrored.Outlined.Chat,Icons.Outlined.Person)
                                routes.forEachIndexed { i,target->
                                    NavigationRailItem(selected=route==target,onClick={go(target)},icon={Icon(icons[i],null)},label={Text(labels[i])})
                                }
                            }
                            Column(Modifier.weight(1f)) {
                            Notice(notice,vm)
                            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                            CompositionLocalProvider(LocalBackInterceptor provides registerBack) {
                            NavHost(nav,startDestination=start,modifier=Modifier.weight(1f)) {
                                composable("home") { Marketplace(world) { go("product/"+it) } }
                                composable("product/{id}") { ProductDetails(vm,world,it.arguments?.getString("id").orEmpty(),::go) }
                                composable("orders") { OrdersList(world,"buyer",::go) }
                                composable("history") { OrdersList(world,"history",::go) }
                                composable("order/{id}") { OrderDetails(vm,world,it.arguments?.getString("id").orEmpty()) }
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
}
@Composable
fun Notice(notice: String?,vm: CampusViewModel) {
    if(notice!=null) Surface(color=MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(start=16.dp),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(notice,Modifier.weight(1f).padding(vertical=12.dp))
            TextButton(vm::clearNotice) {Text("Dismiss",color=Ink)}
        }
    }
}
