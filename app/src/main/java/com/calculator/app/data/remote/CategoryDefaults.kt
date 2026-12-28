package com.calculator.app.data.remote

import com.calculator.app.data.remote.dto.CategoryModel

/** 原版首页「默认推荐」对应的 category（混合各分类流）。 */
const val DEFAULT_CATEGORY = 999

/**
 * 原版 9 分类元数据（GET v2/api/categories 明文实证）。
 * 后端 categories 接口不可达时作为内置兜底，字段与原包 CategoryModel 对齐：
 * id / name / imageUrl / needUnlock。图标 CDN 为公网 200 资源，不走加密后端。
 */
val builtInCategories: List<CategoryModel> = listOf(
    CategoryModel(1, "严选", "https://pub.ddimg.mobi/solar-mform-service/yx_08df75696fd24406992c5b340bf1989d.png", 0),
    CategoryModel(2, "颜值", "https://pub.ddimg.mobi/solar-mform-service/yzz_b70901926f8f4b8caa9ca69c96aed942.png", 0),
    CategoryModel(3, "cos", "https://pub.ddimg.mobi/solar-mform-service/cos_5fa494b1250e4d02b70de9544eaf68b2.png", 0),
    CategoryModel(4, "少萝", "https://pub.ddimg.mobi/solar-mform-service/sl_4259072ec21b4b2aac16b15192cb32f6.png", 0),
    CategoryModel(5, "爱看", "https://pub.ddimg.mobi/solar-mform-service/ak_8b938eff44564fa88a7461886916b1c5.png", 0),
    CategoryModel(6, "樱花妹", "https://pub.ddimg.mobi/solar-mform-service/yhm_34c6f79dfdba42f6b0acf577fcbc51bf.png", 1),
    CategoryModel(7, "泡菜妹", "https://pub.ddimg.mobi/solar-mform-service/pc_642098cb85624b9f878f6de50dea773a.png", 0),
    CategoryModel(8, "东南亚", "https://pub.ddimg.mobi/solar-mform-service/dny_c34f676eabfe4ceca0753b0688a3b336.png", 0),
    CategoryModel(9, "狱卒", "https://pub.ddimg.mobi/solar-mform-service/yz_71a8b10f865c4626a8c5902e1a5dc64c.png", 1),
)
