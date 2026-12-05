package com.campusbites.app.marketplace

import com.campusbites.app.ui.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusbites.app.data.*
import com.campusbites.app.domain.*

/** Listings a buyer can see: live ones first, then today's sold-out items. */
private fun World.browsable(p: Product)=!p.hidden && !p.removed && person(p.ownerId)?.active==true && sellers.any {it.userId==p.ownerId}

@Composable
fun Marketplace(w: World,open: (String)->Unit) {
    var query by rememberSaveable {mutableStateOf("")}
    var category by rememberSaveable {mutableStateOf("All")}
    val products=w.products.filter { p->
        w.browsable(p) && (category=="All" || p.category==category) &&
            listOf(p.name,p.description,w.person(p.ownerId)?.name.orEmpty(),w.shop(p.ownerId)).any {it.contains(query.trim(),ignoreCase=true)}
    }.sortedBy {if(it.availableStock>0) 0 else 1}
    val fontScale=LocalDensity.current.fontScale
    LazyVerticalGrid(columns=GridCells.Adaptive((158*fontScale.coerceAtLeast(1f)).dp),
        contentPadding=PaddingValues(start=20.dp,end=20.dp,top=4.dp,bottom=24.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        item(span={GridItemSpan(maxLineSpan)}) { Heading("Browse food","Fresh from classmates. Reserve now, pay cash at pickup") }
        item(span={GridItemSpan(maxLineSpan)}) { SearchBox(query,{query=it},"Search food or seller") }
        item(span={GridItemSpan(maxLineSpan)}) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                (listOf("All")+categories).forEach { Pill(it,category==it) {category=it} }
            }
        }
        item(span={GridItemSpan(maxLineSpan)}) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text(products.size.toString()+(if(products.size==1) " listing" else " listings")+" · campus pickup only",
                    Modifier.weight(1f),style=MaterialTheme.typography.bodySmall,color=Muted)
                IconLine(Icons.Outlined.Payments,"Cash on pickup")
            }
        }
        if(products.isEmpty()) item(span={GridItemSpan(maxLineSpan)}) {
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Empty(if(query.isBlank() && category=="All") "Something delicious is on the way" else "No matching food",
                    if(query.isBlank() && category=="All") "There are no listings yet. Check back for fresh food from campus sellers."
                    else "Try a different search or another category.")
                if(query.isNotBlank() || category!="All") Secondary("Clear filters") {query="";category="All"}
            }
        }
        items(products,key={it.id}) { p-> FoodCard(w,p) {open(p.id)} }
    }
}

@Composable
private fun StockBadge(stock: Long,modifier: Modifier=Modifier) {
    val (text,fill)=when {
        stock<=0 -> "Sold out" to Soft
        stock<=3 -> "Only $stock left" to Yellow
        else -> "$stock left" to Color.White
    }
    Surface(modifier,color=fill,contentColor=Ink,shape=RoundedCornerShape(6.dp)) {
        Text(text,Modifier.padding(horizontal=7.dp,vertical=2.dp),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Medium)
    }
}

