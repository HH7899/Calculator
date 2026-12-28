package com.calculator.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 远程 DTO。字段名严格对照原包 kotlinx.serialization 序列化描述符
 * （反编译序列化器 descriptor 中的 elementName）恢复；下划线 key 用 @SerialName 映射。
 * 所有字段提供默认值，仓库层 Json 开启 ignoreUnknownKeys，报文缺字段时不崩溃。
 */

/** 通用响应信封：CoreApiResponse(code / msg / data)。 */
@Serializable
data class ApiEnvelope<T>(
    val code: Int = 0,
    val msg: String = "",
    val data: T? = null,
)

// ---------- 请求体 ----------

/** v2/api/url 视频列表请求：category / count。 */
@Serializable
data class VideoListRequest(
    val category: Int = 0,
    val count: Int = 0,
)

/** v2/api/tools/hot 热点请求：cursor / refresh。 */
@Serializable
data class HotListRequest(
    val cursor: String? = null,
    val refresh: Boolean = false,
)

/** v2/api/check-update 版本检查请求：versionCode。 */
@Serializable
data class SystemCheckRequest(
    val versionCode: Int = 0,
)

/** v2/api/tools/wallpaper/list 壁纸列表请求：type / tag / page / limit。 */
@Serializable
data class WallpaperListRequest(
    val type: String? = null,
    val tag: String? = null,
    val page: Int = 0,
    val limit: Int = 20,
)

/** v2/api/tools/parse 解析请求：url。 */
@Serializable
data class ParseRequest(
    val url: String = "",
)

/** v2/api/download/permit 下载许可请求：deviceId / widevineId / requestId。 */
@Serializable
data class DownloadPermitRequest(
    val deviceId: String = "",
    val widevineId: String = "",
    val requestId: String = "",
)

/** v2/api/report-invalid 举报请求：videoId / reason。 */
@Serializable
data class ReportInvalidRequest(
    val videoId: String = "",
    val reason: String = "",
)

/** 临时调试：专属探测按 id 试探的请求体。 */
@Serializable
data class SecretProbeRequest(
    val id: Int = 0,
)
// ---------- 响应模型 ----------

/** 公告项：Announcement。 */
@Serializable
data class Announcement(
    val id: Long = 0,
    val imageUrl: String = "",
    val title: String = "",
    val description: String = "",
    val linkUrl: String = "",
    val status: Int = 0,
)

/** 分类视频项：NetworkVideoModel（无 title/cover 字段，封面取 thumbnailUrl，播放取 playbackUrl）。 */
@Serializable
data class NetworkVideoModel(
    val videoId: String = "",
    val url: String = "",
    val category: Int = 0,
    val width: Int = 0,
    val height: Int = 0,
    val playbackUrl: String = "",
    val thumbnailUrl: String = "",
)

/** v2/api/url 视频列表响应：VideoResponse(code / msg / data)。 */
@Serializable
data class VideoResponse(
    val code: Int = 0,
    val msg: String = "",
    val data: List<NetworkVideoModel> = emptyList(),
)

/** 热点条目：HotListItem(title / url / rank / hot)。 */
@Serializable
data class HotListItem(
    val title: String = "",
    val url: String = "",
    val rank: Int = 0,
    val hot: Long = 0,
)

/** 热点来源分组：HotListSource(platform / icon / time / items)。 */
@Serializable
data class HotListSource(
    val platform: String = "",
    val icon: String = "",
    val time: String = "",
    val items: List<HotListItem> = emptyList(),
)

/** 热点列表响应：HotListData（下划线键 next_cursor / has_more）。 */
@Serializable
data class HotListData(
    @SerialName("next_cursor") val nextCursor: String = "",
    @SerialName("has_more") val hasMore: Boolean = false,
    val sources: List<HotListSource> = emptyList(),
)

/** 版本更新数据：SystemData(type / title / content / url / apkUrl / versionName)。 */
@Serializable
data class SystemData(
    val type: Int = 0,
    val title: String = "",
    val content: String = "",
    val url: String = "",
    val apkUrl: String = "",
    val versionName: String = "",
)

/** 壁纸分类分组：WallpaperCategory(id / name / coverUrl / tabs)。 */
@Serializable
data class WallpaperCategory(
    val id: String = "",
    val name: String = "",
    val coverUrl: String = "",
    val tabs: List<WallpaperCategoryTab> = emptyList(),
)

/** 壁纸分类子标签：WallpaperCategoryTab(id / name / type / tag)。 */
@Serializable
data class WallpaperCategoryTab(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val tag: String = "",
)

/** 壁纸顶部标签：WallpaperTopTab(id / name / type / tag)。 */
@Serializable
data class WallpaperTopTab(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val tag: String = "",
)

/** 壁纸项：WallpaperItem(id / url / thumb / width / height / fileSize / tags)。 */
@Serializable
data class WallpaperItem(
    val id: String = "",
    val url: String = "",
    val thumb: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val fileSize: Long = 0,
    val tags: String = "",
)

/** 壁纸列表响应：WallpaperListData(items / type / tag / page / limit / total / count)。 */
@Serializable
data class WallpaperListData(
    val items: List<WallpaperItem> = emptyList(),
    val type: String = "",
    val tag: String = "",
    val page: Int = 0,
    val limit: Int = 0,
    val total: Int = 0,
    val count: Int = 0,
)

/** 分享文案：ShareContentData(shareText)。 */
@Serializable
data class ShareContentData(
    val shareText: String = "",
)

/** 解析清晰度：ParseVideoQuality(label / url)。 */
@Serializable
data class ParseVideoQuality(
    val label: String = "",
    val url: String = "",
)

/** 解析结果：ParseData(type / title / cover / playUrl / items / qualities)。 */
@Serializable
data class ParseData(
    val type: String = "",
    val title: String = "",
    val cover: String = "",
    val playUrl: String = "",
    val items: List<HotListItem> = emptyList(),
    val qualities: List<ParseVideoQuality> = emptyList(),
)

/** 下载许可响应：DownloadPermitData(requiresAd / remainingFree)。 */
@Serializable
data class DownloadPermitData(
    val requiresAd: Boolean = false,
    val remainingFree: Int = 0,
)

/** 内置分类项：BuiltInApiResponse(id / name / url / iconUrl)。 */
@Serializable
data class BuiltInApiResponse(
    val id: String = "",
    val name: String = "",
    val url: String = "",
    val iconUrl: String = "",
    /** 源类型：direct=直链 302 到 mp4；json=返回 JSON，解析取视频直链字段。 */
    val kind: String = "direct",
    /** 来源分组 key：oi=OI 原版复刻，sy=赏颜悦色，loc=小姐姐，kkx=看看侠。 */
    val source: String = "oi",
)

/** 分类模型：CategoryModel(id / name / imageUrl / needUnlock)。 */
@Serializable
data class CategoryModel(
    val id: Int = 0,
    val name: String = "",
    val imageUrl: String = "",
    val needUnlock: Int = 0,
)

/** v2/api/categories 分类响应：CategoryResponse(code / msg / data)。 */
@Serializable
data class CategoryResponse(
    val code: Int = 0,
    val msg: String = "",
    val data: List<CategoryModel> = emptyList(),
)

/** 本地自定义接口配置：NetworkApiConfig（与原包持久化模型字段对齐）。 */
@Serializable
data class NetworkApiConfig(
    val id: String = "",
    val name: String = "",
    val url: String = "",
    val iconName: String = "",
    val iconUrl: String = "",
    val source: String = "",
    val builtInId: String = "",
    val isDeleted: Boolean = false,
    val isEdited: Boolean = false,
)
