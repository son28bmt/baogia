package vn.baogia.trungvit

import android.app.DatePickerDialog
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import vn.baogia.trungvit.data.*
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private val Green = Color(0xFF116B5A); private val Cream = Color(0xFFF6F8F5)
private val money = NumberFormat.getIntegerInstance(Locale("vi", "VN"))
private fun money(n: Int) = if (n == 0) "—" else money.format(n) + " đ"
private fun priceK(n: Int) = if (n == 0) "" else n.toString()
private fun date(t: Long) = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(t))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Green, background = Cream)) { BaoGiaApp() } } }
}

@Composable fun BaoGiaApp(vm: QuoteViewModel = viewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(bottomBar = { NavigationBar(containerColor = Color.White) { NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Edit, null) }, label = { Text("Báo giá mới") }); NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.History, null) }, label = { Text("Lịch sử") }); NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Cài đặt") }) } }) { pad -> Box(Modifier.padding(pad).fillMaxSize()) { when (tab) { 0 -> EditorScreen(vm); 1 -> HistoryScreen(vm); else -> SettingsScreen(vm) } } }
}

@Composable private fun Header(title: String, subtitle: String? = null) { Column(Modifier.fillMaxWidth().background(Green).padding(horizontal = 20.dp, vertical = 18.dp)) { Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold); subtitle?.let { Text(it, color = Color.White.copy(.8f), fontSize = 15.sp) } } }
@Composable private fun EditorHeader() { Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF008F6C), Color(0xFF006B56)))).padding(start = 8.dp, end = 20.dp, top = 16.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.ArrowBack, null, tint = Color.White, modifier = Modifier.size(34.dp)); Spacer(Modifier.width(12.dp)); Column { Text("Báo giá trứng vịt", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold); Text("Sửa giá rồi bấm Lưu & gửi cho khách", color = Color.White.copy(.9f), fontSize = 15.sp) } } }

@Composable private fun EditorScreen(vm: QuoteViewModel) {
    val rows by vm.rows.collectAsState(); val note by vm.note.collectAsState(); val draftDate by vm.draftDate.collectAsState(); val oldPriceDate by vm.oldPriceDate.collectAsState(); val ctx = LocalContext.current; var showPicker by remember { mutableStateOf(false) }; var showNewProduct by remember { mutableStateOf(false) }
    val share = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    Column(Modifier.fillMaxSize().background(Cream)) {
        EditorHeader()
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            item { Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.CalendarMonth, null, tint = Green, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(8.dp)); Text("Ngày ${date(System.currentTimeMillis())}", fontSize = 18.sp, fontWeight = FontWeight.Bold) }; Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onClick = { vm.adjustAll(-100) }, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)) { Text("−100", fontSize = 16.sp) }; Button(onClick = { vm.adjustAll(100) }, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)) { Text("+100", fontSize = 16.sp) } } } } }
            item { PriceTable(rows, vm::setLabel, vm::setPrice, vm::removeSize, oldPriceDate, draftDate, { showDatePicker(ctx, oldPriceDate, vm::setOldPriceDate) }, { showDatePicker(ctx, draftDate, vm::setDraftDate) }) }
            item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F7EE)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Lightbulb, null, tint = Green, modifier = Modifier.size(30.dp)); Spacer(Modifier.width(10.dp)); Text("Nhập giá mới cho các mặt hàng cần điều chỉnh, sau đó bấm Lưu hoặc Lưu & gửi.", color = Color(0xFF164D3D), fontSize = 15.sp) } } }
            item { OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Thêm sản phẩm", fontSize = 17.sp) } }
            item { Text("Ghi chú cuối", fontWeight = FontWeight.Bold, fontSize = 17.sp); OutlinedTextField(value = note, onValueChange = vm::setNote, modifier = Modifier.fillMaxWidth(), minLines = 2, textStyle = LocalTextStyle.current.copy(fontSize = 17.sp)) }
            item { QuotePreview(rows, note) }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { vm.saveQuote() }, enabled = rows.any { it.newPrice > 0 }, modifier = Modifier.weight(0.8f).height(58.dp), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(6.dp)); Text("Lưu", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            Button(onClick = { vm.saveQuote(); exportPng(ctx, rows, note, oldPriceDate, draftDate)?.let { share.launch(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, it); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, "Gửi báo giá")) } }, enabled = rows.any { it.newPrice > 0 }, modifier = Modifier.weight(1.2f).height(58.dp), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(6.dp)); Text("Lưu & gửi", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        }
    }
    if (showPicker) { AlertDialog(onDismissRequest = { showPicker = false }, title = { Text("Chọn sản phẩm") }, text = { LazyColumn(Modifier.heightIn(max = 420.dp)) { items(vm.availableProducts) { product -> TextButton(onClick = { vm.addSize(product); showPicker = false }, modifier = Modifier.fillMaxWidth()) { Text(product, modifier = Modifier.fillMaxWidth(), fontSize = 17.sp) } } } }, confirmButton = { TextButton(onClick = { showPicker = false; showNewProduct = true }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Thêm mới") } }, dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Hủy") } }) }
    if (showNewProduct) { var productName by remember { mutableStateOf("") }; AlertDialog(onDismissRequest = { showNewProduct = false }, title = { Text("Thêm sản phẩm mới") }, text = { OutlinedTextField(value = productName, onValueChange = { productName = it }, label = { Text("Tên sản phẩm") }, singleLine = true) }, confirmButton = { TextButton(onClick = { vm.addSize(productName); showNewProduct = false }) { Text("Thêm") } }, dismissButton = { TextButton(onClick = { showNewProduct = false }) { Text("Hủy") } }) }
}

