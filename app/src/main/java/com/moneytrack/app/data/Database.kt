package com.moneytrack.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

object Kind {
    const val EXPENSE = "EXPENSE"
    const val CREDIT = "CREDIT"
}

/** A user-defined source: "Metro fee", "Internet bill", "Salary", ... */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val kind: String,                 // Kind.EXPENSE or Kind.CREDIT
    val weeklyLimit: Double? = null,  // null = no limit
    val monthlyLimit: Double? = null,
    val archived: Boolean = false
)

/** One money movement. EXPENSE = money out, CREDIT = money received. */
@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(
        entity = Category::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("categoryId"), Index("dateMillis")]
)
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val amount: Double,
    val categoryId: Long,
    val purpose: String,   // what it was for
    val place: String,     // where spent (expense) / who it came from (credit)
    val dateMillis: Long
)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE archived = 0 ORDER BY name") fun observeActive(): Flow<List<Category>>
    @Query("SELECT * FROM categories") fun observeAll(): Flow<List<Category>>
    @Query("SELECT * FROM categories WHERE id = :id") suspend fun get(id: Long): Category?
    @Query("SELECT COUNT(*) FROM categories") suspend fun count(): Int
    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id") suspend fun usage(id: Long): Int
    @Insert suspend fun insert(c: Category): Long
    @Insert suspend fun insertAll(list: List<Category>)
    @Update suspend fun update(c: Category)
    @Delete suspend fun delete(c: Category)
}

@Dao
interface TxnDao {
    @Query("SELECT * FROM transactions WHERE dateMillis BETWEEN :from AND :to ORDER BY dateMillis DESC, id DESC")
    fun observeRange(from: Long, to: Long): Flow<List<Txn>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC LIMIT :n")
    fun observeRecent(n: Int): Flow<List<Txn>>

    @Query("SELECT COALESCE(SUM(CASE WHEN kind = 'CREDIT' THEN amount ELSE -amount END), 0) FROM transactions")
    fun observeBalance(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE kind = 'EXPENSE' AND categoryId = :cat AND dateMillis BETWEEN :from AND :to")
    suspend fun spent(cat: Long, from: Long, to: Long): Double

    @Query("SELECT * FROM transactions WHERE id = :id") suspend fun get(id: Long): Txn?
    @Insert suspend fun insert(t: Txn): Long
    @Update suspend fun update(t: Txn)
    @Delete suspend fun delete(t: Txn)
}

/**
 * UPGRADE NOTE: when you change an entity, bump `version` and add a Migration
 * in [AppDatabase.build] with .addMigrations(...). Never use destructive migration -
 * it would wipe the user's money history.
 */
@Database(entities = [Category::class, Txn::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun txnDao(): TxnDao

    companion object {
        fun build(ctx: Context): AppDatabase =
            Room.databaseBuilder(ctx, AppDatabase::class.java, "moneytrack.db")
                // .addMigrations(MIGRATION_1_2)   <- future schema upgrades go here
                .build()
    }
}
