package com.campusbites.app.orders

import com.campusbites.app.ui.*

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusbites.app.data.*
import com.campusbites.app.domain.*

@Composable
fun OrderCard(w: World,o: FoodOrder,open: ()->Unit) {
    Panel(o.title,open) {
        Text("Order "+o.id.take(8)+" · "+o.quantity+" unit(s)")
        Status(o.status)
        Text(o.shop+" · "+money(o.total))
        Text(date(o.placedAt))
        if(w.person(o.buyerId)?.active==false || w.person(o.sellerId)?.active==false) Text("A participant is suspended",color=Red)
    }
}
@Composable
fun OrdersList(w: World,mode: String,go: (String)->Unit,initialFilter: String? = null) {
    var tab by rememberSaveable {mutableStateOf("Purchases")}
    var filter by rememberSaveable {mutableStateOf(initialFilter ?: if(mode=="history") "Completed" else if(mode=="admin") "All" else "Open")}
    var query by rememberSaveable {mutableStateOf("")}
    val me=w.me ?: return
    val orders=w.orders.filter {o->
        (mode=="admin" || if(mode=="history" && tab=="Sales") o.sellerId==me.id else o.buyerId==me.id) &&
            (filter=="All" || if(filter=="Open") o.status !in terminalStatuses else o.status==filter) &&
            listOf(o.id,o.title,w.person(o.buyerId)?.name.orEmpty(),o.sellerName,w.person(o.sellerId)?.name.orEmpty()).any {it.contains(query.trim(),true)}
    }
    Screen {
        Heading(if(mode=="history") "Order history" else if(mode=="admin") "All campus orders" else "My orders")
        if(mode=="history") Choices("View",listOf("Purchases","Sales"),tab){tab=it}
        else if(mode!="admin") Secondary("Open history") {go("history")}
        OutlinedTextField(query,{query=it},label={Text("Search orders")},singleLine=true,modifier=Modifier.fillMaxWidth())
        Choices("Status",listOf("Open","All")+orderStatuses,filter){filter=it}
        if(orders.isEmpty()) Empty("No orders match","Orders appear after a buyer places one.")
        orders.forEach {o->OrderCard(w,o){go("order/"+o.id)}}
    }
}
@Composable
fun OrderDetails(vm: CampusViewModel,w: World,id: String) {
    val o=w.orders.firstOrNull {it.id==id}
    if(o==null) {Screen {Empty("Order not found")};return}
    val me=w.me ?: return
    val buyer=me.id==o.buyerId
    val seller=me.id==o.sellerId
    Screen {
        Heading(o.title,"Order "+o.id)
        Status(o.status)
        FoodImage(o.image)
        Panel("Purchase snapshot") {
            Text(o.shop+" · "+o.sellerName)
            Text("Buyer: "+w.person(o.buyerId)?.name.orEmpty())
            Text(o.quantity.toString()+" × "+money(o.unitPrice))
            Text("Total · "+money(o.total),style=MaterialTheme.typography.titleLarge)
            Text("Cash on pickup")
            Text("Placed "+date(o.placedAt))
        }
        Panel("Pickup snapshot") {Text(o.pickup);if(o.instructions.isNotBlank()) Text(o.instructions)}
        if(o.rejection.isNotBlank()) Panel("Seller rejection reason") {Text(o.rejection)}
        if(w.person(o.buyerId)?.active==false || w.person(o.sellerId)?.active==false)
            Info("A participant is suspended. Orders and reservations remain stored. Seller suspension can block fulfillment indefinitely; there is no automatic expiry or administrator override. An active buyer can still cancel a Pending order.")
        if(buyer && o.status=="Pending") ConfirmAction("Cancel order","Cancel "+o.title+"? Reserved units will return to the listing.") {_,close->
            vm.action("Order cancelled",close) {transition(it,o.id,o.status,"Cancelled")}
        }
        if(seller && o.status !in terminalStatuses) {
            val next=when(o.status) {"Pending"->"Accepted";"Accepted"->"Preparing";"Preparing"->"Ready for Pickup";"Ready for Pickup"->"Completed";else->null}
            if(next!=null) ConfirmAction(
                when(next) {"Accepted"->"Accept order";"Preparing"->"Start preparing";"Ready for Pickup"->"Mark ready for pickup";else->"Complete order"},
                if(next=="Completed") "Confirm that you received the cash payment and handed over the food. This completes the order."
                else "Move this order from "+o.status+" to "+next+"?") {_,close->
                vm.action("Order updated",close) {transition(it,o.id,o.status,next,cashConfirmed=next=="Completed")}
            }
            if(o.status=="Pending") ConfirmAction("Reject order","Reject "+o.title+"? Stock will be released. The buyer will see your reason.",true) {reason,close->
                vm.action("Order rejected",close) {transition(it,o.id,o.status,"Rejected",reason)}
            }
        }
        if(me.role=="Admin") Info("Administrator monitoring is read only.")
        Panel("Status timeline") {
            w.events.filter {it.orderId==id}.forEach {e->
                Text(e.status+" · "+date(e.at))
                Text("By "+w.person(e.actorId)?.name.orEmpty(),style=MaterialTheme.typography.bodySmall)
                if(e.reason.isNotBlank()) Text(e.reason)
                HorizontalDivider()
            }
        }
    }
}
