package com.calculator.app.ui.navigation

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDeepLink
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.calculator.app.tools.*
import com.calculator.app.profile.*
import com.calculator.app.profile.page.*
import com.calculator.app.secret.SecretContentScreen
import com.calculator.app.secret.SecretEntranceScreen
import com.calculator.app.secret.SecretHubScreen
import com.calculator.app.tools.page.*
import com.calculator.app.ui.calculator.CalculatorScreen
import com.calculator.app.ui.common.AppSettings
import com.calculator.app.ui.common.AppToastHost
import com.calculator.app.ui.home.HomeScreen
import com.calculator.app.ui.wallpaper.WallpaperScreen
import com.calculator.app.tools.ToolsScreen

object Routes {
    const val CALC = "calc"
    const val HOME = "home"
    const val WALLPAPER = "wallpaper"
    const val TOOLS = "tools"
    const val PROFILE = "profile"

    const val PARSE = "parse"
    const val GALLERY_PARSE = "gallery_parse"
    const val QR = "qr"
    const val TRAFFIC = "traffic"
    const val HOT = "hot"
    const val SECRET = "secret"
    const val SECRET_ENTRANCE = "secret_entrance"
    const val SECRET_CONTENT = "secret_content"

    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val DOWNLOADS = "downloads"
    const val LOCAL_VIDEO = "local_video"
    const val CACHE = "cache"
    const val FEEDBACK = "feedback"
    const val ABOUT = "about"
    const val API_SETTINGS = "api_settings"
    const val API_PLAYER = "api_player"
    const val RECORD_FEED = "record_feed"
}

@Composable
fun AppNavigation(privacyAgreed: Boolean) {
    val nav = rememberNavController()
    // 解锁标记只存于进程内存：本次进程已解锁直接进主界面；冷启动/进程重建后回到计算器掩护壳。
    // 注意：privacyAgreed 当前仅由 MainActivity 读取并传入，导航层尚未据此拦截；协议页见 assets。
    val startDestination = if (AppSettings.unlocked.value) Routes.HOME else Routes.CALC

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {},
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = startDestination,
                modifier = Modifier.padding(padding),
            ) {
            composable(Routes.CALC) { CalculatorScreen(nav) }
            composable(Routes.HOME) { HomeScreen(nav) }
            composable(Routes.WALLPAPER) { WallpaperScreen(nav) }
            composable(Routes.TOOLS) { ToolsScreen(nav) }
            composable(Routes.PROFILE) { ProfileScreen(nav) }

            composable(Routes.PARSE) { VideoParseScreen(nav, gallery = false) }
            composable(Routes.GALLERY_PARSE) { VideoParseScreen(nav, gallery = true) }
            composable(Routes.QR) { QrCodeScreen(nav) }
            composable(Routes.TRAFFIC) { TrafficScreen(nav) }
            composable(Routes.HOT) { HotListScreen(nav) }
            composable(Routes.SECRET_ENTRANCE) { SecretEntranceScreen(nav) }
            composable(Routes.SECRET) { SecretHubScreen(nav) }
            composable(
                Routes.SECRET_CONTENT + "?id={id}&title={title}",
                deepLinks = listOf(NavDeepLink("calculator://secret_content?id={id}&title={title}")),
            ) { entry ->
                val id = entry.arguments?.getString("id")?.toIntOrNull() ?: 0
                val title = entry.arguments?.getString("title").orEmpty()
                SecretContentScreen(nav, id, title)
            }

            composable(Routes.FAVORITES) { FavoritesScreen(nav) }
            composable(Routes.HISTORY) { HistoryScreen(nav) }
            composable(Routes.DOWNLOADS) { DownloadsScreen(nav) }
            composable(Routes.LOCAL_VIDEO) { LocalVideoScreen(nav) }
            composable(Routes.CACHE) { CacheScreen(nav) }
            composable(Routes.FEEDBACK) { FeedbackScreen(nav) }
            composable(Routes.ABOUT) { AboutScreen(nav) }
            composable(Routes.API_SETTINGS) { ApiSettingsScreen(nav) }
            composable(Routes.API_PLAYER + "?url={url}&title={title}") { entry ->
                val url = entry.arguments?.getString("url").orEmpty()
                val title = entry.arguments?.getString("title").orEmpty()
                ApiPlayerScreen(nav, url, title)
            }
            composable(Routes.RECORD_FEED + "?index={index}&sourceType={sourceType}") { entry ->
                val index = entry.arguments?.getString("index")?.toIntOrNull() ?: 0
                val sourceType = entry.arguments?.getString("sourceType").orEmpty()
                RecordFeedHost(nav, index, sourceType)
            }
        }
        }
        AppToastHost()
    }
}
