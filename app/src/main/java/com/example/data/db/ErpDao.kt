package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeAllUsers(): Flow<List<AppUser>>

    @Query("SELECT * FROM users")
    suspend fun getAllUsersOnce(): List<AppUser>

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getByUsername(username: String): AppUser?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AppUser?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: AppUser): Long

    @Update
    suspend fun update(user: AppUser)

    @Query("UPDATE users SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY id ASC")
    fun observeAll(): Flow<List<Product>>

    @Query("SELECT * FROM products")
    suspend fun getAllOnce(): List<Product>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: Product): Long

    @Update
    suspend fun update(product: Product)

    @Query("UPDATE products SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int

    @Query("SELECT COUNT(*) FROM products WHERE syncStatus = 'PENDING'")
    fun observePendingCount(): Flow<Int>
}

@Dao
interface RawMaterialDao {
    @Query("SELECT * FROM raw_materials ORDER BY id ASC")
    fun observeAll(): Flow<List<RawMaterial>>

    @Query("SELECT * FROM raw_materials")
    suspend fun getAllOnce(): List<RawMaterial>

    @Query("SELECT * FROM raw_materials WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RawMaterial?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(material: RawMaterial): Long

    @Update
    suspend fun update(material: RawMaterial)

    @Query("UPDATE raw_materials SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int
}

@Dao
interface ProductionDao {
    @Query("SELECT * FROM production_batches ORDER BY id DESC")
    fun observeAll(): Flow<List<ProductionBatch>>

    @Query("SELECT * FROM production_batches")
    suspend fun getAllOnce(): List<ProductionBatch>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: ProductionBatch): Long

    @Query("UPDATE production_batches SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int
}

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements ORDER BY id DESC")
    fun observeAll(): Flow<List<StockMovement>>

    @Query("SELECT * FROM stock_movements")
    suspend fun getAllOnce(): List<StockMovement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: StockMovement): Long

    @Query("UPDATE stock_movements SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int
}

@Dao
interface ShowroomDao {
    @Query("SELECT * FROM showroom_transactions ORDER BY id DESC")
    fun observeAll(): Flow<List<ShowroomTransaction>>

    @Query("SELECT * FROM showroom_transactions")
    suspend fun getAllOnce(): List<ShowroomTransaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: ShowroomTransaction): Long

    @Query("UPDATE showroom_transactions SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int
}

@Dao
interface DistributorDao {
    @Query("SELECT * FROM distributors ORDER BY id ASC")
    fun observeDistributors(): Flow<List<Distributor>>

    @Query("SELECT * FROM distributor_transactions ORDER BY id DESC")
    fun observeTransactions(): Flow<List<DistributorTransaction>>

    @Query("SELECT * FROM distributors")
    suspend fun getDistributorsOnce(): List<Distributor>

    @Query("SELECT * FROM distributor_transactions")
    suspend fun getTransactionsOnce(): List<DistributorTransaction>

    @Query("SELECT * FROM distributors WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Distributor?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDistributor(distributor: Distributor): Long

    @Update
    suspend fun updateDistributor(distributor: Distributor)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: DistributorTransaction): Long

    @Query("UPDATE distributor_transactions SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int
}

@Dao
interface TreasuryDao {
    @Query("SELECT * FROM treasury_entries ORDER BY id DESC")
    fun observeAll(): Flow<List<TreasuryEntry>>

    @Query("SELECT * FROM treasury_entries")
    suspend fun getAllOnce(): List<TreasuryEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TreasuryEntry): Long

    @Query("UPDATE treasury_entries SET isApproved = 1, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun approveEntry(id: Long)

    @Query("UPDATE treasury_entries SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int
}

@Dao
interface WorkerDao {
    @Query("SELECT * FROM workers ORDER BY id ASC")
    fun observeWorkers(): Flow<List<Worker>>

    @Query("SELECT * FROM worker_transactions ORDER BY id DESC")
    fun observeTransactions(): Flow<List<WorkerTransaction>>

    @Query("SELECT * FROM workers")
    suspend fun getWorkersOnce(): List<Worker>

    @Query("SELECT * FROM worker_transactions")
    suspend fun getTransactionsOnce(): List<WorkerTransaction>

    @Query("SELECT * FROM workers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Worker?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorker(worker: Worker): Long

    @Update
    suspend fun updateWorker(worker: Worker)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WorkerTransaction): Long

    @Query("UPDATE worker_transactions SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markPendingSynced(): Int
}

@Dao
interface SyncDao {
    @Query("SELECT * FROM sync_conflicts ORDER BY isResolved ASC, id DESC")
    fun observeConflicts(): Flow<List<SyncConflict>>

    @Query("SELECT * FROM audit_logs ORDER BY id DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntry>>

    @Query("SELECT * FROM backup_records ORDER BY id DESC")
    fun observeBackups(): Flow<List<BackupRecord>>

    @Query("SELECT * FROM sync_conflicts")
    suspend fun getConflictsOnce(): List<SyncConflict>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAuditLogsOnce(): List<AuditLogEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConflict(conflict: SyncConflict): Long

    @Query("UPDATE sync_conflicts SET isResolved = 1, resolvedChoice = :choice WHERE id = :id")
    suspend fun resolveConflict(id: Long, choice: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entry: AuditLogEntry): Long

    @Query("UPDATE audit_logs SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markAuditSynced(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackup(record: BackupRecord): Long
}