private fun showDatePicker(ctx: Context, value: Long, onSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = value }
    DatePickerDialog(ctx, { _, year, month, day ->
        onSelected(Calendar.getInstance().apply { set(year, month, day, 12, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis)
    }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
}

@Composable private fun PriceTable(rows: List<PriceRow>, setLabel: (Int, String) -> Unit, setPrice: (Int, String) -> Unit, remove: (Int) -> Unit, oldDate: Long, newDate: Long, editOldDate: () -> Unit, editNewDate: () -> Unit) {
    val grid = Color(0xFFD0D5D2)
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp).border(1.dp, grid, RoundedCornerShape(10.dp))) {
            Row(Modifier.fillMaxWidth().background(Color(0xFFE8F5EC)).heightIn(min = 68.dp)) {
                Text("TÊN SẢN PHẨM", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1.25f).padding(horizontal = 10.dp, vertical = 12.dp).align(Alignment.CenterVertically))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 8.dp)) { Text("ĐƠN GIÁ CŨ", fontWeight = FontWeight.Bold, fontSize = 14.sp); TextButton(onClick = editOldDate, contentPadding = PaddingValues(0.dp)) { Text(date(oldDate), fontSize = 12.sp, color = Color.Gray) } }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 8.dp)) { Text("ĐƠN GIÁ MỚI", fontWeight = FontWeight.Bold, fontSize = 14.sp); TextButton(onClick = editNewDate, contentPadding = PaddingValues(0.dp)) { Text(date(newDate), fontSize = 12.sp, color = Color.Gray) } }
                Text("TĂNG/GIẢM", fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(58.dp).align(Alignment.CenterVertically), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.width(42.dp))
            }
            rows.forEachIndexed { i, r ->
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).border(0.5.dp, grid), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = r.size, onValueChange = { setLabel(i, it) }, singleLine = true, modifier = Modifier.weight(1.25f).padding(4.dp), textStyle = LocalTextStyle.current.copy(fontSize = 15.sp), placeholder = { Text("Tên") })
                    Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) { Text(priceK(r.oldPrice), fontSize = 16.sp, fontWeight = FontWeight.Medium) }
                    OutlinedTextField(value = r.newText, onValueChange = { setPrice(i, it) }, placeholder = { Text("Nhập giá") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f).padding(4.dp), textStyle = LocalTextStyle.current.copy(fontSize = 16.sp))
                    Text(delta(r), color = if (r.newPrice >= r.oldPrice) Green else Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(58.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    IconButton(onClick = { remove(i) }, modifier = Modifier.width(42.dp)) { Icon(Icons.Default.Close, "Xóa sản phẩm", tint = Color(0xFF7A7F7C)) }
                }
            }
        }
    }
}
private fun delta(r: PriceRow) = if (r.newPrice == 0 || r.oldPrice == 0) "—" else (if (r.newPrice - r.oldPrice > 0) "+" else "−") + priceK(kotlin.math.abs(r.newPrice - r.oldPrice)) + " đ"

