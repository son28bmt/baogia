package vn.baogia.trungvit

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import vn.baogia.trungvit.data.*

private const val DEFAULT_NOTE = "Trứng dơ, ướt trừ 200đ kính báo"
private val DEFAULT_SIZES = listOf("17", "18", "19", "20", "21", "22", "23", "24")

class QuoteViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).quoteDao()
    private val prefs = app.getSharedPreferences("draft", Context.MODE_PRIVATE)
    private val _quotes = MutableStateFlow<List<QuoteEntity>>(emptyList())
    val quotes: StateFlow<List<QuoteEntity>> = _quotes.asStateFlow()
    private val _rows = MutableStateFlow<List<PriceRow>>(emptyList())
    val rows: StateFlow<List<PriceRow>> = _rows.asStateFlow()
    private val _note = MutableStateFlow(DEFAULT_NOTE)
    val note: StateFlow<String> = _note.asStateFlow()
    private val _draftDate = MutableStateFlow(System.currentTimeMillis())
    val draftDate: StateFlow<Long> = _draftDate.asStateFlow()

    init { viewModelScope.launch { dao.observeAll().collect { _quotes.value = it } }; loadDraft() }

    private fun parseRows(json: String): List<PriceRow> = runCatching {
        val a = JSONArray(json); (0 until a.length()).map { val o = a.getJSONObject(it); PriceRow(o.getString("size"), o.optInt("old"), o.optInt("new")) }
    }.getOrDefault(emptyList())
    private fun rowsJson(rows: List<PriceRow>) = JSONArray().apply { rows.forEach { put(JSONObject().put("size", it.size).put("old", it.oldPrice).put("new", it.newPrice)) } }.toString()

    private fun loadDraft() {
        val saved = prefs.getString("rows", null)
        _rows.value = if (saved != null) parseRows(saved) else DEFAULT_SIZES.map { PriceRow(it, 0, 0) }
        _note.value = prefs.getString("note", DEFAULT_NOTE) ?: DEFAULT_NOTE
        _draftDate.value = prefs.getLong("date", System.currentTimeMillis())
    }
    private fun persistDraft() { prefs.edit().putString("rows", rowsJson(_rows.value)).putString("note", _note.value).putLong("date", _draftDate.value).apply() }
    fun setPrice(index: Int, value: String) { val parsed = value.trim().replace(',', '.').toDoubleOrNull(); val number = if (parsed == null) 0 else if (parsed < 1000) (parsed * 1000).toInt() else parsed.toInt(); _rows.value = _rows.value.mapIndexed { i, r -> if (i == index) r.copy(newPrice = number) else r }; persistDraft() }
    fun setNote(value: String) { _note.value = value; persistDraft() }
    fun adjustAll(delta: Int) { _rows.value = _rows.value.map { it.copy(newPrice = (it.newPrice + delta).coerceAtLeast(0)) }; persistDraft() }
    fun addSize(size: String) { if (size.isNotBlank() && _rows.value.none { it.size == size.trim() }) { val old = _quotes.value.firstOrNull()?.let { parseRows(it.rowsJson).find { r -> r.size == size.trim() }?.newPrice } ?: 0; _rows.value += PriceRow(size.trim(), old, old); persistDraft() } }
    fun removeSize(index: Int) { _rows.value = _rows.value.filterIndexed { i, _ -> i != index }; persistDraft() }
    fun saveQuote() { if (_rows.value.none { it.newPrice > 0 }) return; viewModelScope.launch { val savedRows = _rows.value; dao.insert(QuoteEntity(createdAt = _draftDate.value, rowsJson = rowsJson(savedRows), note = _note.value)); _rows.value = savedRows.map { it.copy(oldPrice = it.newPrice, newPrice = 0) }; _note.value = DEFAULT_NOTE; _draftDate.value = System.currentTimeMillis(); persistDraft() } }
    fun copyQuote(q: QuoteEntity) { val source = parseRows(q.rowsJson); _rows.value = source.map { it.copy(oldPrice = it.newPrice, newPrice = 0) }; _note.value = q.note; _draftDate.value = System.currentTimeMillis(); persistDraft() }
    fun delete(q: QuoteEntity) = viewModelScope.launch { dao.delete(q) }
    fun resetDraft() { _rows.value = (_quotes.value.firstOrNull()?.let { parseRows(it.rowsJson).map { r -> r.copy(oldPrice = r.newPrice, newPrice = 0) } } ?: DEFAULT_SIZES.map { PriceRow(it, 0, 0) }); _note.value = DEFAULT_NOTE; _draftDate.value = System.currentTimeMillis(); persistDraft() }
    suspend fun backupJson(): String { val all = dao.observeAll().first(); return JSONArray().apply { all.forEach { put(JSONObject().put("createdAt", it.createdAt).put("rows", JSONArray(it.rowsJson)).put("note", it.note)) } }.toString(2) }
    fun restoreJson(json: String) { viewModelScope.launch { val a = JSONArray(json); val list = (0 until a.length()).map { val o = a.getJSONObject(it); QuoteEntity(createdAt = o.getLong("createdAt"), rowsJson = o.getJSONArray("rows").toString(), note = o.optString("note", DEFAULT_NOTE)) }; dao.deleteAll(); dao.insertAll(list); resetDraft() } }
}
