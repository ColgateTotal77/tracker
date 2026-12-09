package com.colgateTotal77.tracker.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.RenameTable
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL
import com.colgateTotal77.tracker.core.database.exchange.ExchangeDao
import com.colgateTotal77.tracker.core.database.exchange.ExchangeEntity
import com.colgateTotal77.tracker.core.database.market.MarketDao
import com.colgateTotal77.tracker.core.database.market.MarketEntity
import com.colgateTotal77.tracker.core.database.market_tins.MarketTinDao
import com.colgateTotal77.tracker.core.database.market_tins.MarketTinEntity
import com.colgateTotal77.tracker.core.database.product.ProductDao
import com.colgateTotal77.tracker.core.database.product.ProductEntity
import com.colgateTotal77.tracker.core.database.expense.ExpenseDao
import com.colgateTotal77.tracker.core.database.expense.ExpenseEntity
import com.colgateTotal77.tracker.core.database.expense_product.ExpenseProductDao
import com.colgateTotal77.tracker.core.database.expense_product.ExpenseProductEntity
import com.colgateTotal77.tracker.core.database.income.IncomeDao
import com.colgateTotal77.tracker.core.database.income.IncomeEntity
import com.colgateTotal77.tracker.core.database.operation.OperationDao
import com.colgateTotal77.tracker.core.database.product_alias.ProductAliasDao
import com.colgateTotal77.tracker.core.database.product_alias.ProductAliasEntity
import com.colgateTotal77.tracker.core.enums.getPackData
import com.colgateTotal77.tracker.core.enums.isWeight

@Database(
    entities = [
        ExpenseEntity::class,
        MarketEntity::class,
        MarketTinEntity::class,
        ProductEntity::class,
        ExpenseProductEntity::class,
        IncomeEntity::class,
        ExchangeEntity::class,
        ProductAliasEntity::class
    ],
    version = 1,
    autoMigrations = [],
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun marketDao(): MarketDao
    abstract fun marketTinDao(): MarketTinDao
    abstract fun productDao(): ProductDao
    abstract fun expenseProductDao(): ExpenseProductDao
    abstract fun incomeDao(): IncomeDao
    abstract fun operationDao(): OperationDao
    abstract fun exchangeDao(): ExchangeDao
    abstract fun productAliasDao(): ProductAliasDao


    companion object {
        private val TRIGGERS = listOf(
            "update_after_expense_update" to """
                CREATE TRIGGER update_after_expense_update
                AFTER UPDATE OF date, marketId ON expenses
                WHEN OLD.date != NEW.date OR OLD.marketId IS NOT NEW.marketId
                BEGIN
                    UPDATE markets SET
                        lastVisited = COALESCE((SELECT e.date FROM expenses e
                                     WHERE e.marketId = markets.id
                                     ORDER BY e.date DESC LIMIT 1), -1),
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id IN (OLD.marketId, NEW.marketId);
                    
                    UPDATE products SET
                        lastPrice = COALESCE((SELECT ep.unitPriceMinor FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = products.id
                                     ORDER BY e.date DESC LIMIT 1), lastPrice),
                        lastBought = COALESCE((SELECT MAX(e.date) FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = products.id), -1),
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id IN (SELECT productId FROM expense_products WHERE expenseId = NEW.id);
                END;
            """.trimIndent(),

            "update_market_after_expense_creation" to """
                CREATE TRIGGER update_market_after_expense_creation
                AFTER INSERT ON expenses
                BEGIN
                    UPDATE markets
                    SET
                        lastVisited = NEW.date,
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id = NEW.marketId AND (lastVisited IS NULL OR lastVisited < NEW.date);
                END;
            """.trimIndent(),

            "update_market_after_expense_delete" to """
                CREATE TRIGGER update_market_after_expense_delete
                AFTER DELETE ON expenses
                BEGIN
                    UPDATE markets SET
                        lastVisited = COALESCE((SELECT e.date FROM expenses e
                                     WHERE e.marketId = markets.id
                                     ORDER BY e.date DESC LIMIT 1), -1),
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id = OLD.marketId;
                END;
            """.trimIndent(),
            
            "update_product_after_expense_product_creation" to """
                CREATE TRIGGER update_product_after_expense_product_creation
                AFTER INSERT ON expense_products
                BEGIN
                    UPDATE products
                    SET
                        lastPrice = COALESCE((SELECT ep.unitPriceMinor FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = products.id
                                     ORDER BY e.date DESC LIMIT 1), lastPrice),
                        lastBought = COALESCE((SELECT MAX(e.date) FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = products.id), -1),         
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id = NEW.productId;
                END;
            """.trimIndent(),

            "update_product_after_expense_product_update" to """
                CREATE TRIGGER update_product_after_expense_product_update
                AFTER UPDATE OF unitPriceMinor, productId, quantity ON expense_products
                WHEN OLD.unitPriceMinor != NEW.unitPriceMinor OR OLD.productId != NEW.productId OR OLD.quantity != NEW.quantity
                BEGIN
                    UPDATE products SET
                        lastPrice = COALESCE((SELECT ep.unitPriceMinor FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = products.id
                                     ORDER BY e.date DESC LIMIT 1), lastPrice),
                        lastBought = COALESCE((SELECT MAX(e.date) FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = products.id), -1),
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id IN (OLD.productId, NEW.productId);
                END;
            """.trimIndent(),

            "update_product_after_expense_product_delete" to """
                CREATE TRIGGER update_product_after_expense_product_delete
                AFTER DELETE ON expense_products
                BEGIN
                    UPDATE products SET
                        lastPrice = COALESCE((SELECT ep.unitPriceMinor FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = OLD.productId
                                     ORDER BY e.date DESC LIMIT 1), lastPrice),
                        lastBought = COALESCE((SELECT MAX(e.date) FROM expense_products ep
                                     JOIN expenses e ON e.id = ep.expenseId
                                     WHERE ep.productId = products.id), -1),
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id = OLD.productId;
                END;
            """.trimIndent(),

            "update_expense_after_expense_product_update" to """
                CREATE TRIGGER update_expense_after_expense_product_update
                AFTER UPDATE OF totalMinor, expenseId ON expense_products
                BEGIN
                    UPDATE expenses SET
                        amountMinor = amountMinor - OLD.totalMinor,
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id = OLD.expenseId;
                    UPDATE expenses SET
                        amountMinor = amountMinor + NEW.totalMinor,
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id = NEW.expenseId;
                END;
            """.trimIndent(),

            "update_expense_after_expense_product_delete" to """
                CREATE TRIGGER update_expense_after_expense_product_delete
                AFTER DELETE ON expense_products
                BEGIN
                    UPDATE expenses SET
                        amountMinor = amountMinor - OLD.totalMinor,
                        updatedAt = (strftime('%s','now') * 1000)
                    WHERE id = OLD.expenseId;
                END;
            """.trimIndent(),
        )

        private val MULTIPLE_WHITESPACES = Regex("""\s+""")

        val CALLBACK = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)

                //TODO only for dev, in prod use IF NOT EXISTS
                for ((name, createSql) in TRIGGERS) {
                    db.execSQL("DROP TRIGGER IF EXISTS `$name`")
                    db.execSQL(createSql)
                }
            }
        }
    }
}