private fun rowsFromJson(json: String): List<PriceRow> = runCatching {
    val a = org.json.JSONArray(json)
    (0 until a.length()).map { i ->
        val o = a.getJSONObject(i)
        val price = o.optInt("new")
        PriceRow(o.optString("size"), o.optInt("old"), price, price.takeIf { it > 0 }?.toString() ?: "")
    }
}.getOrDefault(emptyList())

@Composable private fun QuotePreview(rows: List<PriceRow>, note: String) { Card(colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp)) { Text("XEM TRƯỚC BÁO GIÁ", color = Green, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); Text("BẢNG GIÁ TRỨNG VỊT", fontSize = 21.sp, fontWeight = FontWeight.Bold); rows.forEach { Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(it.size); Text(priceK(it.newPrice), fontWeight = FontWeight.Bold) } }; HorizontalDivider(Modifier.padding(vertical = 8.dp)); Text(note, fontSize = 14.sp, color = Color.DarkGray) } } }

@Composable private fun HistoryScreen(vm: QuoteViewModel) {
    val quotes by vm.quotes.collectAsState(); val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val share = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}; var confirm by remember { mutableStateOf<QuoteEntity?>(null) }; var from by remember { mutableStateOf(0L) }; var to by remember { mutableStateOf(Long.MAX_VALUE) }; var filter by remember { mutableStateOf("") }
    val filtered = quotes.filter { it.createdAt in from..to && (filter.isBlank() || date(it.createdAt).contains(filter)) }
    Column(Modifier.fillMaxSize().background(Cream)) { Header("Lịch sử báo giá", "Đã lưu ${quotes.size} báo giá trên máy này")
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { OutlinedTextField(value = filter, onValueChange = { filter = it }, label = { Text("Lọc ngày dd/MM/yyyy") }, singleLine = true, modifier = Modifier.weight(1f)); Button(onClick = { val list = filtered.map { mapOf("Ngày" to date(it.createdAt), "Ghi chú" to it.note) }; shareText(ctx, list.joinToString("\n") { "${it["Ngày"]}: ${it["Ghi chú"]}" }) }) { Text("CSV") } }
        if (filtered.isNotEmpty()) { val q = filtered.first(); OutlinedButton(onClick = { val rows = rowsFromJson(q.rowsJson); val oldDate = quotes.firstOrNull { it.createdAt < q.createdAt }?.createdAt ?: q.createdAt; exportPng(ctx, rows, q.note, oldDate, q.createdAt)?.let { share.launch(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, it); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, "Gửi lại báo giá")) } }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(6.dp)); Text("Gửi lại báo giá gần nhất") } }
        if (filtered.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Chưa có báo giá nào", fontSize = 19.sp, color = Color.Gray) } else LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(filtered, key = { it.id }) { q -> val qRows = remember(q.rowsJson) { runCatching { org.json.JSONArray(q.rowsJson) }.getOrNull() }; Card(colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(date(q.createdAt), fontSize = 19.sp, fontWeight = FontWeight.Bold); Text("${qRows?.length() ?: 0} size", color = Green) }; Text(q.note, color = Color.Gray, maxLines = 1); Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) { Button(onClick = { vm.copyQuote(q) }) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(4.dp)); Text("Dùng lại") }; OutlinedButton(onClick = { confirm = q }) { Icon(Icons.Default.DeleteOutline, null); Spacer(Modifier.width(4.dp)); Text("Xóa") } } } } } }
    }
    confirm?.let { q -> AlertDialog(onDismissRequest = { confirm = null }, title = { Text("Xóa báo giá?") }, text = { Text("Báo giá ngày ${date(q.createdAt)} sẽ bị xóa khỏi máy.") }, confirmButton = { TextButton(onClick = { vm.delete(q); confirm = null }) { Text("Xóa") } }, dismissButton = { TextButton(onClick = { confirm = null }) { Text("Hủy") } }) }
}

