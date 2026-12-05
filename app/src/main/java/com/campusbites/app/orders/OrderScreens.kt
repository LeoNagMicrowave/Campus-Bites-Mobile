package com.campusbites.app.orders

import com.campusbites.app.ui.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusbites.app.data.*
import com.campusbites.app.domain.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun World.category(o: FoodOrder)=products.firstOrNull {it.id==o.productId}?.category

/** One order line: tile, "Item × qty", who/where, status tag and price. */
@Composable
fun OrderRow(w: World,o: FoodOrder,selected: Boolean=false,leading: String?=null,subtitle: String?=null,open: ()->Unit) {
    val me=w.me
    val other=if(me?.id==o.sellerId) "for "+w.person(o.buyerId)?.name.orEmpty() else shortName(o.sellerName)
    val struck=o.status=="Cancelled" || o.status=="Rejected"
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if(selected) Sidebar else androidx.compose.ui.graphics.Color.Transparent)
        .clickable(role=Role.Button,onClick=open).padding(horizontal=8.dp,vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if(leading!=null) Text(leading,Modifier.width(44.dp),style=MaterialTheme.typography.bodySmall,color=Muted)
        FoodTile(w.category(o),o.image,Modifier.size(44.dp),iconSize=22.dp,corner=10.dp)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(o.title+" × "+o.quantity,style=MaterialTheme.typography.titleSmall.copy(fontSize=15.sp),maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(subtitle ?: (other+" · "+o.pickup+" · "+time(o.placedAt)),style=MaterialTheme.typography.bodySmall,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
            Status(o.status)
        }
        Text(peso(o.total),style=MaterialTheme.typography.titleMedium.copy(fontSize=16.sp,
            textDecoration=if(struck) TextDecoration.LineThrough else null),color=if(struck) Muted else Ink)
    }
}

