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
private const val DRAFT_VERSION = 3
private val DEFAULT_PRODUCTS = listOf(
    "29.5kg", "vịt 28kg", "vịt 28.5kg", "ác 11.5kg", "lộn", "gà móp vịt móp", "gà Dơ", "vịt 21kg", "vịt 25kg", "vịt 24kg", "ta 19.5kg", "cút", "lộn", "lon 27kg", "lon 26kg", "lon 26kg-rổ", "lon so", "Gà Dơ", "Vịt Dơ", "Vịt Móp", "Ác 14", "Ác 13", "Ác 12", "Ác 11", "Ác 10", "Ác 9", "Ác 8", "Lộn 28", "Lộn 27,5", "Lộn 27", "Lộn 26,5", "Lộn 26", "Muối", "Thảo", "Đỏ 23KG", "Đỏ 22KG", "Đỏ 21KG", "Đỏ 20KG", "Đỏ 19KG", "Đỏ 18KG", "Đỏ 17KG", "Đỏ 16KG", "TA 22KG", "TA 21KG", "TA 20KG", "TA 18KG", "TA 17KG", "TA 16KG", "TA 15KG", "TA 14KG", "Vịt 31kg5", "Vịt 29kg5", "vịt 28kg5", "vịt 26kg5", "vịt 25kg5", "Vịt 23kg", "Vịt 22kg5", "Vịt 22kg", "Vịt 21kg5", "Vịt 21kg", "Vịt 20kg5", "Vịt 19kg5", "Vịt 19kg", "Vịt 18kg5", "Vịt 18kg", "Vịt 24kg", "Vịt 31kg", "Vịt 23Kg5", "Vịt 20 kg", "vịt 30kg", "vịt 29kg", "vịt 27kg", "vịt 26kg", "vịt 25kg"
)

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
    private val _oldPriceDate = MutableStateFlow(System.currentTimeMillis())
    val oldPriceDate: StateFlow<Long> = _oldPriceDate.asStateFlow()
    val availableProducts: List<String> = DEFAULT_PRODUCTS

    init { viewModelScope.launch { dao.observeAll().collect { list -> _quotes.value = list; if (!prefs.contains("oldDate") && list.isNotEmpty()) _oldPriceDate.value = list.first().createdAt } }; loadDraft() }

    private fun displayPrice(value: Int) = if (value == 0) "" else value.toString()
    private fun defaultRows() = emptyList<PriceRow>()
    private fun parseRows(json: String): List<PriceRow> = runCatching {
        val a = JSONArray(json); (0 until a.length()).map { val o = a.getJSONObject(it); val newPrice = o.optInt("new"); PriceRow(o.getString("size"), o.optInt("old"), newPrice, displayPrice(newPrice)) }
    }.getOrDefault(emptyList())
    private fun rowsJson(rows: List<PriceRow>) = JSONArray().apply { rows.forEach { put(JSONObject().put("size", it.size).put("old", it.oldPrice).put("new", it.newPrice)) } }.toString()

    private fun loadDraft() {
        val saved = prefs.getString("rows", null)
        val version = prefs.getInt("version", 0)
        _rows.value = if (version == DRAFT_VERSION && saved != null) parseRows(saved) else defaultRows()
        _note.value = prefs.getString("note", DEFAULT_NOTE) ?: DEFAULT_NOTE
        _draftDate.value = prefs.getLong("date", System.currentTimeMillis())
        _oldPriceDate.value = prefs.getLong("oldDate", System.currentTimeMillis())
    }
    private fun persistDraft() { prefs.edit().putInt("version", DRAFT_VERSION).putString("rows", rowsJson(_rows.value)).putString("note", _note.value).putLong("date", _draftDate.value).putLong("oldDate", _oldPriceDate.value).apply() }
    fun setDraftDate(value: Long) { _draftDate.value = value; persistDraft() }
    fun setOldPriceDate(value: Long) { _oldPriceDate.value = value; persistDraft() }
    fun setLabel(index: Int, value: String) { _rows.value = _rows.value.mapIndexed { i, r -> if (i == index) r.copy(size = value) else r }; persistDraft() }
    fun setPrice(index: Int, value: String) { val number = value.filter { it.isDigit() }.toIntOrNull() ?: 0; _rows.value = _rows.value.mapIndexed { i, r -> if (i == index) r.copy(newPrice = number, newText = value) else r }; persistDraft() }
    fun setNote(value: String) { _note.value = value; persistDraft() }
    fun adjustAll(delta: Int) { _rows.value = _rows.value.map { it.copy(newPrice = (it.newPrice + delta).coerceAtLeast(0)) }; persistDraft() }
    fun addSize(size: String) { val name = size.trim(); if (name.isNotBlank() && _rows.value.none { it.size.equals(name, ignoreCase = true) }) { val old = _quotes.value.firstOrNull()?.let { parseRows(it.rowsJson).find { r -> r.size.equals(name, ignoreCase = true) }?.newPrice } ?: 0; _rows.value += PriceRow(name, old, 0, ""); persistDraft() } }
    fun removeSize(index: Int) { _rows.value = _rows.value.filterIndexed { i, _ -> i != index }; persistDraft() }
    fun saveQuote() { if (_rows.value.none { it.newPrice > 0 }) return; viewModelScope.launch { val savedRows = _rows.value; val savedDate = _draftDate.value; dao.insert(QuoteEntity(createdAt = savedDate, rowsJson = rowsJson(savedRows), note = _note.value)); _rows.value = savedRows.map { it.copy(oldPrice = it.newPrice, newPrice = 0, newText = "") }; _note.value = DEFAULT_NOTE; _oldPriceDate.value = savedDate; _draftDate.value = System.currentTimeMillis(); persistDraft() } }
    fun copyQuote(q: QuoteEntity) { val source = parseRows(q.rowsJson); _rows.value = source.map { it.copy(oldPrice = it.newPrice, newPrice = 0, newText = "") }; _note.value = q.note; _oldPriceDate.value = q.createdAt; _draftDate.value = System.currentTimeMillis(); persistDraft() }
    fun delete(q: QuoteEntity) = viewModelScope.launch { dao.delete(q) }
    fun resetDraft() { _rows.value = (_quotes.value.firstOrNull()?.let { _oldPriceDate.value = it.createdAt; parseRows(it.rowsJson).map { r -> r.copy(oldPrice = r.newPrice, newPrice = 0, newText = "") } } ?: defaultRows()); _note.value = DEFAULT_NOTE; _draftDate.value = System.currentTimeMillis(); persistDraft() }
    suspend fun backupJson(): String { val all = dao.observeAll().first(); return JSONArray().apply { all.forEach { put(JSONObject().put("createdAt", it.createdAt).put("rows", JSONArray(it.rowsJson)).put("note", it.note)) } }.toString(2) }
    fun restoreJson(json: String) { viewModelScope.launch { val a = JSONArray(json); val list = (0 until a.length()).map { val o = a.getJSONObject(it); QuoteEntity(createdAt = o.getLong("createdAt"), rowsJson = o.getJSONArray("rows").toString(), note = o.optString("note", DEFAULT_NOTE)) }; dao.deleteAll(); dao.insertAll(list); resetDraft() } }
}
