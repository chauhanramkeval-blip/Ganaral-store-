package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Database(
    entities = [
        ProductEntity::class,
        CustomerEntity::class,
        KhataTransactionEntity::class,
        SaleInvoiceEntity::class,
        SaleLineItemEntity::class,
        CustomerOrderEntity::class,
        UserEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun saleDao(): SaleDao
    abstract fun orderDao(): OrderDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `users` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uid` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `mobile` TEXT NOT NULL,
                        `countryCode` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `shopName` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `passwordSalt` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `lastLoginAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_mobile` ON `users` (`mobile`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_uid` ON `users` (`uid`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sale_invoices` ADD COLUMN `customerMobile` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `sale_invoices` ADD COLUMN `customerAddress` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `email` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `isEmailVerified` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("DROP INDEX IF EXISTS `index_users_mobile`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_users_mobile` ON `users` (`mobile`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `imageUri` TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kiranapro_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(SeedCallback(context.applicationContext))
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class SeedCallback(private val appContext: Context) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    val database = getInstance(appContext)
                    seedInitialData(database)
                }
            }
        }

        suspend fun seedInitialData(db: AppDatabase) {
            val now = System.currentTimeMillis()
            fun daysFromNow(days: Long): Long = now + TimeUnit.DAYS.toMillis(days)
            fun daysAgo(days: Long): Long = now - TimeUnit.DAYS.toMillis(days)

            val products = listOf(
                // Atta/Dal
                ProductEntity(1, "AD01", "8901725121011", "Aashirvaad Shudh Chakki Atta (5kg)", "आशीर्वाद शुद्ध चक्की आटा (5 किलो)", "Atta/Dal", "Pcs", 218.0, 245.0, 0.0, 18.0, 6.0, daysFromNow(140)),
                ProductEntity(2, "AD02", "8904004400102", "Loose Sharbati Wheat Atta", "खुला शरबती गेहूं आटा", "Atta/Dal", "Kg", 34.0, 42.0, 0.0, 65.0, 20.0, daysFromNow(90)),
                ProductEntity(3, "AD03", "8904004400103", "Toor Dal (Arhar) Loose", "तुअर दाल (अरहर) खुली", "Atta/Dal", "Kg", 132.0, 158.0, 0.0, 8.5, 12.0, daysFromNow(180)), // Low Stock
                ProductEntity(4, "AD04", "8904004400104", "India Gate Basmati Rice", "इंडिया गेट बासमती चावल", "Atta/Dal", "Kg", 88.0, 112.0, 5.0, 42.0, 15.0, daysFromNow(240)),
                ProductEntity(5, "AD05", "8904004400105", "Chana Dal Premium", "चना दाल प्रीमियम", "Atta/Dal", "Kg", 74.0, 92.0, 0.0, 26.0, 10.0, daysFromNow(120)),
                // Oil/Spices
                ProductEntity(6, "OS01", "8901396112016", "Fortune Kachi Ghani Mustard Oil", "फॉर्च्यून कच्ची घानी सरसों तेल", "Oil/Spices", "Litre", 142.0, 165.0, 5.0, 24.0, 8.0, daysFromNow(160)),
                ProductEntity(7, "OS02", "8901063162013", "Tata Salt Iodised (1kg)", "टाटा नमक आयोडीनयुक्त (1 किलो)", "Oil/Spices", "Pcs", 22.0, 28.0, 0.0, 5.0, 15.0, daysFromNow(360)), // Low Stock
                ProductEntity(8, "OS03", "8901725122025", "MDH Haldi Powder (200g)", "एमडीएच हल्दी पाउडर (200 ग्राम)", "Oil/Spices", "Pcs", 54.0, 68.0, 5.0, 14.0, 6.0, daysFromNow(12)), // Expiring Soon
                ProductEntity(9, "OS04", "8901725122032", "Loose Pure Sugar (Cheeni)", "खुली शुद्ध चीनी", "Oil/Spices", "Kg", 39.0, 46.0, 5.0, 55.0, 20.0, daysFromNow(300)),
                ProductEntity(10, "OS05", "8901725122049", "Everest Garam Masala (100g)", "एवरेस्ट गरम मसाला (100 ग्राम)", "Oil/Spices", "Pcs", 72.0, 88.0, 5.0, 11.0, 5.0, daysFromNow(190)),
                // Snacks
                ProductEntity(11, "SN01", "8901063010123", "Parle-G Gold Biscuits", "पारले-जी गोल्ड बिस्किट", "Snacks", "Pcs", 8.0, 10.0, 18.0, 72.0, 24.0, daysFromNow(110)),
                ProductEntity(12, "SN02", "8901058852028", "Maggi 2-Minute Noodles (4-Pack)", "मैगी नूडल्स (4-पैक)", "Snacks", "Pcs", 48.0, 56.0, 12.0, 4.0, 10.0, daysFromNow(85)), // Low Stock
                ProductEntity(13, "SN03", "8904063201010", "Haldiram Aloo Bhujia (400g)", "हल्दीराम आलू भुजिया (400 ग्राम)", "Snacks", "Pcs", 86.0, 108.0, 12.0, 16.0, 6.0, daysFromNow(9)), // Expiring Soon
                ProductEntity(14, "SN04", "8901491101812", "Lay's Classic Salted (50g)", "लेज़ क्लासिक साल्टेड (50 ग्राम)", "Snacks", "Pcs", 16.0, 20.0, 12.0, 34.0, 12.0, daysFromNow(75)),
                // Personal Care
                ProductEntity(15, "PC01", "8901030824015", "Lifebuoy Total Soap (4x125g)", "लाइफबॉय साबुन (4 पैक)", "Personal Care", "Pcs", 108.0, 132.0, 18.0, 12.0, 5.0, daysFromNow(400)),
                ProductEntity(16, "PC02", "8901314010315", "Colgate Strong Teeth (200g)", "कोलगेट स्ट्रॉन्ग टीथ (200 ग्राम)", "Personal Care", "Pcs", 92.0, 118.0, 18.0, 15.0, 6.0, daysFromNow(280)),
                // Dairy
                ProductEntity(17, "DY01", "8901262010023", "Amul Taaza Toned Milk (1L)", "अमूल ताज़ा दूध (1 लीटर)", "Dairy", "Litre", 62.0, 72.0, 0.0, 22.0, 8.0, daysFromNow(4)), // Expiring Soon
                ProductEntity(18, "DY02", "8901262150118", "Amul Pasteurised Butter (500g)", "अमूल मक्खन (500 ग्राम)", "Dairy", "Pcs", 252.0, 285.0, 12.0, 9.0, 4.0, daysFromNow(32))
            )
            db.productDao().insertProducts(products)

            // Seed Khata Customers
            val customers = listOf(
                CustomerEntity(1, "Ramesh Sharma", "9876501122", "Lane 3, Gandhi Nagar", 1450.0, daysAgo(25)),
                CustomerEntity(2, "Sunita Verma", "9811223344", "House 12, Shastri Park", 680.0, daysAgo(18)),
                CustomerEntity(3, "Vikash Gupta", "9717008899", "Shop 4, Station Road", 0.0, daysAgo(40)),
                CustomerEntity(4, "Anita Devi", "9899445566", "B-24, Patel Colony", 2120.0, daysAgo(12))
            )
            db.customerDao().insertCustomers(customers)

            val txs = listOf(
                KhataTransactionEntity(customerId = 1, type = "CREDIT", amount = 1950.0, note = "Monthly ration bill #INV-1001", timestamp = daysAgo(10)),
                KhataTransactionEntity(customerId = 1, type = "PAYMENT", amount = 500.0, note = "Cash received", timestamp = daysAgo(3)),
                KhataTransactionEntity(customerId = 2, type = "CREDIT", amount = 680.0, note = "Atta, Dal & Mustard Oil", timestamp = daysAgo(5)),
                KhataTransactionEntity(customerId = 3, type = "CREDIT", amount = 850.0, note = "Snacks & Dairy order", timestamp = daysAgo(9)),
                KhataTransactionEntity(customerId = 3, type = "PAYMENT", amount = 850.0, note = "Full UPI settlement", timestamp = daysAgo(2)),
                KhataTransactionEntity(customerId = 4, type = "CREDIT", amount = 2120.0, note = "Festival grocery stock", timestamp = daysAgo(4))
            )
            db.customerDao().insertTransactions(txs)

            // Seed sample sales invoices for Analytics & Top Selling Items
            val inv1Id = db.saleDao().insertInvoice(
                SaleInvoiceEntity(
                    invoiceNumber = "INV-1001",
                    timestamp = daysAgo(0),
                    customerId = null,
                    customerName = "Walk-in Customer",
                    subtotal = 589.0,
                    gstAmount = 16.9,
                    discount = 0.0,
                    grandTotal = 605.9,
                    totalCost = 502.0,
                    paymentMode = "UPI",
                    isGstBill = true
                )
            )
            db.saleDao().insertLineItems(
                listOf(
                    SaleLineItemEntity(invoiceId = inv1Id, productId = 1, productNameEn = "Aashirvaad Shudh Chakki Atta (5kg)", productNameHi = "आशीर्वाद शुद्ध चक्की आटा (5 किलो)", unit = "Pcs", quantity = 1.0, unitPrice = 245.0, purchasePrice = 218.0, gstPercent = 0.0, lineTotal = 245.0),
                    SaleLineItemEntity(invoiceId = inv1Id, productId = 6, productNameEn = "Fortune Kachi Ghani Mustard Oil", productNameHi = "फॉर्च्यून कच्ची घानी सरसों तेल", unit = "Litre", quantity = 1.0, unitPrice = 165.0, purchasePrice = 142.0, gstPercent = 5.0, lineTotal = 165.0),
                    SaleLineItemEntity(invoiceId = inv1Id, productId = 17, productNameEn = "Amul Taaza Toned Milk (1L)", productNameHi = "अमूल ताज़ा दूध (1 लीटर)", unit = "Litre", quantity = 2.0, unitPrice = 72.0, purchasePrice = 62.0, gstPercent = 0.0, lineTotal = 144.0)
                )
            )

            val inv2Id = db.saleDao().insertInvoice(
                SaleInvoiceEntity(
                    invoiceNumber = "INV-1002",
                    timestamp = daysAgo(0),
                    customerId = 1,
                    customerName = "Ramesh Sharma",
                    customerMobile = "9876501122",
                    customerAddress = "Lane 3, Gandhi Nagar",
                    subtotal = 418.0,
                    gstAmount = 0.0,
                    discount = 8.0,
                    grandTotal = 410.0,
                    totalCost = 344.0,
                    paymentMode = "CASH",
                    isGstBill = false
                )
            )
            db.saleDao().insertLineItems(
                listOf(
                    SaleLineItemEntity(invoiceId = inv2Id, productId = 3, productNameEn = "Toor Dal (Arhar) Loose", productNameHi = "तुअर दाल (अरहर) खुली", unit = "Kg", quantity = 1.5, unitPrice = 158.0, purchasePrice = 132.0, gstPercent = 0.0, lineTotal = 237.0),
                    SaleLineItemEntity(invoiceId = inv2Id, productId = 4, productNameEn = "India Gate Basmati Rice", productNameHi = "इंडिया गेट बासमती चावल", unit = "Kg", quantity = 1.5, unitPrice = 112.0, purchasePrice = 88.0, gstPercent = 5.0, lineTotal = 168.0)
                )
            )

            val inv3Id = db.saleDao().insertInvoice(
                SaleInvoiceEntity(
                    invoiceNumber = "INV-1003",
                    timestamp = daysAgo(3),
                    customerId = null,
                    customerName = "Walk-in Customer",
                    subtotal = 740.0,
                    gstAmount = 52.0,
                    discount = 0.0,
                    grandTotal = 792.0,
                    totalCost = 625.0,
                    paymentMode = "UPI",
                    isGstBill = true
                )
            )
            db.saleDao().insertLineItems(
                listOf(
                    SaleLineItemEntity(invoiceId = inv3Id, productId = 18, productNameEn = "Amul Pasteurised Butter (500g)", productNameHi = "अमूल मक्खन (500 ग्राम)", unit = "Pcs", quantity = 2.0, unitPrice = 285.0, purchasePrice = 252.0, gstPercent = 12.0, lineTotal = 570.0),
                    SaleLineItemEntity(invoiceId = inv3Id, productId = 13, productNameEn = "Haldiram Aloo Bhujia (400g)", productNameHi = "हल्दीराम आलू भुजिया (400 ग्राम)", unit = "Pcs", quantity = 1.0, unitPrice = 108.0, purchasePrice = 86.0, gstPercent = 12.0, lineTotal = 108.0)
                )
            )

            // Seed one sample incoming customer order
            db.orderDao().insertOrder(
                CustomerOrderEntity(
                    orderNumber = "ORD-201",
                    customerName = "Priya Nair",
                    mobile = "9820112233",
                    address = "Flat 302, Green View Apt",
                    deliveryType = "DELIVERY",
                    paymentMethod = "COD",
                    status = "PENDING",
                    itemsJson = """[{"productId":1,"nameEn":"Aashirvaad Shudh Chakki Atta (5kg)","nameHi":"आशीर्वाद शुद्ध चक्की आटा (5 किलो)","unit":"Pcs","qty":1.0,"price":245.0},{"productId":6,"nameEn":"Fortune Kachi Ghani Mustard Oil","nameHi":"फॉर्च्यून कच्ची घानी सरसों तेल","unit":"Litre","qty":2.0,"price":165.0},{"productId":17,"nameEn":"Amul Taaza Toned Milk (1L)","nameHi":"अमूल ताज़ा दूध (1 लीटर)","unit":"Litre","qty":2.0,"price":72.0}]""",
                    totalAmount = 719.0,
                    parchhiImagePath = null,
                    notes = "Please send fresh milk pouch.",
                    createdAt = daysAgo(0)
                )
            )
        }
    }
}
