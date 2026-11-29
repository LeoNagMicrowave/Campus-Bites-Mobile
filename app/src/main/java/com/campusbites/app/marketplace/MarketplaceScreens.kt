package com.campusbites.app.marketplace

import com.campusbites.app.ui.*

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campusbites.app.data.*
import com.campusbites.app.domain.*
import java.math.BigDecimal

@Composable
fun Marketplace(w: World,open: (String)->Unit) {
    var query by rememberSaveable {mutableStateOf("")}
    var category by rememberSaveable {mutableStateOf("All")}
    val products=w.products.filter { p->
        w.orderable(p) && (category=="All" || p.category==category) &&
            listOf(p.name,p.description,w.person(p.ownerId)?.name.orEmpty(),w.shop(p.ownerId)).any {it.contains(query.trim(),ignoreCase=true)}
    }
    val fontScale=LocalDensity.current.fontScale
    LazyVerticalGrid(columns=GridCells.Adaptive((170*fontScale.coerceAtLeast(1f)).dp),
        contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        item(span={GridItemSpan(maxLineSpan)}) { Heading("Fresh from your campus","Hello, "+w.me?.name+" · "+w.settings?.campus) }
        item(span={GridItemSpan(maxLineSpan)}) {Info("Pickup only · Pay cash when you collect your food.")}
        item(span={GridItemSpan(maxLineSpan)}) { OutlinedTextField(query,{query=it},label={Text("Search food, seller or shop")},modifier=Modifier.fillMaxWidth(),singleLine=true) }
        item(span={GridItemSpan(maxLineSpan)}) {Choices("Explore the menu",listOf("All")+categories,category){category=it}}
        if(products.isEmpty()) item(span={GridItemSpan(maxLineSpan)}) {
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Empty(if(query.isBlank() && category=="All") "Something delicious is on the way" else "No matching food",
                    if(query.isBlank() && category=="All") "There are no available listings yet. Check back for fresh food from campus sellers."
                    else "Try a different search or explore another category.")
                if(query.isNotBlank() || category!="All") Secondary("Clear filters") {query="";category="All"}
            }
        }
        items(products,key={it.id}) { p->
            Panel(onClick={open(p.id)}) {
                FoodImage(p.image)
                Text(p.name,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                Text(w.shop(p.ownerId)+" · "+w.person(p.ownerId)?.name,style=MaterialTheme.typography.bodySmall)
                Text(money(p.price),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                Text(p.category+" · "+p.availableStock+" available",style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}
@Composable
fun ProductDetails(vm: CampusViewModel,w: World,id: String,go: (String)->Unit) {
    val p=w.products.firstOrNull {it.id==id}
    if(p==null) { Screen { Empty("Listing unavailable","It may have sold out or become unavailable."); Secondary("Refresh",onClick=vm::retry) }; return }
    var quantity by rememberSaveable(id) {mutableStateOf("1")}
    var review by remember {mutableStateOf<PurchaseReview?>(null)}
    var token by rememberSaveable(id) {mutableStateOf(newId())}
    val own=p.ownerId==w.me?.id
    Screen {
        FoodImage(p.image)
        Heading(p.name,p.category)
        Text(w.shop(p.ownerId)+" · "+w.person(p.ownerId)?.name)
        Status("Approved seller")
        Text(p.description)
        Panel("Campus pickup") { Text(p.pickup); if(p.instructions.isNotBlank()) Text(p.instructions) }
        Text(money(p.price),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
        Text(p.availableStock.toString()+" units available")
        OutlinedTextField(quantity,{quantity=it;token=newId()},label={Text("Quantity (1–999)")},keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth())
        val count=quantity.toIntOrNull()
        if(count!=null && count in 1..999) Text("Total · "+money(Math.multiplyExact(p.price,count.toLong())),style=MaterialTheme.typography.titleLarge)
        Secondary("Message seller",!own && w.orderable(p)) {
            var conversation=""
            vm.action("Conversation opened",{go("chat/"+conversation)}) {s->conversation=startConversation(s,p.id)}
        }
        Action(if(own) "This is your listing" else "Review order",!own && w.orderable(p) && count!=null && count in 1..999 && count.toLong()<=p.availableStock) {
            review=PurchaseReview(p,w.person(p.ownerId)?.name.orEmpty(),w.shop(p.ownerId),count!!,token)
        }
    }
    val busy=LocalBusy.current
    review?.let {r->
        AlertDialog(onDismissRequest={if(!busy) review=null},title={Text("Confirm cash-on-pickup order")},text={
            Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()).padding(4.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(r.product.name+" × "+r.quantity)
                Text(r.shop+" · "+r.sellerName)
                Text(money(Math.multiplyExact(r.product.price,r.quantity.toLong())))
                Text(r.product.pickup); Text(r.product.instructions)
                Text("Pay cash at pickup. You can cancel only while Pending.")
                LocalNotice.current?.let {Text(it,color=Red)}
            }
        },confirmButton={TextButton({
            var result=""
            vm.action("Order placed",{review=null;token=newId();go("order/"+result)}) {s->result=place(s,r)}
        },enabled=!LocalBusy.current) {Text("Place order",color=Ink)}},
            dismissButton={TextButton({review=null},enabled=!busy){Text("Back to review",color=Ink)}})
    }
}
