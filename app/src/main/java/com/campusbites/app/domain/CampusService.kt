package com.campusbites.app.domain

import androidx.room.withTransaction
import com.campusbites.app.data.*
import com.campusbites.app.config.SchoolConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()
data class Session(val userId: String,val generation: String = newId())
data class Person(val id: String,val name: String,val email: String,val studentId: String?,val role: String,val active: Boolean,val reason: String,val createdAt: Long)
fun User.person() = Person(id,name,email,studentId,role,active,reason,createdAt)
data class World(
    val ready: Boolean = false, val settings: Settings? = null, val me: Person? = null,
    val people: List<Person> = emptyList(), val sellers: List<Seller> = emptyList(),
    val applications: List<ApplicationRecord> = emptyList(), val products: List<Product> = emptyList(),
    val orders: List<FoodOrder> = emptyList(), val events: List<OrderEvent> = emptyList(),
    val conversations: List<Conversation> = emptyList(), val messages: List<Message> = emptyList(),
    val logs: List<AdminLog> = emptyList()
) {
    fun person(id: String) = people.firstOrNull { it.id==id }
    fun shop(id: String) = sellers.firstOrNull { it.userId==id }?.shop.orEmpty()
    fun orderable(p: Product) = !p.hidden && !p.removed && p.availableStock>0 &&
        people.any { it.id==p.ownerId && it.active } && sellers.any { it.userId==p.ownerId }
}
data class ProductDraft(val name: String,val description: String,val category: String,val price: String,
    val stock: String,val pickupChoice: String,val customPickup: String,val instructions: String,val image: String?)
data class PurchaseReview(val product: Product,val sellerName: String,val shop: String,val quantity: Int,val token: String=newId())

