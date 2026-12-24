package com.example.keyisle_android

/** Computed only from display names. No changes to saved tags or account data. */
internal data class AutoGroup(val title:String,val ids:Set<String>,val color:Int)

private val rules=listOf(
    "QQ" to "qq|企鹅邮箱",
    "微信" to "微信|wechat|weixin",
    "Google" to "google|谷歌|gmail|youtube",
    "银行" to "银行|bank|信用卡|储蓄卡|借记卡|工行|建行|农行|中行|招行|交行|农商行|邮储|工商行|icbc|ccb|cmb",
    "支付宝" to "支付宝|alipay",
    "Apple" to "apple|苹果|icloud",
    "微软" to "微软|microsoft|outlook|hotmail|office365",
    "GitHub" to "github",
    "淘宝" to "淘宝|天猫|taobao",
    "京东" to "京东|jd.com",
    "抖音" to "抖音|douyin|tiktok",
    "微博" to "微博|weibo",
    "百度" to "百度|baidu",
    "邮箱" to "邮箱|邮件|mail|163.com|126.com"
).map{(title,keywords)->title to keywords.split('|')}

private val suffix=Regex("""[\s_#\-（(【]{0,6}(?:个人版|个人|工作|备用|主号|小号|大号|主账号|副账号|账号|账户|公司|家庭|[0-9]{1,2})[)）】]{0,2}$""")

private fun baseName(name:String):String {
    var base=name
    repeat(3){
        val match=suffix.find(base) ?: return base
        val prefix=base.take(match.range.first).trimEnd()
        if(prefix.isEmpty() || (prefix.last().isDigit() && match.value.first().isDigit()))return base
        base=prefix
    }
    return base
}

internal fun autoGroups(records:List<Pair<String,String>>):List<AutoGroup>{
    val groups=linkedMapOf<String,MutableSet<String>>()
    val titles=mutableMapOf<String,String>()
    for((id,raw) in records){
        val name=raw.trim()
        if(name.isBlank())continue
        val normalized=java.text.Normalizer.normalize(name,java.text.Normalizer.Form.NFKC)
            .lowercase().replace(" ","")
        if(normalized.all{it.isDigit()})continue
        val matches=rules.filter{(_,words)->words.any{normalized.contains(it)}}.map{it.first}
        val labels=matches.ifEmpty{listOf(baseName(name))}
        for(label in labels){
            if(label.all{it.isDigit()})continue
            val key=label.lowercase()
            titles.putIfAbsent(key,label)
            groups.getOrPut(key){linkedSetOf()}.add(id)
        }
    }
    return groups.map{(key,ids)->
        val index=rules.indexOfFirst{it.first.lowercase()==key}
        AutoGroup(titles.getValue(key),ids,if(index>=0)index%5 else Math.floorMod(key.hashCode(),5))
    }.sortedByDescending{it.ids.size}
}


