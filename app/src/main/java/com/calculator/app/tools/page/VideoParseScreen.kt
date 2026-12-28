package com.calculator.app.tools.page

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.calculator.app.CalculatorApplication
import com.calculator.app.data.remote.dto.ParseData
import com.calculator.app.ui.common.AppInput
import com.calculator.app.ui.common.GhostButton
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.common.PrimaryButton
import com.calculator.app.ui.common.SectionCard
import com.calculator.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun VideoParseScreen(nav: NavHostController, gallery: Boolean) {
    val repository = CalculatorApplication.instance.repository
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<ParseData?>(null) }
    var parsing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val title = if (gallery) "图集解析" else "视频解析"
    val header = if (gallery) "支持图文、实况Live图解析" else "支持主流平台视频解析"

    PageScaffold(title, nav) {
        SectionCard(title = header, titleGray = true) {
            AppInput(value = url, placeholder = "请输入分享链接", onValueChange = { url = it })
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton(
                    text = "粘贴",
                    modifier = Modifier.weight(1f),
                ) {
                    clipboard.getText()?.text?.let { url = it }
                }
                GhostButton("清空", enabled = url.isNotEmpty(), modifier = Modifier.weight(1f)) { url = ""; result = null; failed = false }
                GhostButton(
                    "解析",
                    enabled = url.isNotEmpty() && !parsing,
                    modifier = Modifier.weight(1f),
                ) {
                    scope.launch {
                        parsing = true
                        failed = false
                        runCatching { repository.parse(url) }
                            .onSuccess { data -> result = data; parsing = false }
                            .onFailure { failed = true; parsing = false }
                    }
                }
            }
        }

        if (parsing) {
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        if (failed) {
            Spacer(Modifier.height(16.dp))
            SectionCard { Text("解析失败，请检查链接后重试", color = TextSecondary) }
        }

        result?.let { data ->
            Spacer(Modifier.height(16.dp))
            SectionCard(title = "解析结果") {
                if (data.cover.isNotBlank()) {
                    AsyncImage(
                        model = data.cover,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (data.title.isNotBlank()) {
                    Text(data.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                }
                // 主播放地址
                if (data.playUrl.isNotBlank()) {
                    ParseLinkRow("视频地址", data.playUrl) {
                        clipboard.setText(AnnotatedString(data.playUrl))
                        Toast.makeText(context, "地址已复制", Toast.LENGTH_SHORT).show()
                    }
                }
                // 多清晰度
                data.qualities.forEach { q ->
                    ParseLinkRow(q.label.ifBlank { "清晰度" }, q.url) {
                        clipboard.setText(AnnotatedString(q.url))
                        Toast.makeText(context, "地址已复制", Toast.LENGTH_SHORT).show()
                    }
                }
                // 图集/图文条目
                data.items.forEach { item ->
                    ParseLinkRow(item.title.ifBlank { "条目" }, item.url) {
                        clipboard.setText(AnnotatedString(item.url))
                        Toast.makeText(context, "链接已复制", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard(title = "使用方法") {
            Text("• 复制分享链接（图文、视频、实况Live图）", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("• 粘贴到上面输入框后", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("• 点击解析", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("• 保存到本地", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ParseLinkRow(label: String, link: String, onCopy: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onCopy() }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("复制", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
