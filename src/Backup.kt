package local.redprobe
import java.io.*
import java.security.MessageDigest

data class Play(val id:String,val title:String,val time:Long)
data class Archive(val rules:Rules,val excluded:Map<String,String>,val plays:List<Play>){
    companion object {
        const val MAX=16*1024*1024
        private fun digest(data:ByteArray)=MessageDigest.getInstance("SHA-256").digest(data)
        fun read(input:InputStream):Archive {
            val buffer=ByteArrayOutputStream()
            val chunk=ByteArray(8192)
            while(true){
                val n=input.read(chunk)
                if(n<0)break
                require(n>0 && buffer.size()+n<=MAX)
                buffer.write(chunk,0,n)
            }
            val bytes=buffer.toByteArray()
            require(bytes.size>32)
            val body=bytes.copyOf(bytes.size-32)
            require(digest(body).contentEquals(bytes.copyOfRange(body.size,bytes.size)))
            return DataInputStream(body.inputStream()).run {
                require(readUTF()=="RedProbe/1")
                val r=Rules(readInt(),readInt(),readInt())
                fun count(max:Int)=readInt().also{ require(it in 0..max) }
                fun id()=readUTF().also{require(it.length in 1..256 && it.none(Char::isISOControl))}
                fun title()=readUTF().also{require(it.length<=4096)}
                val ex=mutableMapOf<String,String>()
                repeat(count(10000)){require(ex.put(id(),title())==null)}
                val rows=List(count(200000)){Play(id(),title(),readLong().also{require(it>0 && it<=System.currentTimeMillis()+86400000L)})}
                require(available()==0)
                Archive(r,ex,rows)
            }
        }
    }
    fun encode():ByteArray {
        val b=ByteArrayOutputStream()
        DataOutputStream(b).use{
            it.writeUTF("RedProbe/1")
            it.writeInt(rules.days);it.writeInt(rules.trigger);it.writeInt(rules.percent)
            it.writeInt(excluded.size)
            for((id,title) in excluded){it.writeUTF(id);it.writeUTF(title);require(b.size()<=MAX-32)}
            it.writeInt(plays.size)
            for(p in plays){it.writeUTF(p.id);it.writeUTF(p.title);it.writeLong(p.time);require(b.size()<=MAX-32)}
        }
        val bytes=b.toByteArray()
        return (bytes+digest(bytes)).also{require(read(it.inputStream())==this)}
    }
}
