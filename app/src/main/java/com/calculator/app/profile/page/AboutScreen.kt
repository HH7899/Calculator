package com.calculator.app.profile.page

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.common.SectionCard
import com.calculator.app.ui.theme.TextSecondary

private data class ApiCard(val name: String, val desc: String, val url: String)

private val apiCards = listOf(
    ApiCard("UAPI Pro", "免费稳定快速", "https://uapis.cn/"),
    ApiCard("AA1 API", "公益接口", "https://api.aa1.cn/"),
    ApiCard("52API", "接口服务", "https://www.52api.cn/"),
    ApiCard("bugpk API", "稳定快速", "https://api.bugpk.com/"),
    ApiCard("云智API", "优质接口", "https://yunzhiapi.cn/"),
    ApiCard("RYAPI", "二次元风格", "https://ryapi.sbs/"),
    ApiCard("星之阁API", "QQ 工具接口", "https://api.xingzhige.com/"),
    ApiCard("小渡API", "快捷高效", "https://api.dwo.cc/"),
    ApiCard("西瓜糖API", "高质量服务", "https://api.nki.pw/"),
    ApiCard("远梦API", "内容接口", "https://api.qzqi.com/"),
)

private val noticePoints = listOf(
    "数据来自第三方公益 API，稳定性由服务方保障",
    "本应用不存储任何用户数据，所有功能皆为 API 调用",
    "如遇服务异常，通常为第三方平台临时问题",
    "请合理使用，遵守相关法律法规",
)

@Composable
fun AboutScreen(nav: NavHostController) {
    val context = LocalContext.current

    PageScaffold("关于我们", nav) {
        SectionCard {
            Text(
                "视频数据及工具接口公益开放API提供服务",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(16.dp))

            apiCards.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { card ->
                        ApiCard(card, Modifier.weight(1f)) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(card.url))
                                )
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard(title = "使用须知") {
            noticePoints.forEach { point ->
                Row(Modifier.padding(vertical = 5.dp)) {
                    Text("·", color = TextSecondary, modifier = Modifier.padding(end = 8.dp))
                    Text(
                        point,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ApiCard(card: ApiCard, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(card.name, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(card.desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text("›", color = TextSecondary)
        }
    }
}
