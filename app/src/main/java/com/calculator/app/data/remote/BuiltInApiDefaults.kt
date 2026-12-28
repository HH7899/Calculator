package com.calculator.app.data.remote

import com.calculator.app.data.remote.dto.BuiltInApiResponse

/**
 * 内置网络接口清单（本地兜底）。
 *
 * 原版内置清单由后端 tools/categories 下发；旧后端已 404，本地包内未保留预置明文。
 * 本清单收录可考实的真实视频源，并按来源 App 分组（source），在接口切换面板顶部筛选：
 *  - oi ：OI 原版复刻基准聚合源（qzqi Randclip / yujn / suyanw 抓包记录）；
 *  - sy ：赏颜悦色在线直链（yujn，302 直出快手 CDN mp4）；
 *  - loc ：小姐姐视频本地打包清单（assets/local_videos，离线抽样直链）；
 *  - kkx ：看看侠首页聚合免费源（yujn / qzqi 随机）。
 */
object BuiltInApiDefaults {

    /** qzqi Randclip 基址：type=mp4 直链，id 为分类。 */
    private fun randclip(id: String) =
        "https://api.qzqi.com/api/v1/Randclip?type=mp4&id=$id"

    /** 面板/管理页分组：key → 显示名；"all" 为全部，"custom" 为用户自定义。 */
    val groups: List<Pair<String, String>> = listOf(
        "all" to "全部",
        "oi1" to "OI1",
        "oi2" to "OI2",
        "sy" to "赏颜悦色",
        "loc" to "小姐姐",
        "kkx" to "看看侠",
        "custom" to "自定义",
    )

