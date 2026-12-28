package com.calculator.app.profile

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Shield
import com.calculator.app.ui.common.AppSettings
import com.calculator.app.ui.common.PageScaffold
import com.calculator.app.ui.common.SectionCard
import com.calculator.app.ui.navigation.Routes
import com.calculator.app.ui.theme.GreenOn
import com.calculator.app.ui.theme.TextSecondary

@Composable
fun ProfileScreen(nav: NavHostController) {
    val context = LocalContext.current
    var autoplay by remember { mutableStateOf(AppSettings.autoPlay.value) }
    var fullDisplay by remember { mutableStateOf(AppSettings.fitAuto.value) }
    var homeExpanded by remember { mutableStateOf(false) }
    var homeChoice by remember { mutableStateOf(AppSettings.homeChoice.value) }

    PageScaffold("我的", nav, showBack = true) {
        // 本地数据四砖
        SectionCard(title = "本地数据") {
            Row {
                ProfileTile(Icons.Outlined.FavoriteBorder, "收藏", Modifier.weight(1f)) { nav.navigate(Routes.FAVORITES) }
                ProfileTile(Icons.Outlined.History, "历史", Modifier.weight(1f)) { nav.navigate(Routes.HISTORY) }
                ProfileTile(Icons.Outlined.Download, "下载", Modifier.weight(1f)) { nav.navigate(Routes.DOWNLOADS) }
                ProfileTile(Icons.Outlined.Folder, "本地", Modifier.weight(1f)) { nav.navigate(Routes.LOCAL_VIDEO) }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard {
            SettingToggleRow(
                title = "连播设置",
                subtitle = "自动播放下一个视频",
                checked = autoplay,
                onCheckedChange = {
                    autoplay = it
                    AppSettings.setAutoPlay(context, it)
                },
            )
            SettingDivider()
            SettingToggleRow(
                title = "显示设置",
                subtitle = "完整显示",
                checked = fullDisplay,
                onCheckedChange = {
                    fullDisplay = it
                    AppSettings.setFitAuto(context, it)
                },
            )
            SettingDivider()
            // 默认主页
            Row(
                Modifier.fillMaxWidth().clickable { homeExpanded = !homeExpanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("默认主页", style = MaterialTheme.typography.titleMedium)
                    Text(homeChoice, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Text(if (homeExpanded) "∨" else "›", color = TextSecondary)
            }
            if (homeExpanded) {
                Spacer(Modifier.height(12.dp))
                Text("选择主页", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("视频", "功能").forEach { label ->
                        HomeChoiceButton(
                            label = label,
                            selected = homeChoice == label,
                            modifier = Modifier.weight(1f),
                        ) {
                            homeChoice = label
                            AppSettings.setHomeChoice(context, label)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionCard {
            EntryRow(Icons.Outlined.Link, "网络接口", "管理视频接口，支持自定义添加") { nav.navigate(Routes.API_SETTINGS) }
            SettingDivider()
            EntryRow(Icons.Outlined.Delete, "缓存管理", "管理视频缓存和存储空间") { nav.navigate(Routes.CACHE) }
            SettingDivider()
            EntryRow(Icons.Outlined.Shield, "反馈", "意见反馈和问题上报") { nav.navigate(Routes.FEEDBACK) }
            SettingDivider()
            EntryRow(Icons.Outlined.Info, "关于我们", "了解应用功能和特色") { nav.navigate(Routes.ABOUT) }
        }
    }
}

@Composable
private fun ProfileTile(icon: ImageVector, text: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.padding(4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        onClick = onClick,
    ) {
        Column(
            Modifier.padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF333333), modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = GreenOn,
                checkedThumbColor = Color.Black,
                checkedBorderColor = GreenOn,
                uncheckedTrackColor = Color(0xFFF0F0F0),
                uncheckedThumbColor = Color(0xFF8A8A8A),
                uncheckedBorderColor = Color(0xFFBFBFBF),
            ),
        )
    }
}

@Composable
private fun SettingDivider() {
    HorizontalDivider(Modifier.padding(vertical = 2.dp), color = Color(0xFFEFEFEF))
}

@Composable
private fun EntryRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF333333), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun HomeChoiceButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Color(0xFF1A1A1A) else Color(0xFFEFEFEF),
            contentColor = if (selected) Color.White else Color(0xFF333333),
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp),
    ) {
        Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}