@Composable
private fun FoodCard(w: World,p: Product,open: ()->Unit) {
    val seller=w.person(p.ownerId)?.name.orEmpty()
    val soldOut=p.availableStock<=0
    Surface(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(role=Role.Button,onClick=open),
        color=Color.White,shape=RoundedCornerShape(18.dp),border=BorderStroke(1.dp,Line)) {
        Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Box {
                FoodTile(p.category,p.image,Modifier.fillMaxWidth().aspectRatio(1.3f),iconSize=44.dp)
                StockBadge(p.availableStock,Modifier.padding(8.dp))
            }
            Row(Modifier.padding(horizontal=4.dp),verticalAlignment=Alignment.Top) {
                Text(p.name,Modifier.weight(1f),style=MaterialTheme.typography.titleSmall.copy(fontSize=15.sp),minLines=2,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(peso(p.price),Modifier.padding(start=6.dp),style=MaterialTheme.typography.titleMedium.copy(fontSize=16.sp))
            }
            Row(Modifier.padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Avatar(seller,20.dp)
                Text(shortName(seller)+" · "+p.pickup,style=MaterialTheme.typography.bodySmall,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            if(soldOut) Surface(Modifier.fillMaxWidth().heightIn(min=40.dp),color=Sidebar,contentColor=Muted,shape=RoundedCornerShape(10.dp),border=BorderStroke(1.dp,Line)) {
                Box(contentAlignment=Alignment.Center) { Text("Sold out today",style=MaterialTheme.typography.labelLarge) }
            }
            else OutlinedButton(open,Modifier.fillMaxWidth().heightIn(min=40.dp),shape=RoundedCornerShape(10.dp),
                border=BorderStroke(1.dp,LineStrong),colors=ButtonDefaults.outlinedButtonColors(contentColor=Ink),
                contentPadding=PaddingValues(vertical=8.dp)) { Text("Reserve",style=MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
fun ProductDetails(vm: CampusViewModel,w: World,id: String,go: (String)->Unit) {
    val p=w.products.firstOrNull {it.id==id}
    if(p==null) { Screen { Empty("Listing unavailable","It may have sold out or become unavailable."); Secondary("Refresh",onClick=vm::retry) }; return }
    var quantity by rememberSaveable(id) {mutableIntStateOf(1)}
    var review by remember {mutableStateOf<PurchaseReview?>(null)}
    var token by rememberSaveable(id) {mutableStateOf(newId())}
    val own=p.ownerId==w.me?.id
    val seller=w.person(p.ownerId)?.name.orEmpty()
    val max=p.availableStock.coerceAtMost(999).toInt()
    val count=quantity.coerceIn(1,max.coerceAtLeast(1))
    val canOrder=!own && w.orderable(p) && max>=1
    Screen {
        Box {
            FoodTile(p.category,p.image,Modifier.fillMaxWidth().aspectRatio(1.5f),iconSize=72.dp,corner=18.dp)
            StockBadge(p.availableStock,Modifier.padding(12.dp))
        }
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.Top) {
                Text(p.name,Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall)
                Text(peso(p.price),Modifier.padding(start=12.dp),style=MaterialTheme.typography.headlineSmall)
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Avatar(seller,28.dp)
                Column(Modifier.weight(1f)) {
                    Text(seller,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Medium)
                    Text(w.shop(p.ownerId),style=MaterialTheme.typography.bodySmall,color=Muted)
                }
                Tag(p.category)
            }
        }
        if(p.description.isNotBlank()) Text(p.description,style=MaterialTheme.typography.bodyLarge,color=Ink)
        Ticket(amount=peso(Math.multiplyExact(p.price,count.toLong()))) {
            Text("Campus pickup",style=MaterialTheme.typography.labelMedium,color=Muted)
            Text(p.pickup,style=MaterialTheme.typography.titleMedium)
            if(p.instructions.isNotBlank()) Text(p.instructions,style=MaterialTheme.typography.bodySmall,color=Muted)
        }
        Panel {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Quantity",style=MaterialTheme.typography.titleMedium)
                    Text(if(max>0) "$max available" else "Sold out",style=MaterialTheme.typography.bodySmall,color=Muted)
                }
                Stepper(count,1,max.coerceAtLeast(1),canOrder) {quantity=it;token=newId()}
            }
        }
        if(own) Info("This is your listing.")
        Action(if(canOrder) "Reserve · "+peso(Math.multiplyExact(p.price,count.toLong())) else if(own) "This is your listing" else "Not available",canOrder) {
            review=PurchaseReview(p,seller,w.shop(p.ownerId),count,token)
        }
        Secondary("Message seller",!own && w.orderable(p),icon=Icons.AutoMirrored.Outlined.Chat) {
            var conversation=""
            vm.action("Conversation opened",{go("chat/"+conversation)}) {s->conversation=startConversation(s,p.id)}
        }
        Text("Pay cash when you pick it up. You can cancel while the order is still Pending.",style=MaterialTheme.typography.bodySmall,color=Muted)
    }
    val busy=LocalBusy.current
    review?.let {r->
        AlertDialog(onDismissRequest={if(!busy) review=null},containerColor=Color.White,shape=RoundedCornerShape(20.dp),
            title={Text("Reserve this order?",style=MaterialTheme.typography.titleLarge)},text={
            Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Ticket(amount=peso(Math.multiplyExact(r.product.price,r.quantity.toLong())),compact=true) {
                    Text(r.product.name+" × "+r.quantity,style=MaterialTheme.typography.titleMedium)
                    Text(shortName(r.sellerName)+" · "+r.product.pickup,style=MaterialTheme.typography.bodySmall,color=Muted)
                }
                if(r.product.instructions.isNotBlank()) Text(r.product.instructions,style=MaterialTheme.typography.bodySmall,color=Muted)
                Text("Pay cash at pickup. You can cancel only while the order is Pending.",style=MaterialTheme.typography.bodyMedium,color=Muted)
                LocalNotice.current?.let {Text(it,color=Red)}
            }
        },confirmButton={TextButton({
            var result=""
            vm.action("Order placed",{review=null;token=newId();go("order/"+result)}) {s->result=place(s,r)}
        },enabled=!LocalBusy.current) {Text("Place order",color=Ink,fontWeight=FontWeight.SemiBold)}},
            dismissButton={TextButton({review=null},enabled=!busy){Text("Back",color=Muted)}})
    }
}

@Composable
private fun Stepper(value: Int,min: Int,max: Int,enabled: Boolean,onChange: (Int)->Unit) {
    Surface(color=Color.White,shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,LineStrong)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton({onChange(value-1)},enabled=enabled && value>min) { Icon(Icons.Outlined.Remove,"Decrease quantity") }
            Text(value.toString(),Modifier.widthIn(min=28.dp),style=MaterialTheme.typography.titleMedium,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            IconButton({onChange(value+1)},enabled=enabled && value<max) { Icon(Icons.Outlined.Add,"Increase quantity") }
        }
    }
}
