package com.example.keyisle_android

import org.json.JSONObject

private val privateLabel=Regex("密码|口令|密钥|安全码|恢复码|验证码|备份码|私钥|security code|recovery code|backup code|password|passcode|passphrase|pwd|secret|token|cvv|cvc|\\bpin\\b",RegexOption.IGNORE_CASE)
private val allowedTypes=setOf("普通文本","多行文本","手机号","邮箱","网址","日期")

internal fun searchableField(type:String,label:String)=
    type in allowedTypes && !privateLabel.containsMatchIn(label)

internal data class SearchEntry(val row:JSONObject,val columns:List<Pair<String,String>>)

internal fun searchEntry(row:JSONObject,tags:Map<String,String>):SearchEntry{
    // Explicit allowlist. Never stringify the record or include secret field values.
    val columns=buildList {
        add("名称" to row.str("name"))
        add("账号" to row.str("user"))
        row.ids().forEach{id->tags[id]?.let{add("标签" to it)}}
        add("备注" to row.str("note"))
        row.rows("fields").forEach{f->
            val label=f.str("name")
            if(searchableField(f.str("type"),label)){
                add("自定义字段" to label)
                add("自定义字段" to f.str("value"))
            }
        }
    }
    return SearchEntry(row,columns)
}

internal fun matchColumns(columns:List<Pair<String,String>>,terms:List<String>):Pair<Int,String>?{
    val sources=linkedSetOf<String>()
    var score=0
    for(term in terms){
        var best=Int.MAX_VALUE
        var source=""
        for((label,value) in columns){
            val start=value.indexOf(term,ignoreCase=true)
            if(start<0)continue
            val rank=(if(value.length==term.length)0 else if(start==0)2 else 4)+if(label=="名称")0 else 1
            if(rank<best){best=rank;source=label}
        }
        if(best==Int.MAX_VALUE)return null
        score+=best
        sources+=source
    }
    return score to sources.joinToString("、")
}

