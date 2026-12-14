package com.chronodisrup.omniremote

import java.net.HttpURLConnection
import java.net.URL
import java.io.BufferedReader
import java.io.InputStreamReader

data class RemoteProfile(val source:String,val category:String,val manufacturer:String,val model:String,val path:String,val rawUrl:String)
data class IrButton(val name:String,val carrierHz:Int,val timings:IntArray,val source:String)

object RemoteDatabase {
    private const val FLIPPER_TREE="https://api.github.com/repos/flipperdevices/IRDB/git/trees/dev?recursive=1"
    private const val FLIPPER_RAW="https://raw.githubusercontent.com/flipperdevices/IRDB/dev/"
    private const val PROBONO_INDEX="https://cdn.jsdelivr.net/gh/probonopd/irdb@master/codes/index"

    private fun get(url:String):String {
        val c=(URL(url).openConnection() as HttpURLConnection)
        c.connectTimeout=12000;c.readTimeout=20000;c.setRequestProperty("User-Agent","Chrono-OMNIREMOTE/1.0")
        try { require(c.responseCode in 200..299){"HTTP ${c.responseCode}"};return BufferedReader(InputStreamReader(c.inputStream)).use{it.readText()} }
        finally { c.disconnect() }
    }
    private fun jsonString(s:String,key:String):String? {
        val re=Regex("\""+Regex.escape(key)+"\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")
        return re.find(s)?.groupValues?.get(1)?.replace("\\/","/")?.replace("\\\"","\"")
    }
    fun searchFlipper(query:String):List<RemoteProfile> {
        val q=query.trim().lowercase()
        val json=get(FLIPPER_TREE)
        return Regex("\\{[^{}]*\"path\"\\s*:\\s*\"([^\"]+\\.ir)\"[^{}]*}").findAll(json).mapNotNull { m ->
            val path=m.groupValues[1]
            if(!path.startsWith("database/categories/")) return@mapNotNull null
            val parts=path.removePrefix("database/categories/").split("/")
            val searchable=parts.joinToString(" ").lowercase()
            if(q.isNotEmpty() && !searchable.contains(q)) return@mapNotNull null
            RemoteProfile("Flipper IRDB",parts.getOrNull(0) ?: "Other",parts.getOrNull(1) ?: "Unknown",parts.last().removeSuffix(".ir"),path,FLIPPER_RAW+path)
        }.take(100).toList()
    }
    fun searchProbonoIndex(query:String):List<RemoteProfile> {
        val q=query.trim().lowercase()
        return get(PROBONO_INDEX).lineSequence().map(String::trim).filter{it.isNotEmpty() && !it.startsWith("#")}.filter{q.isEmpty() || it.lowercase().contains(q)}.take(100).map { entry ->
            val path=if(entry.startsWith("codes/")) entry else "codes/$entry"
            val p=entry.removePrefix("codes/").split("/")
            RemoteProfile("probonopd/irdb",p.getOrNull(1) ?: "Unknown",p.getOrNull(0) ?: "Unknown",p.lastOrNull() ?: entry,path,"https://cdn.jsdelivr.net/gh/probonopd/irdb@master/$path")
        }.toList()
    }
    fun fetchFlipper(profile:RemoteProfile):List<IrButton> = parseFlipper(get(profile.rawUrl),profile.rawUrl)
    fun parseFlipper(text:String,source:String):List<IrButton> {
        val blocks=text.split(Regex("(?m)^#\\s*$"))
        return blocks.mapNotNull { block ->
            val name=Regex("(?m)^name:\\s*(.+)$").find(block)?.groupValues?.get(1)?.trim() ?: return@mapNotNull null
            val type=Regex("(?m)^type:\\s*(.+)$").find(block)?.groupValues?.get(1)?.trim()
            if(type!="raw") return@mapNotNull null
            val freq=Regex("(?m)^frequency:\\s*(\\d+)").find(block)?.groupValues?.get(1)?.toIntOrNull() ?: 38000
            val data=Regex("(?m)^data:\\s*(.+)$").find(block)?.groupValues?.get(1) ?: return@mapNotNull null
            val timings=data.trim().split(Regex("\\s+")).mapNotNull{it.toIntOrNull()}.toIntArray()
            if(timings.isEmpty() || timings.size>2000 || timings.any{it !in 1..100000}) null else IrButton(name,freq,timings,source)
        }
    }
    fun probonoCsvUrl(profile:RemoteProfile)=profile.rawUrl
}