/** Kept for the seller dashboard: a single order inside its own card. */
@Composable
fun OrderCard(w: World,o: FoodOrder,open: ()->Unit) {
    Panel(padding=8.dp) {
        OrderRow(w,o,open=open)
        if(w.person(o.buyerId)?.active==false || w.person(o.sellerId)?.active==false)
            Text("A participant is suspended",Modifier.padding(horizontal=8.dp),color=Red,style=MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun OrdersList(w: World,mode: String,go: (String)->Unit,initialFilter: String?=null) {
    val me=w.me ?: return
    if(mode=="history") { HistoryScreen(w,go); return }
    if(mode=="admin") { AdminOrders(w,go,initialFilter); return }
    var filter by rememberSaveable {mutableStateOf("All")}
    var sort by rememberSaveable {mutableStateOf("Newest")}
    val mine=w.orders.filter {it.buyerId==me.id && it.status !in terminalStatuses}
    val ready=mine.filter {it.status=="Ready for Pickup"}
    val reserved=mine-ready.toSet()
    val shown=when(filter) {"Reserved"->reserved;"Ready"->ready;else->mine}
        .let {if(sort=="Oldest") it.sortedBy {o->o.placedAt} else it.sortedByDescending {o->o.placedAt}}
    Screen {
        Heading("My orders","Food you reserved, and where and when to pick it up")
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Pill("All",filter=="All",mine.size) {filter="All"}
            Pill("Reserved",filter=="Reserved",reserved.size) {filter="Reserved"}
            Pill("Ready",filter=="Ready",ready.size) {filter="Ready"}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
            MenuPill("Sort",sort,listOf("Newest","Oldest")) {sort=it}
        }
        if(shown.isEmpty()) {
            Empty(if(mine.isEmpty()) "No open orders" else "Nothing here","Reserve food from Browse. Past orders are in History.")
            Secondary("Browse food") {go("home")}
        } else Panel(padding=8.dp) {
            Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                shown.forEach {o-> OrderRow(w,o,subtitle=shortName(o.sellerName)+" · "+o.pickup+" · "+time(o.placedAt)) {go("order/"+o.id)} }
            }
        }
        if(ready.isNotEmpty()) Info(ready.size.toString()+(if(ready.size==1) " order is" else " orders are")+" ready. Bring exact cash if you can.",Icons.Outlined.CheckCircle)
    }
}

@Composable
private fun AdminOrders(w: World,go: (String)->Unit,initialFilter: String?) {
    var filter by rememberSaveable {mutableStateOf(initialFilter ?: "All")}
    var query by rememberSaveable {mutableStateOf("")}
    val orders=w.orders.filter {o->
        (filter=="All" || if(filter=="Open") o.status !in terminalStatuses else o.status==filter) &&
            listOf(o.id,o.title,w.person(o.buyerId)?.name.orEmpty(),o.sellerName).any {it.contains(query.trim(),true)}
    }
    Screen {
        Heading("All campus orders","Read-only view of every order")
        SearchBox(query,{query=it},"Search orders, buyers or sellers")
        Choices("",listOf("All","Open")+orderStatuses,filter,
            counts=(orderStatuses.associateWith {s->w.orders.count {it.status==s}}+mapOf("All" to w.orders.size,"Open" to w.orders.count {it.status !in terminalStatuses}))) {filter=it}
        if(orders.isEmpty()) Empty("No orders match","Orders appear after a buyer places one.")
        else Panel(padding=8.dp) {
            orders.forEach {o-> OrderRow(w,o,subtitle=w.person(o.buyerId)?.name.orEmpty()+" from "+shortName(o.sellerName)+" · "+shortDate(o.placedAt)) {go("order/"+o.id)} }
        }
    }
}

@Composable
fun HistoryScreen(w: World,go: (String)->Unit) {
    val me=w.me ?: return
    var tab by rememberSaveable {mutableStateOf("Purchases")}
    var status by rememberSaveable {mutableStateOf("All statuses")}
    val purchases=w.orders.filter {it.buyerId==me.id}
    val sales=w.orders.filter {it.sellerId==me.id}
    val source=if(tab=="Sales") sales else purchases
    val statuses=listOf("All statuses")+orderStatuses.map(::statusLabel)
    val list=source.filter {status=="All statuses" || statusLabel(it.status)==status}.sortedByDescending {it.placedAt}
    val month=DateTimeFormatter.ofPattern("MMMM yyyy")
    Screen {
        Heading("History","Every purchase and sale, including cancelled orders")
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Pill("Purchases",tab=="Purchases",purchases.size) {tab="Purchases"}
            Pill("Sales",tab=="Sales",sales.size) {tab="Sales"}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) { MenuPill("Status",status,statuses) {status=it} }
        if(list.isEmpty()) Empty(if(tab=="Sales") "No sales yet" else "No purchases yet",
            if(tab=="Sales") "Orders from your buyers will be listed here." else "Food you reserve will be listed here, including cancelled orders.")
        list.groupBy {Instant.ofEpochMilli(it.placedAt).atZone(ZoneId.systemDefault()).let {d->month.format(d)}}.forEach {(label,orders)->
            val done=orders.filter {it.status=="Completed"}
            val sum=done.fold(0L) {a,o->Math.addExact(a,o.total)}
            Panel(padding=8.dp) {
                Row(Modifier.fillMaxWidth().padding(start=10.dp,end=10.dp,top=10.dp),verticalAlignment=Alignment.Bottom) {
                    Text(label,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge.copy(fontSize=18.sp))
                    Text(peso(sum)+(if(tab=="Sales") " earned · " else " spent · ")+done.size+(if(tab=="Sales") " sold" else " picked up"),
                        style=MaterialTheme.typography.bodySmall,color=Muted)
                }
                HorizontalDivider(Modifier.padding(horizontal=10.dp),color=Line)
                orders.forEachIndexed {i,o->
                    OrderRow(w,o,leading=shortDate(o.placedAt),
                        subtitle=if(tab=="Sales") "for "+w.person(o.buyerId)?.name.orEmpty()+" · "+o.pickup else "from "+shortName(o.sellerName)+" · "+o.pickup) {go("order/"+o.id)}
                    if(i<orders.lastIndex) HorizontalDivider(Modifier.padding(horizontal=10.dp),color=Line)
                }
            }
        }
    }
}

