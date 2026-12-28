package com.calculator.app.secret

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.calculator.app.ui.navigation.Routes

/**
 * 专属内容 · 解锁过渡卡（SecretEntranceScreen）。
 * 对齐原版：深色模糊背景 + 白遮罩 0.5 压暗，居中白卡（标题 24sp bold / 副标题 14sp 居中）+ 深色主按钮。
 * 复刻已去除解锁/激励视频/倒计时与限速逻辑，按钮点击直接放行到专属清单 Hub。
 */
@Composable
fun SecretEntranceScreen(nav: NavHostController) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1C1C1C), Color(0xFF333333), Color(0xFF1C1C1C)))
            ),
    ) {
        // 顶栏：返回 + 标题（深底白字）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { nav.popBackStack() }, contentPadding = PaddingValues(0.dp)) {
                Text("←", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(8.dp))
            Text("解锁懂得都懂", color = Color.White, style = MaterialTheme.typography.titleLarge)
        }

        // 居中白卡
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "解锁懂得都懂",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "观看视频即可解锁更多精彩内容",
                        fontSize = 14.sp,
                        color = Color(0xFF666666),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { nav.navigate(Routes.SECRET) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF333333),
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("点击解锁", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
