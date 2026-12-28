package com.calculator.app.secret

/** 专属内容清单条目（标题/副标题/封面 URL 逐字取自原版 ct1.java 反编译）。 */
data class SecretEntry(
    val id: Int,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
)

object SecretData {

    /** 公告条。 */
    const val NOTICE_TITLE = "公告"
    const val NOTICE_CONTENT = "请勿传播，内容仅供内部查看。"

    /** 清单条目，副标题统一为「解锁查看更多精彩」。 */
    val entries: List<SecretEntry> = listOf(
        SecretEntry(1, "抖阴", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/448024/11/7608/103756/6a243157F94d6e5aa/0936258258567622.png"),
        SecretEntry(2, "吃瓜网", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/444412/12/14654/156857/6a2430f2F880f0d48/093625825893f6d4.png"),
        SecretEntry(3, "糖心", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/453026/22/2834/12406/6a24311eFd6a6faa5/0936102102e0f488.jpg"),
        SecretEntry(4, "uu影视", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/447685/16/7650/22417/6a24317bFc4c180e8/0936258258cd04c6.png"),
        SecretEntry(5, "海角", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/449181/24/5923/32534/6a243126F2dae0bd5/0936258258aee805.png"),
        SecretEntry(6, "聚合直播1", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/449958/39/4940/9714/6a24310fFfdc665b5/093610410470ac62.jpg"),
        SecretEntry(7, "哔咔", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/446606/5/7716/3498/6a243be0F1f0f11d3/093606c06c824419.webp"),
        SecretEntry(8, "微密圈", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/445607/38/14489/16384/6a2430eeF9d0b6a30/09362ee2ee5cdbd3.webp"),
        SecretEntry(9, "聚合接口2", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/441958/13/15132/20357/6a243176F4254f8eb/0936258258ba53e3.png"),
        SecretEntry(10, "小说聚合", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/445786/1/13849/26396/6a243104F3e812e53/0936400400f8ebc1.webp"),
        SecretEntry(11, "91传媒", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/443864/33/16253/41313/6a243101F99571c55/0936258258adc854.png"),
        SecretEntry(12, "觅圈", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/448907/13/4464/6692/6a243117Fc149589b/0936190190fa6352.jpg"),
        SecretEntry(13, "黑料网", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/450088/9/5546/3166/6a24311aF212331e5/0936168168b1d614.webp"),
        SecretEntry(14, "JM", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/446890/5/7587/42260/6a243148Ffeb0e936/09362582589bf0a0.png"),
        SecretEntry(15, "麻豆传媒", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/452496/7/3855/1192/6a243e76F4f162a6d/093606c06cc8eec1.webp"),
        SecretEntry(16, "茄子视频", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/454113/4/1151/102638/6a243160Fb3f63455/0936258258782f34.png"),
        SecretEntry(17, "熊猫视频", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/446087/21/13348/99664/6a24316dF525ce930/0936258258976238.png"),
        SecretEntry(18, "樱桃视频", "解锁查看更多精彩", "https://dd-static.jd.com/ddimgp/jfs/t20270711/452898/8/3321/143086/6a243172F18dd4f3a/0936258258de8e54.png"),
    )
}