/** All writes and account changes share a gate. Actor identity never comes from an editable form. */
class CampusService(private val db: CampusDatabase) {
    private val dao = db.dao()
    private val gate = Mutex()
    private val current = MutableStateFlow<Session?>(null)
    val session = current.asStateFlow()
    private fun now() = System.currentTimeMillis()
    private suspend fun actor(s: Session,role: String?=null): User {
        requireRule(current.value==s,"Your session changed. Log in again.")
        val user = dao.user(s.userId) ?: throw RuleViolation("Log in again.")
        requireRule(user.active,"This account is suspended. Log out to switch accounts.")
        requireRule(role==null || user.role==role,"This action is unavailable for your account.")
        return user
    }
    private suspend fun seller(s: Session): User = actor(s,"Student").also {
        requireRule(dao.seller(it.id)!=null,"Administrator seller approval is required.")
    }
    private suspend fun <T> write(s: Session,body: suspend (User)->T): T = withContext(Dispatchers.IO) {
        gate.withLock { db.withTransaction { body(actor(s)) } }
    }
    suspend fun logout() = gate.withLock { current.value=null }
    suspend fun setup(name: String,email: String,password: String,confirmation: String) = withContext(Dispatchers.IO) {
        requireRule(password==confirmation,"Passwords do not match.")
        val validName=textRule(name,2,80,"Name"); val validEmail=emailRule(email)
        val credential=Passwords.hash(password)
        gate.withLock { db.withTransaction {
            requireRule(dao.settings()==null && dao.users().none { it.role=="Admin" },"Administrator setup is already complete.")
            val id=newId()
            dao.insert(User(id,validName,validEmail,null,credential,"Admin",createdAt=now(),adminKey=1))
            dao.insert(Settings(adminId=id,campus=SchoolConfig.NAME,domain=SchoolConfig.STUDENT_EMAIL_DOMAIN))
        } }
    }
    suspend fun register(name: String,studentId: String,email: String,password: String,confirmation: String) = withContext(Dispatchers.IO) {
        requireRule(password==confirmation,"Passwords do not match.")
        val n=textRule(name,2,80,"Full name"); val sid=studentIdRule(studentId); val e=emailRule(email)
        requireRule(e.substringAfter('@')==SchoolConfig.STUDENT_EMAIL_DOMAIN,"Use your @"+SchoolConfig.STUDENT_EMAIL_DOMAIN+" school email.")
        val credential=Passwords.hash(password)
        gate.withLock { db.withTransaction {
            requireRule(dao.settings()!=null,"Complete administrator setup first.")
            requireRule(dao.users().none { it.email==e || it.studentId==sid },"Email or student ID is already registered.")
            dao.insert(User(newId(),n,e,sid,credential,createdAt=now()))
        } }
    }
    suspend fun login(email: String,password: String) = withContext(Dispatchers.IO) {
        gate.withLock {
            val u=dao.byEmail(email.trim().lowercase(java.util.Locale.ROOT))
            // Perform a KDF even for unknown accounts.
            val valid=if(u==null) { Passwords.hash(if(password.length in 8..128) password else "invalid-password"); false } else Passwords.verify(password,u.credential)
            requireRule(valid && u!=null,"Invalid email or password.")
            current.value=Session(u!!.id)
        }
    }
    suspend fun snapshot(): World = withContext(Dispatchers.IO) { gate.withLock { db.withTransaction {
        val settings=dao.settings()?.copy(campus=SchoolConfig.NAME,domain=SchoolConfig.STUDENT_EMAIL_DOMAIN)
        val me=current.value?.let { dao.user(it.userId) }
        if(me==null) return@withTransaction World(ready=true,settings=settings)
        if(!me.active) return@withTransaction World(ready=true,settings=settings,me=me.person())
        val admin=me.role=="Admin"
        val people=dao.users()
        val sellers=dao.sellers()
        val products=dao.products().filter { admin || it.ownerId==me.id || (!it.removed && !it.hidden && it.availableStock>0 && people.any { u->u.id==it.ownerId && u.active } && sellers.any { s->s.userId==it.ownerId }) }
        val orders=dao.orders().filter { admin || it.buyerId==me.id || it.sellerId==me.id }
        val conversations=if(admin) emptyList() else dao.conversations().filter { it.first==me.id || it.second==me.id }
        val personIds=products.map { it.ownerId }.toSet()+orders.flatMap { listOf(it.buyerId,it.sellerId) }+conversations.flatMap { listOf(it.first,it.second) }+me.id
        World(true,settings,me.person(),people.filter { admin || it.id in personIds }.map { if(admin || it.id==me.id) it.person() else it.person().copy(email="",studentId=null,reason="",createdAt=0) },sellers.filter {admin || it.userId in personIds},
            dao.applications().filter { admin || it.userId==me.id },products,orders,
            dao.events().filter { e->orders.any { it.id==e.orderId } },conversations,
            if(admin) emptyList() else dao.messages().filter { m->conversations.any { it.id==m.conversationId } },
            if(admin) dao.logs() else emptyList())
    } } }
    suspend fun apply(s: Session,shop: String,selected: Set<String>,reason: String,agreed: Boolean) = write(s) { u ->
        actor(s,"Student")
        val n=textRule(shop,3,60,"Shop name"); val r=textRule(reason,10,1000,"Application reason")
        requireRule(agreed,"Agree to the marketplace rules.")
        requireRule(selected.isNotEmpty() && selected.all { it in categories },"Choose at least one category.")
        requireRule(dao.seller(u.id)==null,"You are already an approved seller.")
        requireRule(dao.applications().none { it.userId==u.id && it.status=="Pending" },"An application is already pending.")
        val time=now()
        dao.insert(ApplicationRecord(newId(),u.id,u.name,u.studentId!!,u.email,n,categories.filter { it in selected }.joinToString("|"),r,acceptedAt=time,submittedAt=time))
    }
    private suspend fun log(u: User,action: String,type: String,id: String,reason: String="") {
        dao.insert(AdminLog(newId(),u.id,action,type,id,reason,now()))
    }
    suspend fun reviewApplication(s: Session,id: String,approve: Boolean,reason: String="") = write(s) {
        val u=actor(s,"Admin"); val a=dao.application(id) ?: throw RuleViolation("Application not found.")
        requireRule(dao.user(a.userId)?.active==true,"Reactivate this student before reviewing.")
        requireRule(a.status=="Pending","This application has already been reviewed.")
        val r=if(approve) "" else textRule(reason,5,1000,"Rejection reason")
        requireRule(dao.seller(a.userId)==null,"This student is already approved.")
        if(approve) dao.insert(Seller(a.userId,a.shop,now(),u.id,a.id))
        dao.update(a.copy(status=if(approve) "Approved" else "Rejected",pendingOwner=null,reviewer=u.id,decidedAt=now(),rejection=r))
        log(u,if(approve) "Approve" else "Reject","Application",id,r)
    }
    suspend fun moderateUser(s: Session,id: String,suspend: Boolean,reason: String="") = write(s) {
        val u=actor(s,"Admin"); val target=dao.user(id) ?: throw RuleViolation("Student not found.")
        requireRule(target.role=="Student","Only student accounts can be moderated.")
        requireRule(target.active==suspend,"This account is already in that state.")
        val r=if(suspend) textRule(reason,5,1000,"Suspension reason") else ""
        dao.update(target.copy(active=!suspend,reason=r)); log(u,if(suspend) "Suspend" else "Reactivate","Student",id,r)
    }
    suspend fun moderateProduct(s: Session,id: String,hide: Boolean,reason: String="") = write(s) {
        val u=actor(s,"Admin"); val p=dao.product(id) ?: throw RuleViolation("Listing not found.")
        requireRule(p.hidden!=hide,"This listing is already in that state.")
        val r=if(hide) textRule(reason,5,1000,"Hiding reason") else ""
        dao.update(p.copy(hidden=hide,hiddenReason=r,moderatedBy=u.id,moderatedAt=now(),updatedAt=now()))
        log(u,if(hide) "Hide" else "Restore","Product",id,r)
    }
    suspend fun saveProduct(s: Session,original: Product?,d: ProductDraft): String = write(s) {
        val u=seller(s)
        val name=textRule(d.name,2,80,"Product name"); val description=textRule(d.description,10,1000,"Description")
        requireRule(d.category in categories,"Choose a category.")
        val price=priceRule(d.price)
        requireRule(d.pickupChoice in pickupChoices,"Choose a pickup location.")
        val pickup=if(d.pickupChoice=="Other") textRule(d.customPickup,3,120,"Pickup location") else d.pickupChoice
        val instructions=textRule(d.instructions,0,300,"Pickup instructions")
        val time=now()
        if(original==null) {
            val stock=d.stock.toLongOrNull()
            requireRule(stock!=null && stock in 0..100_000,"Available units must be 0–100,000.")
            val id=newId()
            dao.insert(Product(id,u.id,name,description,d.category,price,stock!!,pickup=pickup,instructions=instructions,image=d.image,createdAt=time,updatedAt=time))
            id
        } else {
            val p=dao.product(original.id) ?: throw RuleViolation("Listing not found.")
            requireRule(p.ownerId==u.id,"This listing belongs to another seller.")
            requireRule(p.contentRevision==original.contentRevision,"Listing changed. Reopen the editor.")
            dao.update(p.copy(name=name,description=description,category=d.category,price=price,pickup=pickup,instructions=instructions,image=d.image,contentRevision=p.contentRevision+1,updatedAt=time))
            p.id
        }
    }
    suspend fun setStock(s: Session,id: String,revision: Long,value: String) = write(s) {
        val u=seller(s); val p=dao.product(id) ?: throw RuleViolation("Listing not found.")
        requireRule(p.ownerId==u.id,"This listing belongs to another seller.")
        requireRule(p.inventoryRevision==revision,"Inventory changed. Refresh before adjusting stock.")
        val stock=value.toLongOrNull()
        requireRule(stock!=null && stock in 0..100_000,"Available units must be 0–100,000.")
        dao.update(p.copy(availableStock=stock!!,inventoryRevision=p.inventoryRevision+1,updatedAt=now()))
    }
    suspend fun removeProduct(s: Session,id: String,remove: Boolean) = write(s) {
        val u=seller(s); val p=dao.product(id) ?: throw RuleViolation("Listing not found.")
        requireRule(p.ownerId==u.id,"This listing belongs to another seller.")
        requireRule(p.removed!=remove,"Listing is already in that state.")
        dao.update(p.copy(removed=remove,updatedAt=now()))
    }
    private suspend fun orderable(p: Product) = !p.hidden && !p.removed && p.availableStock>0 && dao.user(p.ownerId)?.active==true && dao.seller(p.ownerId)!=null
    suspend fun place(s: Session,r: PurchaseReview): String = write(s) { u ->
        actor(s,"Student")
        dao.orderByToken(r.token)?.let {
            requireRule(it.buyerId==u.id,"Placement token belongs to another account.")
            requireRule(it.productId==r.product.id && it.quantity==r.quantity,"Placement token does not match this order.")
            return@write it.id
        }
        val p=dao.product(r.product.id) ?: throw RuleViolation("Listing not found.")
        requireRule(p.ownerId!=u.id,"You cannot order your own listing.")
        requireRule(orderable(p),"This listing is no longer available.")
        val owner=dao.user(p.ownerId)!!; val profile=dao.seller(p.ownerId)!!
        requireRule(p.contentRevision==r.product.contentRevision && p.price==r.product.price && p.pickup==r.product.pickup && p.instructions==r.product.instructions && p.image==r.product.image && owner.name==r.sellerName && profile.shop==r.shop,"Purchase details changed. Reopen confirmation and review again.")
        val stock=Stock(p.availableStock,p.reservedStock).reserve(r.quantity)
        val id=newId(); val time=now()
        dao.update(p.copy(availableStock=stock.available,reservedStock=stock.reserved,inventoryRevision=p.inventoryRevision+1,updatedAt=time))
        dao.insert(FoodOrder(id,r.token,p.id,u.id,p.ownerId,p.name,owner.name,profile.shop,p.image,p.price,r.quantity,Math.multiplyExact(p.price,r.quantity.toLong()),pickup=p.pickup,instructions=p.instructions,placedAt=time,updatedAt=time))
        dao.insert(OrderEvent(newId(),id,u.id,"Pending","",time))
        id
    }
    suspend fun transition(s: Session,id: String,expected: String,next: String,reason: String="",cashConfirmed: Boolean=false) = write(s) { u ->
        actor(s,"Student")
        val o=dao.order(id) ?: throw RuleViolation("Order not found.")
        requireRule(o.status==expected,"Order changed. Refresh to see its current status.")
        val buyer=u.id==o.buyerId
        requireRule(buyer || (u.id==o.sellerId && dao.seller(u.id)!=null),"This order belongs to another account.")
        requireRule(allowedTransition(o.status,next,buyer),"That transition is no longer available.")
        if(next=="Completed") requireRule(cashConfirmed,"Confirm cash received and food handed over.")
        val r=if(next=="Rejected") textRule(reason,5,1000,"Rejection reason") else ""
        val p=dao.product(o.productId) ?: throw RuleViolation("Listing not found.")
        val old=Stock(p.availableStock,p.reservedStock)
        val stock=when(next) { "Rejected","Cancelled" -> old.release(o.quantity); "Completed" -> old.consume(o.quantity); else -> old }
        if(stock!=old) dao.update(p.copy(availableStock=stock.available,reservedStock=stock.reserved,inventoryRevision=p.inventoryRevision+1,updatedAt=now()))
        val time=now()
        dao.update(o.copy(status=next,updatedAt=time,completedAt=if(next=="Completed") time else null,rejection=r))
        dao.insert(OrderEvent(newId(),id,u.id,next,r,time))
    }
    suspend fun startConversation(s: Session,productId: String): String = write(s) { u ->
        actor(s,"Student")
        val p=dao.product(productId) ?: throw RuleViolation("Listing not found.")
        requireRule(p.ownerId!=u.id && orderable(p),"Messaging is unavailable for this listing.")
        val pair=listOf(u.id,p.ownerId).sorted()
        dao.conversations().firstOrNull { it.first==pair[0] && it.second==pair[1] }?.id ?: run {
            val id=newId(); val time=now()
            dao.insert(Conversation(id,pair[0],pair[1],time,time)); id
        }
    }
    suspend fun send(s: Session,id: String,text: String,token: String) = write(s) { u ->
        actor(s,"Student")
        val c=dao.conversation(id) ?: throw RuleViolation("Conversation not found.")
        requireRule(u.id==c.first || u.id==c.second,"This conversation is private.")
        requireRule(dao.user(c.first)?.active==true && dao.user(c.second)?.active==true,"Messages are paused while a participant is suspended.")
        val body=textRule(text,1,2000,"Message")
        val existing=dao.messageByToken(token)
        if(existing!=null) {
            requireRule(existing.senderId==u.id && existing.conversationId==id && existing.text==body,"Message retry does not match.")
        } else {
            val time=now()
            dao.insert(Message(newId(),token,id,u.id,body,time)); dao.update(c.copy(latestAt=time,preview=body))
        }
    }
    suspend fun profile(s: Session,name: String,shop: String) = write(s) { u ->
        dao.update(u.copy(name=textRule(name,2,80,"Name")))
        dao.seller(u.id)?.let { dao.update(it.copy(shop=textRule(shop,3,60,"Shop name"))) }
    }
    suspend fun password(s: Session,currentPassword: String,newPassword: String,confirmation: String) = withContext(Dispatchers.IO) {
        requireRule(newPassword==confirmation,"Passwords do not match.")
        val hash=Passwords.hash(newPassword)
        write(s) { u->
            requireRule(Passwords.verify(currentPassword,u.credential),"Current password is incorrect.")
            dao.update(u.copy(credential=hash))
        }
    }
}
