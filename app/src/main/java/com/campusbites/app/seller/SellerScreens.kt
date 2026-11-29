package com.campusbites.app.seller

import com.campusbites.app.ui.*
import com.campusbites.app.orders.OrderCard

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
fun SellerScreen(vm: CampusViewModel,w: World,go: (String)->Unit) {
    val me=w.me ?: return
    val seller=w.sellers.firstOrNull {it.userId==me.id}
    if(seller==null) {
        val latest=w.applications.firstOrNull()
        Screen {
            Heading("Sell food on campus","Administrator approval is required once.")
            if(latest!=null) Panel("Latest application") {
                Status(latest.status); Text(latest.shop); Text(date(latest.submittedAt))
                if(latest.rejection.isNotBlank()) Text("Reason: "+latest.rejection)
            }
            if(latest?.status=="Pending") Info("Your application is waiting for administrator review. Pending applications cannot be changed or withdrawn.")
            else {
                Panel("Your identity") {Text(me.name);Text(me.studentId.orEmpty());Text(me.email)}
                val shop=Field(Input("Shop name"),{})
                var selected by rememberSaveable {mutableStateOf("")}
                Text("Intended food categories")
                categories.forEach { c->
                    val included=c in selected.split('|')
                    Row {
                        Checkbox(included,{ checked->selected=if(checked) (selected.split('|').filter {it.isNotEmpty()}+c).joinToString("|") else selected.split('|').filter {it!=c}.joinToString("|") })
                        Text(c,Modifier.padding(top=12.dp))
                    }
                }
                val reason=Field(Input("Why do you want to sell?",multiline=true),{})
                Info(marketplaceRules)
                var agreed by rememberSaveable {mutableStateOf(false)}
                Row {Checkbox(agreed,{agreed=it});Text("I agree to these marketplace rules (version 1).",Modifier.padding(top=12.dp).weight(1f))}
                Action("Submit application") {vm.action("Application submitted") {apply(it,shop,selected.split('|').filter {it.isNotBlank()}.toSet(),reason,agreed)}}
            }
        }
    } else {
        var tab by rememberSaveable {mutableStateOf("Incoming Orders")}
        val products=w.products.filter {it.ownerId==me.id}
        val incoming=w.orders.filter {it.sellerId==me.id}
        Screen {
            Heading(seller.shop,"Approved student seller")
            Panel("Overview") {
                Text("Completed sales · "+money(incoming.filter {it.status=="Completed"}.fold(0L){sum,o->Math.addExact(sum,o.total)}))
                Text("Open incoming orders · "+incoming.count {it.status !in terminalStatuses})
                Text("Public listings · "+products.count {w.orderable(it)})
                Text("Available (>0) · "+products.count {it.availableStock>0}+" · Removed · "+products.count {it.removed}+" · Hidden · "+products.count {it.hidden})
            }
            Choices("Manage your shop",listOf("Incoming Orders","My Listings"),tab){tab=it}
            if(tab=="Incoming Orders") {
                var filter by rememberSaveable {mutableStateOf("Open")}
                Choices("Status",listOf("Open","All")+orderStatuses,filter){filter=it}
                val orders=incoming.filter {filter=="All" || if(filter=="Open") it.status !in terminalStatuses else it.status==filter}
                    .sortedWith(compareBy<FoodOrder> {if(it.status=="Pending") 0 else 1}.thenBy {if(it.status=="Pending") it.placedAt else -it.placedAt}.thenBy {it.id})
                if(orders.isEmpty()) Empty("No incoming orders")
                orders.forEach {OrderCard(w,it){go("order/"+it.id)}}
            } else {
                Action("Add listing") {go("edit/new")}
                if(products.isEmpty()) Empty("Start your menu","Add your first food listing.")
                products.forEach {p->
                    Panel(p.name) {
                        FoodImage(p.image)
                        Text(money(p.price)+" · "+p.availableStock+" available · "+p.reservedStock+" reserved")
                        ListingStates(p,w)
                        Secondary("Edit product") {go("edit/"+p.id)}
                        StockEditor(vm,p)
                        ConfirmAction(if(p.removed) "Restore listing" else "Remove listing",
                            p.name+". Existing orders and reservations will stay unchanged.") {_,close->
                            vm.action("Listing updated",close){removeProduct(it,p.id,!p.removed)}
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun ListingStates(p: Product,w: World) {
    Status(if(p.removed) "Removed" else "Active")
    if(p.hidden) {Status("Hidden");Text("Admin reason: "+p.hiddenReason)}
    if(p.availableStock==0L) Text("Out of stock")
    if(w.person(p.ownerId)?.active==false) Text("Seller suspended")
    if(w.sellers.none {it.userId==p.ownerId}) Text("Seller approval required")
}
@Composable
fun StockEditor(vm: CampusViewModel,p: Product) {
    var open by rememberSaveable {mutableStateOf(false)}
    var revision by rememberSaveable {mutableLongStateOf(p.inventoryRevision)}
    var stock by rememberSaveable {mutableStateOf(p.availableStock.toString())}
    Secondary("Adjust available units") {revision=p.inventoryRevision;stock=p.availableStock.toString();open=true}
    if(open) AlertDialog(onDismissRequest={open=false},title={Text("Adjust inventory")},text={
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Reserved units: "+p.reservedStock+" (read only)")
            OutlinedTextField(stock,{stock=it},label={Text("Available units (excluding reserved orders)")},keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=KeyboardType.Number))
            Text("Set unreserved units to 0–100,000. Inventory changes require reopening this form.")
            LocalNotice.current?.let {Text(it,color=Red)}
        }
    },confirmButton={TextButton({vm.action("Stock saved",{open=false}){setStock(it,p.id,revision,stock)}},enabled=!LocalBusy.current){Text("Save",color=Ink)}},
        dismissButton={TextButton({open=false}){Text("Cancel",color=Ink)}})
}
@Composable
fun ListingEditor(vm: CampusViewModel,w: World,id: String,back: ()->Unit) {
    val p=remember(id) {w.products.firstOrNull {it.id==id}}
    if(id!="new" && p==null) {Screen {Empty("Listing not found")};return}
    var category by rememberSaveable(id) {mutableStateOf(p?.category ?: categories.first())}
    var pickup by rememberSaveable(id) {mutableStateOf(p?.pickup?.takeIf {it in pickupChoices} ?: if(p==null) pickupChoices.first() else "Other")}
    var image by rememberSaveable(id) {mutableStateOf(p?.image)}
    val openedRevision=rememberSaveable(id) {p?.contentRevision ?: 0L}
    val saving=LocalBusy.current
    var dirty by rememberSaveable {mutableStateOf(false)}
    var discard by rememberSaveable {mutableStateOf(false)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {uri->uri?.let {vm.importImage(it){image=it;dirty=true}}}
    val interceptBack=LocalBackInterceptor.current
    DisposableEffect(dirty,saving) {
        interceptBack(if(saving) {{}} else if(dirty) {{discard=true}} else null)
        onDispose {interceptBack(null)}
    }
    BackHandler(dirty || saving) {if(!saving) discard=true}
    Screen {
        Heading(if(p==null) "Add food listing" else "Edit food listing")
        val name=Field(Input("Product name",p?.name.orEmpty()),{dirty=true})
        val description=Field(Input("Description, ingredients and allergens",p?.description.orEmpty(),multiline=true),{dirty=true})
        Choices("Category",categories,category){category=it;dirty=true}
        FoodImage(image)
        Secondary("Choose food photo") {picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}
        if(image!=null) Secondary("Remove photo") {image=null;dirty=true}
        Text("Optional JPEG, PNG or WebP · up to 10 MB · saved on this device")
        val price=Field(Input("Unit price (PHP)",p?.price?.let {BigDecimal.valueOf(it,2).toPlainString()}.orEmpty(),type=KeyboardType.Decimal),{dirty=true})
        val stock=if(p==null) Field(Input("Available units (excluding reserved orders)","0",type=KeyboardType.Number),{dirty=true}) else p.availableStock.toString()
        if(p!=null) Info("Stock is adjusted separately from My Listings to protect reservations. Current available: "+p.availableStock+" · reserved: "+p.reservedStock)
        Choices("Pickup location",pickupChoices,pickup){pickup=it;dirty=true}
        val custom=if(pickup=="Other") Field(Input("Custom pickup location",p?.pickup?.takeIf {it !in pickupChoices}.orEmpty()),{dirty=true}) else ""
        val instructions=Field(Input("Pickup instructions (optional)",p?.instructions.orEmpty(),multiline=true),{dirty=true})
        Action("Save listing") {
            vm.action("Listing saved",{dirty=false;back()}) {saveProduct(it,p?.copy(contentRevision=openedRevision),ProductDraft(name,description,category,price,stock,pickup,custom,instructions,image))}
        }
        Secondary("Cancel") {if(dirty) discard=true else back()}
    }
    if(discard) AlertDialog(onDismissRequest={discard=false},title={Text("Discard changes?")},text={Text("Your unsaved listing changes will be lost.")},
        confirmButton={TextButton({dirty=false;discard=false;back()}){Text("Discard",color=Red)}},
        dismissButton={TextButton({discard=false}){Text("Keep editing",color=Ink)}})
}
