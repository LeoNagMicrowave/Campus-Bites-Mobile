package com.campusbites.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "users", indices = [Index(value=["email"], unique=true), Index(value=["studentId"], unique=true), Index(value=["adminKey"], unique=true)])
data class User(
    @PrimaryKey val id: String, val name: String, val email: String, val studentId: String?,
    val credential: String, val role: String = "Student", val active: Boolean = true,
    val reason: String = "", val createdAt: Long, val adminKey: Int? = null
)
@Entity(tableName="settings", foreignKeys=[ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["adminId"])], indices=[Index("adminId")])
data class Settings(@PrimaryKey val id: Int = 1, val adminId: String, val campus: String, val domain: String)

@Entity(tableName="sellers", foreignKeys=[ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["userId"])])
data class Seller(@PrimaryKey val userId: String, val shop: String, val approvedAt: Long, val adminId: String, val applicationId: String)

@Entity(tableName="applications", indices=[Index(value=["pendingOwner"],unique=true),Index("userId")],
    foreignKeys=[ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["userId"])])
data class ApplicationRecord(
    @PrimaryKey val id: String, val userId: String, val name: String, val studentId: String, val email: String,
    val shop: String, val categories: String, val reason: String, val agreementVersion: Int = 1,
    val acceptedAt: Long, val submittedAt: Long, val status: String = "Pending",
    val pendingOwner: String? = userId, val reviewer: String? = null, val decidedAt: Long? = null, val rejection: String = ""
)

@Entity(tableName="products",indices=[Index("ownerId")],foreignKeys=[ForeignKey(entity=Seller::class,parentColumns=["userId"],childColumns=["ownerId"])])
data class Product(
    @PrimaryKey val id: String, val ownerId: String, val name: String, val description: String,
    val category: String, val price: Long, val availableStock: Long, val reservedStock: Long = 0,
    val pickup: String, val instructions: String, val image: String? = null,
    val removed: Boolean = false, val hidden: Boolean = false, val hiddenReason: String = "",
    val moderatedBy: String? = null, val moderatedAt: Long? = null,
    val contentRevision: Long = 0, val inventoryRevision: Long = 0, val createdAt: Long, val updatedAt: Long
)

@Entity(tableName="orders",indices=[Index(value=["token"],unique=true),Index("buyerId"),Index("sellerId"),Index("productId")],
    foreignKeys=[ForeignKey(entity=Product::class,parentColumns=["id"],childColumns=["productId"]),
        ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["buyerId"]),
        ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["sellerId"])])
data class FoodOrder(
    @PrimaryKey val id: String, val token: String, val productId: String, val buyerId: String, val sellerId: String,
    val title: String, val sellerName: String, val shop: String, val image: String?, val unitPrice: Long,
    val quantity: Int, val total: Long, val currency: String = "PHP", val pickup: String, val instructions: String,
    val status: String = "Pending", val placedAt: Long, val updatedAt: Long, val completedAt: Long? = null,
    val rejection: String = ""
)

@Entity(tableName="events",indices=[Index("orderId")],foreignKeys=[ForeignKey(entity=FoodOrder::class,parentColumns=["id"],childColumns=["orderId"])])
data class OrderEvent(@PrimaryKey val id: String,val orderId: String,val actorId: String,val status: String,val reason: String,val at: Long)

@Entity(tableName="conversations",indices=[Index(value=["first","second"],unique=true),Index("second")],
    foreignKeys=[ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["first"]),ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["second"])])
data class Conversation(@PrimaryKey val id: String,val first: String,val second: String,val createdAt: Long,val latestAt: Long,val preview: String = "")
@Entity(tableName="messages",indices=[Index("conversationId"),Index("senderId"),Index(value=["token"],unique=true)],
    foreignKeys=[ForeignKey(entity=Conversation::class,parentColumns=["id"],childColumns=["conversationId"]),ForeignKey(entity=User::class,parentColumns=["id"],childColumns=["senderId"])])
data class Message(@PrimaryKey val id: String,val token: String,val conversationId: String,val senderId: String,val text: String,val at: Long)
@Entity(tableName="logs")
data class AdminLog(@PrimaryKey val id: String,val actorId: String,val action: String,val targetType: String,val targetId: String,val reason: String,val at: Long)

