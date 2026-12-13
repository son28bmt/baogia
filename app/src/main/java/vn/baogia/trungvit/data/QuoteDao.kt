package vn.baogia.trungvit.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes ORDER BY createdAt DESC") fun observeAll(): Flow<List<QuoteEntity>>
    @Insert suspend fun insert(quote: QuoteEntity): Long
    @Delete suspend fun delete(quote: QuoteEntity)
    @Query("DELETE FROM quotes") suspend fun deleteAll()
    @Insert suspend fun insertAll(quotes: List<QuoteEntity>)
}
