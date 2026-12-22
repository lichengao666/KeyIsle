package com.example.keyisle_android

internal data class Candidate(val line:Int,val values:Map<String,String>,val warning:String="")

internal object BatchParser {
    private val separators=listOf("\t","----","|",",","，")

    // Quoted spreadsheet cells may contain delimiters and doubled quotes.
    private fun cells(line:String,delimiter:String):List<String>{
        if(delimiter !in listOf(",","，","\t"))return line.split(delimiter)
        val parts=mutableListOf<String>()
        val cell=StringBuilder()
        var quoted=false
        var i=0
        while(i<line.length){
            val c=line[i++]
            when {
                c=='"' && quoted && line.getOrNull(i)=='"' -> {cell.append('"');i++}
                c=='"' && (quoted || cell.isEmpty()) -> quoted=!quoted
                !quoted && c==delimiter.first() -> {parts+=cell.toString();cell.clear()}
                else -> cell.append(c)
            }
        }
        require(!quoted){"引号未闭合，请检查原文"}
        return parts+cell.toString()
    }

    fun parse(text:String):List<Candidate>{
        require(text.isNotBlank()){"请先粘贴账号信息"}
        require(text.length<=131072){"文本过长，请分批添加"}
        val rows=mutableListOf<Candidate>()
        val block=mutableListOf<String>()
        val seen=mutableSetOf<String>()
        var first=1
        var header:List<String>?=null
        var separator=""
        fun flush(){
            if(block.isEmpty())return
            val result=runCatching{PasteParser.parse(block.joinToString("\n"))}.getOrNull()
            rows+=Candidate(first,result?.values.orEmpty(),when{
                result==null -> "格式不明确，请核对原文并补填"
                result.uncertain.isNotEmpty() -> "含未确定字段，请核对"
                else -> ""
            })
            block.clear()
            seen.clear()
        }
        for((index,raw) in text.removePrefix("\uFEFF").lineSequence().withIndex()){
            require(rows.size<=100){"每批最多 100 条，请分批添加"}
            if(raw.isBlank() || raw.trim() in listOf("---","====","-----")){
                flush()
                continue
            }
            val key=PasteParser.start(raw)
            val delimiter=header?.let{separator} ?: separators.firstOrNull{it in raw}
            if(key==null && "恢复码" !in seen && "备注" !in seen && delimiter!=null || header!=null){
                flush()
                val values=runCatching{cells(raw,requireNotNull(delimiter))}.getOrNull()
                if(values==null){
                    rows+=Candidate(index+1,emptyMap(),"引号未闭合，请检查原文")
                    continue
                }
                val names=values.map{PasteParser.column(it)}
                if(header==null && rows.isEmpty() && ("账号" in names || "名称" in names) && "密码" in names){
                    require(names.none{it==null} && names.distinct().size==names.size){"表头有未知或重复字段，请检查列名"}
                    header=names.filterNotNull()
                    separator=requireNotNull(delimiter)
                    continue
                }
                val keys=header ?: if(values.size==2) listOf("账号","密码") else listOf("名称","账号","密码")
                if(keys.size!=values.size)rows+=Candidate(index+1,emptyMap(),"列数不符，请检查分隔符")
                else rows+=Candidate(index+1,keys.zip(values).toMap())
                continue
            }
            if(key in listOf("名称","账号") && (key in seen || "密码" in seen))flush()
            if(block.isEmpty())first=index+1
            if(key!=null)seen+=key
            block+=raw
        }
        flush()
        require(rows.isNotEmpty()){"没有识别到账号记录"}
        require(rows.size<=100){"每批最多 100 条，请分批添加"}
        return rows
    }
}

internal fun accountKey(name:String,user:String)=name.trim().lowercase() to user.trim()