@Dao
interface CampusDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC, id") suspend fun users(): List<User>
    @Query("SELECT * FROM users WHERE id=:id") suspend fun user(id: String): User?
    @Query("SELECT * FROM users WHERE email=:email") suspend fun byEmail(email: String): User?
    @Query("SELECT * FROM settings WHERE id=1") suspend fun settings(): Settings?
    @Query("SELECT * FROM sellers") suspend fun sellers(): List<Seller>
    @Query("SELECT * FROM sellers WHERE userId=:id") suspend fun seller(id: String): Seller?
    @Query("SELECT * FROM applications ORDER BY submittedAt DESC, id") suspend fun applications(): List<ApplicationRecord>
    @Query("SELECT * FROM applications WHERE id=:id") suspend fun application(id: String): ApplicationRecord?
    @Query("SELECT * FROM products ORDER BY createdAt DESC, id") suspend fun products(): List<Product>
    @Query("SELECT * FROM products WHERE id=:id") suspend fun product(id: String): Product?
    @Query("SELECT * FROM orders ORDER BY placedAt DESC, id") suspend fun orders(): List<FoodOrder>
    @Query("SELECT * FROM orders WHERE id=:id") suspend fun order(id: String): FoodOrder?
    @Query("SELECT * FROM orders WHERE token=:token") suspend fun orderByToken(token: String): FoodOrder?
    @Query("SELECT * FROM events ORDER BY at, id") suspend fun events(): List<OrderEvent>
    @Query("SELECT * FROM conversations ORDER BY latestAt DESC, id") suspend fun conversations(): List<Conversation>
    @Query("SELECT * FROM conversations WHERE id=:id") suspend fun conversation(id: String): Conversation?
    @Query("SELECT * FROM messages ORDER BY at, id") suspend fun messages(): List<Message>
    @Query("SELECT * FROM messages WHERE token=:token") suspend fun messageByToken(token: String): Message?
    @Query("SELECT * FROM logs ORDER BY at DESC, id") suspend fun logs(): List<AdminLog>
    @Query("SELECT COUNT(*) FROM users") fun observeUsers(): Flow<Int>
    @Insert suspend fun insert(v: User)
    @Insert suspend fun insert(v: Settings)
    @Insert suspend fun insert(v: Seller)
    @Insert suspend fun insert(v: ApplicationRecord)
    @Insert suspend fun insert(v: Product)
    @Insert suspend fun insert(v: FoodOrder)
    @Insert suspend fun insert(v: OrderEvent)
    @Insert suspend fun insert(v: Conversation)
    @Insert suspend fun insert(v: Message)
    @Insert suspend fun insert(v: AdminLog)
    @Update suspend fun update(v: User)
    @Update suspend fun update(v: Settings)
    @Update suspend fun update(v: Seller)
    @Update suspend fun update(v: ApplicationRecord)
    @Update suspend fun update(v: Product)
    @Update suspend fun update(v: FoodOrder)
    @Update suspend fun update(v: Conversation)
}

@Database(entities=[User::class,Settings::class,Seller::class,ApplicationRecord::class,Product::class,FoodOrder::class,OrderEvent::class,Conversation::class,Message::class,AdminLog::class],version=1,exportSchema=true)
abstract class CampusDatabase: RoomDatabase() { abstract fun dao(): CampusDao }

object DatabaseInvariants: RoomDatabase.Callback() {
    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        for(operation in listOf("INSERT","UPDATE")) {
            db.execSQL("CREATE TRIGGER product_stock_"+operation+" BEFORE "+operation+" ON products WHEN NEW.availableStock < 0 OR NEW.reservedStock < 0 OR NEW.price < 1 OR NEW.price > 10000000 BEGIN SELECT RAISE(ABORT, 'Invalid product balance'); END")
            db.execSQL("CREATE TRIGGER order_quantity_"+operation+" BEFORE "+operation+" ON orders WHEN NEW.quantity < 1 OR NEW.quantity > 999 OR NEW.total != NEW.unitPrice * NEW.quantity BEGIN SELECT RAISE(ABORT, 'Invalid order amount'); END")
        }
    }
}
