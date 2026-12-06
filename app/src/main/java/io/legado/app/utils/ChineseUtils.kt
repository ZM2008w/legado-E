package io.legado.app.utils

import com.github.liuyueyi.quick.transfer.constants.TransType
import splitties.init.appCtx

/**
 * 简繁转换。
 * 字典文件放在 assets/tc 下，APK 根目录不再出现 tc 文件夹；
 * 转换逻辑由本类自己实现（最长匹配），不依赖库内的 classpath 资源。
 */
object ChineseUtils {

    private class Dict(val map: HashMap<String, String>, val maxLen: Int)

    private val s2tDict: Dict by lazy { load("s2t.txt") }
    private val t2sDict: Dict by lazy { load("t2s.txt") }
    private val s2twDict: Dict by lazy { load("t2tw.txt") }

    private var fixed = false
    private var excludeT2s: Set<String> = emptySet()

    private fun load(fileName: String): Dict {
        val map = HashMap<String, String>(1 shl 16)
        var maxLen = 1
        appCtx.assets.open("tc/$fileName").bufferedReader().useLines { lines ->
            for (line in lines) {
                if (line.isBlank()) continue
                val idx = line.indexOf('=')
                if (idx <= 0 || idx == line.length - 1) continue
                val key = line.substring(0, idx)
                map[key] = line.substring(idx + 1)
                if (key.length > maxLen) maxLen = key.length
            }
        }
        return Dict(map, maxLen)
    }

    private fun convert(text: String, dict: Dict, exclude: Set<String> = emptySet()): String {
        if (text.isEmpty()) return text
        val sb = StringBuilder(text.length + 16)
        var i = 0
        while (i < text.length) {
            var len = minOf(dict.maxLen, text.length - i)
            var done = false
            while (len > 1) {
                val key = text.substring(i, i + len)
                val value = dict.map[key]
                if (value != null) {
                    sb.append(if (key in exclude) key else value)
                    i += len
                    done = true
                    break
                }
                len--
            }
            if (!done) {
                val key = text[i].toString()
                val value = dict.map[key]
                sb.append(if (value == null || key in exclude) key else value)
                i++
            }
        }
        return sb.toString()
    }

    fun s2t(content: String): String {
        return convert(convert(content, s2tDict), s2twDict)
    }

    fun t2s(content: String): String {
        if (!fixed) {
            fixT2sDict()
        }
        return convert(content, t2sDict, excludeT2s)
    }

    fun preLoad(async: Boolean, vararg transType: TransType) {
        transType.forEach {
            when (it) {
                TransType.SIMPLE_TO_TRADITIONAL,
                TransType.SIMPLE_TO_TAIWAN,
                TransType.SIMPLE_TO_HONGKONG -> {
                    s2tDict
                    s2twDict
                }
                else -> {
                    t2sDict
                }
            }
        }
    }

    fun unLoad(vararg transType: TransType) {
        // 字典常驻内存，无需卸载
    }

    fun fixT2sDict() {
        fixed = true
        excludeT2s = setOf(
            "槃",
            "划槳", "列根", "雪梨", "雪糕", "多士", "起司", "芝士", "沙芬", "母音",
            "华乐", "民乐", "晶元", "晶片", "映像", "明覆", "明瞭", "新力", "新喻",
            "零錢", "零钱", "離線", "碟片", "模組", "桌球", "案頭", "機車", "電漿",
            "鳳梨", "魔戒", "載入", "菲林", "整合", "變數", "解碼", "散钱", "插水",
            "房屋", "房价", "快取", "德士", "建立", "常式", "席丹", "布殊", "布希",
            "巴哈", "巨集", "夜学", "向量", "半形", "加彭", "列印", "函式", "全形",
            "光碟", "介面", "乳酪", "沈船", "永珍", "演化", "牛油", "相容", "磁碟",
            "菲林", "規則", "酵素", "雷根", "饭盒",
            "路易斯", "非同步", "出租车", "周杰倫", "马铃薯", "馬鈴薯", "機械人", "電單車",
            "電扶梯", "音效卡", "飆車族", "點陣圖", "個入球", "顆進球", "沃尓沃", "晶片集",
            "斯瓦巴", "斜角巷", "战列舰", "快速面", "希特拉", "太空梭", "吐瓦魯", "吉布堤",
            "吉布地", "史太林", "南冰洋", "区域网", "波札那", "解析度", "酷洛米", "金夏沙",
            "魔獸紀元", "高空彈跳", "铁达尼号", "太空战士", "埃及妖后", "吉里巴斯", "附加元件",
            "魔鬼終結者", "純文字檔案", "奇幻魔法Melody", "列支敦斯登"
        )
    }

}
