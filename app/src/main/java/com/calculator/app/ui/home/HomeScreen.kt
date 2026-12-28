package com.calculator.app.ui.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.rememberCoroutineScope
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.DEFAULT_CATEGORY
import com.calculator.app.data.remote.BuiltInApiDefaults
import com.calculator.app.data.remote.builtInCategories
import com.calculator.app.ui.components.FeedPager
import com.calculator.app.ui.components.FeedStateHolder
import com.calculator.app.ui.navigation.Routes
import com.calculator.app.ui.theme.*
import kotlinx.coroutines.launch

private data class DrawerCategory(
    val id: String,
    val category: Int,
    val name: String,
    val url: String = "",
    val kind: String = "direct",
    val source: String = "oi2",
    /** 切换方式：category=后端分类流；source=随机直链接口。 */
    val mode: String = "source",
)

/** 条目当前是否为选中项：category 比分类 id，source 比播放源地址。 */
private fun DrawerCategory.isActive(selectedCategory: Int, sourceUrl: String?): Boolean =
    if (mode == "category") category == selectedCategory
    else url == sourceUrl

@Composable
fun HomeScreen(nav: NavHostController) {
    var drawerOpen by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(FeedStateHolder.category) }
    var sourceUrl by remember { mutableStateOf<String?>(FeedStateHolder.sourceUrl) }
    var sourceKind by remember { mutableStateOf(FeedStateHolder.sourceKind) }
    var apiGroup by remember { mutableStateOf("all") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = CalculatorApplication.instance.repository
    val customConfigs by repository.apiConfigs.collectAsState(initial = emptyList())

    // 统一接口清单：OI1（推荐+9 分类，category 流）→ OI2/赏颜/小姐姐/看看侠（内置源）→ 用户自定义。
    val allEntries: List<DrawerCategory> = buildList {
        add(
            DrawerCategory(
                id = "rec", category = DEFAULT_CATEGORY, name = "推荐",
                source = "oi1", mode = "category",
            )
        )
        builtInCategories.forEach { c ->
            add(
                DrawerCategory(
                    id = "cat${c.id}", category = c.id, name = c.name,
                    source = "oi1", mode = "category",
                )
            )
        }
        BuiltInApiDefaults.items.forEach { s ->
            add(
                DrawerCategory(
                    id = s.id, category = 0, name = s.name, url = s.url,
                    kind = s.kind, source = s.source, mode = "source",
                )
            )
        }
        customConfigs.forEach { c ->
            add(
                DrawerCategory(
                    id = "custom${c.id}", category = 0, name = c.name, url = c.url,
                    kind = "direct", source = "custom", mode = "source",
                )
            )
        }
    }

    Box(Modifier.fillMaxSize().background(DarkBg)) {
        FeedPager(
            category = selectedCategory,
            onDownload = { model ->
                scope.launch {
                    val msg = CalculatorApplication.instance.downloader.download(model)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onOpenPanel = { drawerOpen = true },
            onOpenSettings = { nav.navigate(Routes.TOOLS) },
            modifier = Modifier.fillMaxSize(),
            sourceUrl = sourceUrl,
            sourceKind = sourceKind,
        )

        if (drawerOpen) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable { drawerOpen = false }
            )
            Column(
                Modifier
                    .zIndex(1f)
                    .align(Alignment.CenterEnd)
                    .width(290.dp)
                    .fillMaxHeight()
                    .background(DarkPanel)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Top,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("分类", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { drawerOpen = false }, contentPadding = PaddingValues(0.dp)) {
                        Text("‹", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.height(16.dp))

                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF333333)),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DrawerGroupTitle("接口")
                                Icon(
                                    Icons.Filled.ChevronRight,
                                    contentDescription = "管理",
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.height(10.dp))

                            ApiGroupChips(
                                selected = apiGroup,
                                onSelect = { apiGroup = it },
                            )
                            Spacer(Modifier.height(10.dp))

                            val filtered = if (apiGroup == "all") allEntries
                            else allEntries.filter { it.source == apiGroup }

                            DrawerApiGrid(
                                entries = filtered,
                                selectedCategory = selectedCategory,
                                sourceUrl = sourceUrl,
                                onEntry = { cat ->
                                    drawerOpen = false
                                    if (cat.mode == "category") {
                                        selectedCategory = cat.category
                                        sourceUrl = null
                                        sourceKind = "direct"
                                        FeedStateHolder.resetSelection(cat.category, null, "direct")
                                    } else {
                                        selectedCategory = 0
                                        sourceUrl = cat.url
                                        sourceKind = cat.kind
                                        FeedStateHolder.resetSelection(0, cat.url, cat.kind)
                                    }
                                },
                                onAdd = {
                                    drawerOpen = false
                                    nav.navigate(Routes.API_SETTINGS)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerGroupTitle(text: String) {
    Text(
        text,
        color = Color.White.copy(alpha = 0.7f),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun ApiGroupChips(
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
                        if (active) Color.White else Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    label,
                    color = if (active) TextPrimary else Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun CategoryCell(
    modifier: Modifier,
    cat: DrawerCategory,
    selected: Boolean,
    onClick: (DrawerCategory) -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .background(
                if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .clickable { onClick(cat) }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            cat.name,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.75f),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AddApiCell(modifier: Modifier, onAdd: () -> Unit) {
    Column(
        modifier.clickable(onClick = onAdd).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(20.dp).background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "添加接口",
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "添加",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DrawerApiGrid(
    entries: List<DrawerCategory>,
    selectedCategory: Int,
    sourceUrl: String?,
    onEntry: (DrawerCategory) -> Unit,
    onAdd: () -> Unit,
) {
    val cells = entries + DrawerCategory(id = "add", category = 0, name = "添加", source = "")
    val rows = cells.chunked(4)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cat ->
                    if (cat.id == "add") {
                        AddApiCell(Modifier.weight(1f), onAdd)
                    } else {
                        CategoryCell(
                            Modifier.weight(1f),
                            cat,
                            selected = cat.isActive(selectedCategory, sourceUrl),
                        ) { onEntry(it) }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
