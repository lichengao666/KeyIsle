package com.example.keyisle_android

internal data class PasteResult(val values:Map<String,String>,val uncertain:Set<String>)

internal object PasteParser {
    private val aliases = mapOf(
        "名称" to "名称|银行名称|银行|平台|网站|应用名称|应用|平台名称|网站名称|site|platform|name",
        "账号" to "账号|帐号|账户|用户名|登录账号|登录邮箱|邮箱|手机号|username|user|account|login|email",
        "密码" to "支付密码|取款密码|登录密码|密码|口令|password|pwd|pass",
        "备用邮箱" to "备用邮箱|备份邮箱|辅助邮箱|backup email|recovery email",
        "绑定手机" to "绑定手机号?|绑定手机号码|手机号码|phone|mobile",
        "安全码" to "邮箱安全码|安全码|安全代码|security code",
        "恢复码" to "恢复码|备份码|恢复代码|recovery codes?",
        "备注" to "备注|说明|notes?"
    )
    private val label=Regex("""(?:^|(?<![，,；; \t])[，,；; \t]+)("""+aliases.values.joinToString("|")+""")[ \t]*(?:为|是|[:：=])[ \t]*""",RegexOption.IGNORE_CASE)
    private val natural=Regex("""^我的(.{1,36}?)(?:账号|帐号|账户)(?:是|为)""")
    private val patterns=aliases.mapValues { Regex(it.value,RegexOption.IGNORE_CASE) }

    fun column(s:String)=patterns.entries.firstOrNull{it.value.matches(s.trim())}?.key
    fun start(s:String):String? {
        val line=s.trimStart()
        if(natural.containsMatchIn(line))return "名称"
        return label.find(line)?.takeIf{it.range.first==0}?.let{column(it.groupValues[1])}
    }

    fun parse(text:String):PasteResult {
        require(text.length<=16384){"文本过长，请只复制一条账号信息"}
        val lines=text.lines().filterNot{it.isBlank()}
        require(lines.isNotEmpty()){"请先复制账号信息"}
        val values=linkedMapOf<String,String>()
        val unsure=mutableSetOf<String>()
        fun add(key:String,value:String){
            require(key !in values){"检测到重复字段，请一次只复制一个账号"}
            values[key]=value
        }
        var previous=""
        val unknown=mutableListOf<String>()
        for(raw in lines){
            var line=raw.trimStart()
            natural.find(line)?.let{
                add("名称",it.groupValues[1])
                line="账号："+line.substring(it.value.length)
            }
            val matches=label.findAll(line).toList()
            if(matches.firstOrNull()?.range?.first!=0){
                if(previous=="恢复码" || previous=="备注")
                    values[previous]=values.getValue(previous).let{if(it.isEmpty())raw else it+"\n"+raw}
                else unknown+=raw
                continue
            }
            matches.forEachIndexed { i,m ->
                val key=patterns.entries.first{it.value.matches(m.groupValues[1])}.key
                val value=line.substring(m.range.last+1,matches.getOrNull(i+1)?.range?.first?:line.length)
                add(key,if(key=="密码")value else value.trim())
                previous=key
            }
        }
        if(values.isEmpty()){
            val parts=if(lines.size==1){
                val delimiter=listOf("----","\t","|").firstOrNull{it in lines[0]}
                if(delimiter!=null)lines[0].split(delimiter) else lines
            }else lines
            require(parts.size in 2..3 && parts.none{it.isBlank()} &&
                !(lines.size>1 && lines.count{"----" in it || '\t' in it || '|' in it}>1)){
                "请将账号、密码分行，或按名称、账号、密码分三行复制"
            }
            if(parts.size==3)add("名称",parts.first().trim())
            add("账号",parts[parts.lastIndex-1].trim())
            add("密码",parts.last())
        } else if(unknown.isNotEmpty()){
            if(unknown.size==1 && "名称" !in values && lines.first()==unknown.first()){
                add("名称",unknown.single())
                unsure+="名称"
            }else{
                values["备注"]=(listOfNotNull(values["备注"])+unknown).joinToString("\n")
                unsure+="备注"
            }
        }
        val nonEmpty=values.filterValues{it.isNotBlank()}
        require(nonEmpty.isNotEmpty()){"未识别到有效内容"}
        return PasteResult(nonEmpty,unsure)
    }
}




