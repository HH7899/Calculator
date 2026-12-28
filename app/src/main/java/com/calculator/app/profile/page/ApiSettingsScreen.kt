package com.calculator.app.profile.page

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Settings
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.local.entity.ApiConfigEntity
import com.calculator.app.data.remote.BuiltInApiDefaults
import com.calculator.app.data.remote.DEFAULT_CATEGORY
import com.calculator.app.data.remote.builtInCategories
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.common.SectionCard
import com.calculator.app.ui.navigation.Routes
import com.calculator.app.ui.theme.DarkButton
import com.calculator.app.ui.theme.StatusRed
import com.calculator.app.ui.theme.TextPrimary
import com.calculator.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private data class ApiRow(
    val id: Long,
    val name: String,
    val url: String,
    val source: String,
    val mode: String = "source",
    val category: Int = 0,
    var valid: Boolean = false,
)

@Composable
fun ApiSettingsScreen(nav: NavHostController) {
    val repository = CalculatorApplication.instance.repository
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val custom by repository.apiConfigs.collectAsState(initial = emptyList())
    var apiGroup by remember { mutableStateOf("all") }
    var testing by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    // 内置清单：OI1（推荐 + 9 分类，category 流）+ OI2/赏颜/小姐姐/看看侠（内置源）。
    val builtin = remember {
        buildList {
            add(ApiRow(id = -1000, name = "推荐", url = "", source = "oi1", mode = "category", category = DEFAULT_CATEGORY))
            builtInCategories.forEachIndexed { i, c ->
                add(ApiRow(id = -(1001 + i).toLong(), name = c.name, url = "", source = "oi1", mode = "category", category = c.id))
            }
            BuiltInApiDefaults.items.forEachIndexed { i, it ->
                add(ApiRow(id = -i.toLong(), name = it.name, url = it.url, source = it.source, mode = "source"))
            }
        }
    }

    // 内置 + 用户自定义合并，按分组顺序排序。
    var rows by remember {
        mutableStateOf<List<ApiRow>>(emptyList())
    }
    LaunchedEffect(custom) {
        val customRows = custom.map { c: ApiConfigEntity ->
            ApiRow(id = c.id, name = c.name, url = c.url, source = "custom", mode = "source", valid = c.valid == 1)
        }
        val order = BuiltInApiDefaults.groups.map { it.first }
        val rank = { r: ApiRow -> order.indexOf(r.source).let { if (it < 0) 99 else it } }
        rows = (builtin + customRows).sortedBy { rank(it) }
    }

    val filtered = if (apiGroup == "all") rows else rows.filter { it.source == apiGroup }
    val validCount = rows.count { it.valid }
    val invalidCount = rows.size - validCount

    fun testAll() {
        testing = true
        scope.launch {
            rows.forEach { row ->
                // OI1 分类流按 category 探测后端流是否可拉到内容；直链源按 url 探可达性。
                val ok = if (row.mode == "category") repository.testCategoryFeed(row.category)
                else repository.testApiUrl(row.url)
                rows = rows.map { if (it.id == row.id) it.copy(valid = ok) else it }
            }
            testing = false
        }
    }

    PageScaffold("接口管理", nav) {
        SectionCard(title = "接口状态") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "共 ${rows.size} 个接口",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "有效: $validCount 失效: $invalidCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                ActionButton("+ 添加") { showAddDialog = true }
                Spacer(Modifier.width(8.dp))
                ActionButton(if (testing) "测试中" else "刷新", enabled = !testing) { testAll() }
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionCard(title = "接口列表") {
            ApiGroupChipsLight(
                selected = apiGroup,
                onSelect = { apiGroup = it },
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                filtered.forEach { row ->
                    ApiItemCard(
                        row = row,
                        onCopy = {
                            if (row.mode == "source" && row.url.isNotBlank()) {
                                clipboard.setText(AnnotatedString(row.url))
                                Toast.makeText(context, "链接已复制", Toast.LENGTH_SHORT).show()
                            } else {
                                clipboard.setText(AnnotatedString(row.name))
                                Toast.makeText(context, "名称已复制", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onSettings = {
                            android.util.Log.d("Calculator_API", "settings mode=${row.mode} cat=${row.category} name=${row.name}")
                            if (row.mode == "category") {
                                com.calculator.app.ui.components.FeedStateHolder.resetSelection(row.category, null, "direct")
                                val back = nav.popBackStack(Routes.HOME, inclusive = false)
                                android.util.Log.d("Calculator_API", "popBackStack home=$back")
                                if (!back) nav.navigate(Routes.HOME)
                            } else {
                                val route = Routes.API_PLAYER + "?url=${Uri.encode(row.url)}&title=${Uri.encode(row.name)}"
                                nav.navigate(route)
                            }
                        },
                        onDelete = {
                            scope.launch {
                                custom.firstOrNull { it.id == row.id }?.let { repository.deleteApiConfig(it) }
                            }
                        },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddApiDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, url ->
                scope.launch { repository.addApiConfig(name, url) }
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun ActionButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = DarkButton, contentColor = Color.White),
        elevation = ButtonDefaults.buttonElevation(0.dp),
    ) { Text(text, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) }
}

@Composable
private fun ApiGroupChipsLight(
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BuiltInApiDefaults.groups.forEach { (key, label) ->
            val active = selected == key
            Box(
                Modifier
                    .clickable { onSelect(key) }
                    .background(
                        if (active) DarkButton else Color(0xFFF1F1F1),
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    label,
                    color = if (active) Color.White else TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ApiItemCard(row: ApiRow, onCopy: () -> Unit, onSettings: () -> Unit, onDelete: () -> Unit) {
    val isSource = row.mode == "source"
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        onClick = { onSettings() },
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(row.name, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                // 有效/失效状态点：source 与 category 流都展示
                Box(Modifier.size(8.dp).background(if (row.valid) Color(0xFF3FAE5A) else StatusRed, RoundedCornerShape(4.dp)))
                Spacer(Modifier.weight(1f))
                IconAction(Icons.Filled.ContentCopy, onClick = onCopy)
                IconAction(Icons.Outlined.Settings, onClick = onSettings)
                if (row.source == "custom") IconAction(Icons.Filled.Delete, tint = StatusRed, onClick = onDelete)
            }
            if (isSource && row.url.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(row.url, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun IconAction(glyph: androidx.compose.ui.graphics.vector.ImageVector, tint: Color = Color.Black, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Icon(glyph, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun AddApiDialog(onDismiss: () -> Unit, onAdd: (name: String, url: String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加接口") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("名称") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("接口地址") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank() && url.isNotBlank()) onAdd(name.trim(), url.trim()) },
                enabled = name.isNotBlank() && url.isNotBlank(),
            ) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
