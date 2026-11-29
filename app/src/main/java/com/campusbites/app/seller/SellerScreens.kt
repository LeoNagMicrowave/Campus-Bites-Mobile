package com.campusbites.app.seller

import com.campusbites.app.ui.*
import com.campusbites.app.orders.OrderCard

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
        SellerApplicationScreen(me,w.applications.firstOrNull {it.userId==me.id}) {shop,selected,reason,agreed->
            vm.action("Application sent for administrator review") {apply(it,shop,selected,reason,agreed)}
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
            Text("Manage your shop",style=MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("Incoming Orders","My Listings").forEach {destination->
                    FilterChip(selected=tab==destination,onClick={tab=destination},
                        label={Text(destination)},modifier=Modifier.weight(1f))
                }
            }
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
                products.forEach {p->key(p.id) {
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
                }}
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
    val busy=LocalBusy.current
    if(open) AlertDialog(onDismissRequest={if(!busy) open=false},title={Text("Adjust inventory")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Reserved units: "+p.reservedStock+" (read only)")
            OutlinedTextField(stock,{stock=it},enabled=!busy,label={Text("Available units (excluding reserved orders)")},keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=KeyboardType.Number))
            Text("Enter 0–100,000 available units. If inventory changes while this form is open, cancel and reopen it.")
            LocalNotice.current?.let {Text(it,color=Red)}
        }
    },confirmButton={TextButton({vm.action("Stock saved",{open=false}){setStock(it,p.id,revision,stock)}},enabled=!LocalBusy.current){Text("Save",color=Ink)}},
        dismissButton={TextButton({open=false},enabled=!busy){Text("Cancel",color=Ink)}})
}
@Composable
fun ListingEditor(vm: CampusViewModel,w: World,id: String,back: ()->Unit) {
    val me=w.me ?: return
    if(!me.active || me.role!="Student" || w.sellers.none {it.userId==me.id}) {
        Screen {
            Heading("Seller approval required")
            Info("Apply from Sell Food and wait for administrator approval before creating or editing food listings.")
            Secondary("Go back",onClick=back)
        }
        return
    }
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
