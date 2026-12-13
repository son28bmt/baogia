package vn.baogia.trungvit.data

import androidx.room.Entity
import androidx.room.PrimaryKey

data class PriceRow(val size: String, val oldPrice: Int, val newPrice: Int, val newText: String = "")

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val rowsJson: String,
    val note: String
)