@Composable
fun OrderDetails(vm: CampusViewModel,w: World,id: String,go: (String)->Unit={}) {
    val o=w.orders.firstOrNull {it.id==id}
    if(o==null) {Screen {Empty("Order not found")};return}
    val me=w.me ?: return
    val buyer=me.id==o.buyerId
    val seller=me.id==o.sellerId
    val sellerFirst=o.sellerName.trim().substringBefore(' ')
    Screen {
        Heading("Pickup slip",if(seller) "for "+w.person(o.buyerId)?.name.orEmpty() else "from "+shortName(o.sellerName))
        Ticket(amount=peso(o.total)) {
            Status(o.status)
            Text(o.title+" × "+o.quantity,style=MaterialTheme.typography.titleLarge.copy(fontSize=20.sp))
            IconLine(Icons.Outlined.Place,o.pickup)
            IconLine(Icons.Outlined.Schedule,"Ordered "+pickupWhen(o.placedAt))
            Text(o.shop,style=MaterialTheme.typography.bodySmall,color=Muted)
        }
        Text(when(o.status) {
            "Pending" -> if(buyer) "Waiting for $sellerFirst to accept. You can still cancel." else "New order. Accept it or reject it with a reason."
            "Accepted" -> "$sellerFirst accepted this order."
            "Preparing" -> "$sellerFirst is preparing your food."
            "Ready for Pickup" -> if(buyer) "$sellerFirst marked this as ready. Bring exact cash if you can." else "Waiting for the buyer to pick up and pay."
            "Completed" -> "Picked up and paid in cash."
            "Rejected" -> "$sellerFirst could not take this order."
            else -> "This order was cancelled."
        },style=MaterialTheme.typography.bodyMedium,color=Muted)
        if(o.instructions.isNotBlank()) Info(o.instructions,Icons.Outlined.Info)
        if(o.rejection.isNotBlank()) Panel("Reason from seller") {Text(o.rejection)}
        if(w.person(o.buyerId)?.active==false || w.person(o.sellerId)?.active==false)
            Info("A participant is suspended. Orders and reservations remain stored. Seller suspension can block fulfillment indefinitely; there is no automatic expiry or administrator override. An active buyer can still cancel a Pending order.")
        if(buyer) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            val canMessage=w.products.any {it.id==o.productId && w.orderable(it)} || w.conversations.any {c->setOf(c.first,c.second)==setOf(o.buyerId,o.sellerId)}
            Action("Message seller",canMessage,Modifier.weight(1f)) {
                val existing=w.conversations.firstOrNull {c->setOf(c.first,c.second)==setOf(o.buyerId,o.sellerId)}
                if(existing!=null) go("chat/"+existing.id)
                else { var c=""; vm.action("Conversation opened",{go("chat/"+c)}) {s->c=startConversation(s,o.productId)} }
            }
            if(o.status=="Pending") ConfirmAction("Cancel order","Cancel "+o.title+"? Reserved units will return to the listing.",danger=true,modifier=Modifier.weight(1f)) {_,close->
                vm.action("Order cancelled",close) {transition(it,o.id,o.status,"Cancelled")}
            }
        }
        if(seller && o.status !in terminalStatuses) {
            val next=when(o.status) {"Pending"->"Accepted";"Accepted"->"Preparing";"Preparing"->"Ready for Pickup";"Ready for Pickup"->"Completed";else->null}
            if(next!=null) ConfirmAction(
                when(next) {"Accepted"->"Accept order";"Preparing"->"Start preparing";"Ready for Pickup"->"Mark ready for pickup";else->"Complete order"},
                if(next=="Completed") "Confirm that you received the cash payment and handed over the food. This completes the order."
                else "Move this order from "+o.status+" to "+next+"?",primary=true) {_,close->
                vm.action("Order updated",close) {transition(it,o.id,o.status,next,cashConfirmed=next=="Completed")}
            }
            if(o.status=="Pending") ConfirmAction("Reject order","Reject "+o.title+"? Stock will be released. The buyer will see your reason.",true,danger=true) {reason,close->
                vm.action("Order rejected",close) {transition(it,o.id,o.status,"Rejected",reason)}
            }
        }
        if(me.role=="Admin") Info("Administrator monitoring is read only.")
        Panel("Timeline") {
            val events=w.events.filter {it.orderId==id}
            events.forEachIndexed {i,e->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.padding(top=5.dp).size(8.dp).clip(CircleShape).background(if(i==events.lastIndex) Ink else LineStrong))
                    Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Text(statusLabel(e.status),style=MaterialTheme.typography.titleSmall)
                        Text(date(e.at)+" · "+w.person(e.actorId)?.name.orEmpty(),style=MaterialTheme.typography.bodySmall,color=Muted)
                        if(e.reason.isNotBlank()) Text(e.reason,style=MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("Order "+o.id.take(8)+" · placed "+date(o.placedAt)+" · "+o.quantity+" × "+peso(o.unitPrice),style=MaterialTheme.typography.labelSmall,color=Muted)
        }
    }
}