    val items: List<BuiltInApiResponse> = listOf(
        // —— OI 基准截图前 5 条（可考）——
        BuiltInApiResponse("jk1", "JK1", "https://api.suyanw.cn/api/jksp.php", "", "direct", "oi2"),
        BuiltInApiResponse("jk2", "JK2", randclip("jk"), "", "direct", "oi2"),
        BuiltInApiResponse("gzl", "高质量", "https://api.yujn.cn/api/zzxjj.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("xgg", "帅哥", "http://api.yujn.cn/api/xgg.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("rewu1", "热舞1", "http://api.yujn.cn/api/rewu.php?type=video", "", "direct", "oi2"),

        // —— OI：Randclip 16 个分类 ——
        BuiltInApiResponse("rc_NvDa", "女大", randclip("NvDa"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_NvGao", "女高", randclip("NvGao"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_ReWu", "热舞", randclip("ReWu"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_QingCun", "清纯", randclip("QingCun"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_YuZu", "玉足", randclip("YuZu"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_SheJie", "师姐", randclip("SheJie"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_BaiSi", "白丝", randclip("BaiSi"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_ChuanDa", "穿搭", randclip("ChuanDa"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_GZLXJJ", "高质量小姐姐", randclip("GaoZhiLiangXiaoJieJie"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_HanFu", "汉服", randclip("HanFu"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_HeiSi", "黑丝", randclip("HeiSi"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_BianZhuang", "变装", randclip("BianZhuang"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_LuoLi", "萝莉", randclip("LuoLi"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_TianMei", "甜美", randclip("TianMei"), "", "direct", "oi2"),
        BuiltInApiResponse("rc_YuMeng", "郁梦", randclip("YuMeng"), "", "direct", "oi2"),

        // —— OI：yujn 抓包记录分类（与 Randclip 不重复的镜像源）——
        BuiltInApiResponse("y_baisis", "白丝", "http://api.yujn.cn/api/baisis.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("y_ksxjjsp", "快手小姐姐", "http://api.yujn.cn/api/ksxjjsp.php", "", "direct", "oi2"),
        BuiltInApiResponse("y_luoli", "萝莉", "http://api.yujn.cn/api/luoli.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("y_tianmei", "甜美", "http://api.yujn.cn/api/tianmei.php?type=video", "", "direct", "oi2"),

        // —— 看看侠：首页聚合免费源（yujn / qzqi 随机）——
        BuiltInApiResponse("y_bianzhuang", "变装", "http://api.yujn.cn/api/bianzhuang.php?type=video", "", "direct", "kkx"),
        BuiltInApiResponse("y_xjj", "小姐姐", "http://api.yujn.cn/api/xjj.php?type=video", "", "direct", "kkx"),
        BuiltInApiResponse("rc_dy", "抖音随机", "https://api.qzqi.com/api/v1/DyRandomVideo?type=mp4", "", "direct", "kkx"),

        // —— 赏颜悦色 在线直链（yujn，302 直出快手 CDN mp4；原包 2.1.2 H5 共 20 个存活，
        //     另 4 个 sbtxqq.com 域名已 NXDOMAIN 失效，不接入）——
        BuiltInApiResponse("sy_xjj", "小姐姐", "http://www.yujn.cn/api/zzxjj.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_yuzu", "钰足", "http://www.yujn.cn/api/yuzu.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_tianmei", "甜妹", "http://www.yujn.cn/api/tianmei.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_jk", "JK", "http://www.yujn.cn/api/jksp.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_ndym", "欲梦", "http://www.yujn.cn/api/ndym.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_sbkl", "双倍", "http://www.yujn.cn/api/sbkl.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_rewu", "热舞", "http://www.yujn.cn/api/rewu.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_luoli", "萝莉", "http://www.yujn.cn/api/luoli.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_hanfu", "汉服", "http://www.yujn.cn/api/hanfu.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_manyao", "慢摇", "http://www.yujn.cn/api/manyao.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_diaodai", "吊带", "http://www.yujn.cn/api/diaodai.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_cos", "COS", "http://www.yujn.cn/api/COS.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_nvgao", "女高", "http://www.yujn.cn/api/nvgao.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_jiepai", "街拍", "http://www.yujn.cn/api/jiepai.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_wmsc", "身材", "http://www.yujn.cn/api/wmsc.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_shwd", "舞蹈", "http://www.yujn.cn/api/shwd.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_chuanda", "穿搭", "http://www.yujn.cn/api/chuanda.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_jjy", "鞠婧祎", "http://www.yujn.cn/api/jjy.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_zrn", "章若楠", "http://www.yujn.cn/api/zrn.php?type=video", "", "direct", "sy"),
        BuiltInApiResponse("sy_heisi", "黑丝", "https://api.yujn.cn/api/heisis.php?type=video", "", "direct", "sy"),

        // —— 小姐姐视频 本地打包清单（assets/local_videos，离线抽样直链）——
        BuiltInApiResponse("loc_Baisi", "Baisi", "Baisi", "", "local", "loc"),
        BuiltInApiResponse("loc_Bzmml", "Bzmml", "Bzmml", "", "local", "loc"),
        BuiltInApiResponse("loc_Chuanda", "Chuanda", "Chuanda", "", "local", "loc"),
        BuiltInApiResponse("loc_Dandanmeng", "Dandanmeng", "Dandanmeng", "", "local", "loc"),
        BuiltInApiResponse("loc_Gaozhiliangxiaojiejie", "Gaozhiliangxiaojiejie", "Gaozhiliangxiaojiejie", "", "local", "loc"),
        BuiltInApiResponse("loc_Jindulianchian", "Jindulianchian", "Jindulianchian", "", "local", "loc"),
        BuiltInApiResponse("loc_Liqiqi", "Liqiqi", "Liqiqi", "", "local", "loc"),
        BuiltInApiResponse("loc_Lubasui", "Lubasui", "Lubasui", "", "local", "loc"),
        BuiltInApiResponse("loc_Naijiang", "Naijiang", "Naijiang", "", "local", "loc"),
        BuiltInApiResponse("loc_Naiyou", "Naiyou", "Naiyou", "", "local", "loc"),
        BuiltInApiResponse("loc_Nideyumeng", "Nideyumeng", "Nideyumeng", "", "local", "loc"),
        BuiltInApiResponse("loc_Nideyumeng2", "Nideyumeng2", "Nideyumeng2", "", "local", "loc"),
        BuiltInApiResponse("loc_Nvda", "Nvda", "Nvda", "", "local", "loc"),
        BuiltInApiResponse("loc_Qinchun", "Qinchun", "Qinchun", "", "local", "loc"),
        BuiltInApiResponse("loc_Qing", "Qing", "Qing", "", "local", "loc"),
        BuiltInApiResponse("loc_Quqijun", "Quqijun", "Quqijun", "", "local", "loc"),
        BuiltInApiResponse("loc_Rewu", "Rewu", "Rewu", "", "local", "loc"),
        BuiltInApiResponse("loc_Wodehuolongguo", "Wodehuolongguo", "Wodehuolongguo", "", "local", "loc"),
        BuiltInApiResponse("loc_Xiaoduanyinyeguang", "Xiaoduanyinyeguang", "Xiaoduanyinyeguang", "", "local", "loc"),
        BuiltInApiResponse("loc_Xiaojiejieshipin", "Xiaojiejieshipin", "Xiaojiejieshipin", "", "local", "loc"),
        BuiltInApiResponse("loc_Xiaoyeting", "Xiaoyeting", "Xiaoyeting", "", "local", "loc"),
        BuiltInApiResponse("loc_Yan", "Yan", "Yan", "", "local", "loc"),
        BuiltInApiResponse("loc_Yunmei", "Yunmei", "Yunmei", "", "local", "loc"),
        BuiltInApiResponse("loc_Zhaokexin", "Zhaokexin", "Zhaokexin", "", "local", "loc"),
        BuiltInApiResponse("loc_Zhuzhubo", "Zhuzhubo", "Zhuzhubo", "", "local", "loc"),
        BuiltInApiResponse("loc_Zhuzhuxia", "Zhuzhuxia", "Zhuzhuxia", "", "local", "loc"),
        BuiltInApiResponse("loc_lubs", "lubs", "lubs", "", "local", "loc"),
        BuiltInApiResponse("loc_merged_jk", "merged_jk", "merged_jk", "", "local", "loc"),
    )

    /**
     * 首页抽屉「自定义接口」原版 8 项（真机 dumpsys 实证）：
     * JK1 / 高质量 / 帅哥 / 热舞1 / 热舞2 / 变装 / 白丝1 / 白丝2。
     * 点击在首页信息流内切源并可翻页续拉，不走独立播放页。
     * 源为第三方随机 mp4 直链（跟随 302），逐条请求取一条。
     */
    val drawerSources: List<BuiltInApiResponse> = listOf(
        BuiltInApiResponse("jk1", "JK1", "https://api.suyanw.cn/api/jksp.php", "", "direct", "oi2"),
        BuiltInApiResponse("gzl", "高质量", "https://api.yujn.cn/api/zzxjj.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("xgg", "帅哥", "https://api.yujn.cn/api/xgg.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("rewu1", "热舞1", "https://api.yujn.cn/api/rewu.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("rewu2", "热舞2", "https://api.yujn.cn/api/ksxjjsp.php", "", "direct", "oi2"),
        BuiltInApiResponse("bianzhuang", "变装", "https://api.yujn.cn/api/luoli.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("baisi1", "白丝1", "https://api.yujn.cn/api/tianmei.php?type=video", "", "direct", "oi2"),
        BuiltInApiResponse("baisi2", "白丝2", "https://api.yujn.cn/api/xjj.php", "", "direct", "oi2"),
    )
}
