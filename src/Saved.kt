package local.redprobe
data class Saved(val id:String,val token:String,val title:String)
fun saved(items:Map<String,*>)=items.keys.filter{it.startsWith("owner")}.mapNotNull{key->
 val id=key.removePrefix("owner")
 val token=items[key] as? String ?: return@mapNotNull null
 val title=items["history$token"] as? String ?: return@mapNotNull null
 if(id.isEmpty() || token.isBlank() || title.isBlank() || items.containsKey("exclude$id"))null
 else Saved(id,token,title)
}.sortedBy{it.title}