@Composable private fun SettingsScreen(vm: QuoteViewModel) { val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) scope.launch { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.backupJson().toByteArray()) } } }; val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { vm.restoreJson(it.readText()) } }; Column(Modifier.fillMaxSize().background(Cream)) { Header("Cài đặt", "Dữ liệu chỉ nằm trên điện thoại của bạn"); Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Text("Sao lưu & khôi phục", fontSize = 20.sp, fontWeight = FontWeight.Bold); Button(onClick = { create.launch("bao-gia-trung-vit-${date(System.currentTimeMillis())}.json") }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Icon(Icons.Default.Download, null); Spacer(Modifier.width(8.dp)); Text("Sao lưu dữ liệu JSON", fontSize = 18.sp) }; OutlinedButton(onClick = { open.launch(arrayOf("application/json", "text/plain")) }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Icon(Icons.Default.Upload, null); Spacer(Modifier.width(8.dp)); Text("Khôi phục từ file JSON", fontSize = 18.sp) }; Text("Mẹo: Sau khi khôi phục, hãy mở Lịch sử để kiểm tra lại các ngày đã lưu.", color = Color.Gray) } } }

private fun shareText(ctx: Context, text: String) { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Chia sẻ lịch sử")) }

private fun exportPng(ctx: Context, rows: List<PriceRow>, note: String, oldDate: Long, newDate: Long): Uri? = runCatching { val w = 1080; val rowH = 76; val h = 330 + rows.size * rowH; val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(android.graphics.Color.WHITE); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans", Typeface.NORMAL); color = android.graphics.Color.DKGRAY; textSize = 32f }; p.typeface = Typeface.DEFAULT_BOLD; p.color = android.graphics.Color.rgb(17,107,90); p.textSize = 48f; c.drawText("BẢNG GIÁ TRỨNG VỊT", 54f, 72f, p); p.typeface = Typeface.DEFAULT; p.color = android.graphics.Color.DKGRAY; p.textSize = 27f; c.drawText("Báo giá ngày ${date(newDate)}", 56f, 115f, p); p.typeface = Typeface.DEFAULT_BOLD; p.textSize = 26f; c.drawText("TÊN SẢN PHẨM", 55f, 176f, p); c.drawText("ĐƠN GIÁ CŨ", 300f, 176f, p); c.drawText("ĐƠN GIÁ MỚI", 610f, 176f, p); c.drawText("TĂNG/GIẢM", 850f, 176f, p); p.typeface = Typeface.DEFAULT; p.textSize = 22f; c.drawText("Ngày ${date(oldDate)}", 300f, 208f, p); c.drawText("Ngày ${date(newDate)}", 610f, 208f, p); var y = 260f; rows.forEach { p.textSize = 27f; c.drawText(it.size, 60f, y, p); c.drawText(priceK(it.oldPrice), 300f, y, p); c.drawText(priceK(it.newPrice), 610f, y, p); c.drawText(delta(it), 850f, y, p); c.drawLine(50f, y + 18, 1030f, y + 18, p); y += rowH }; p.textSize = 25f; c.drawText(note, 56f, y + 42f, p); val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }; val file = File(dir, "bao-gia-${System.currentTimeMillis()}.png"); file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; FileProvider.getUriForFile(ctx, "vn.baogia.trungvit.files", file) }.getOrNull()
