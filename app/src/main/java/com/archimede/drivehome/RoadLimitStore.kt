package com.archimede.drivehome
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

internal data class RoadLimitDataset(val region:String,val timestamp:Long,val rows:Long)
internal class RoadLimitStore(private val context:Context){
 private val directory=File(context.noBackupFilesDir,"road-limits")
 private val active=File(directory,"roads.sqlite")
 companion object {
  const val MAX_BYTES=1_800_000_000L
  const val APPLICATION_ID=1145588813
  val REGIONS=setOf("nord-ovest","nord-est","centro","sud","isole","italy")
 }
 private fun open(file:File)=SQLiteDatabase.openDatabase(file.absolutePath,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
 private fun number(db:SQLiteDatabase,sql:String):Long=db.rawQuery(sql,null).use{require(it.moveToFirst());it.getLong(0)}
 private fun inspect(db:SQLiteDatabase):RoadLimitDataset{
  require(number(db,"PRAGMA application_id")==APPLICATION_ID.toLong()&&number(db,"PRAGMA user_version")==1L)
  val objects=db.rawQuery("SELECT type,name FROM sqlite_master WHERE name NOT LIKE 'sqlite_%'",null).use{c->buildSet{while(c.moveToNext())add(c.getString(0)+":"+c.getString(1))}}
  require(objects==setOf("table:metadata","table:segments","index:segments_cell"))
  fun cols(table:String)=db.rawQuery("PRAGMA table_info("+table+")",null).use{c->buildList{while(c.moveToNext())add(c.getString(1)+":"+c.getString(2).uppercase(java.util.Locale.ROOT))}}
  require(cols("metadata")==listOf("id:INTEGER","region:TEXT","timestamp:INTEGER","rows:INTEGER"))
  require(cols("segments")==listOf("cy:INTEGER","cx:INTEGER","ay:INTEGER","ax:INTEGER","by:INTEGER","bx:INTEGER","forward:INTEGER","backward:INTEGER"))
  return db.rawQuery("SELECT region,timestamp,rows FROM metadata WHERE id=1",null).use{c->
   require(c.moveToFirst())
   RoadLimitDataset(c.getString(0),c.getLong(1),c.getLong(2)).also{require(it.region in REGIONS&&it.timestamp>0&&it.rows in 1L..100_000_000L&&!c.moveToNext())}
  }
 }
 suspend fun info():RoadLimitDataset?=withContext(Dispatchers.IO){if(!active.isFile)null else runCatching{open(active).use{inspect(it)}}.getOrNull()}
 /** Copy a user-selected official archive, validate and atomically replace; never delete the source. */
 suspend fun install(uri:Uri):RoadLimitDataset=withContext(Dispatchers.IO){
  check(directory.mkdirs()||directory.isDirectory)
  val temp=File.createTempFile("limits-",".sqlite.tmp",directory)
  try{
   var total=0L
   val input=context.contentResolver.openInputStream(uri)?:error("file unavailable")
   input.use{raw->GZIPInputStream(raw).use{gz->FileOutputStream(temp).use{out->
    val buffer=ByteArray(128*1024)
    while(true){
     coroutineContext.ensureActive()
     val n=gz.read(buffer);if(n<0)break
     total+=n;require(total<=MAX_BYTES&&directory.usableSpace>32*1024*1024L)
     out.write(buffer,0,n)
    }
    out.fd.sync()
   }}}
   require(total>=4096)
   val data=open(temp).use{db->
    val meta=inspect(db)
    require(RoadLimitPolicy.freshData(meta.timestamp,System.currentTimeMillis()))
    require(db.rawQuery("PRAGMA quick_check(1)",null).use{it.moveToFirst()&&it.getString(0)=="ok"})
    require(number(db,"SELECT count(*) FROM segments")==meta.rows)
    meta
   }
   coroutineContext.ensureActive()
   Files.move(temp.toPath(),active.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
   data
  }finally{temp.delete()}
 }
 suspend fun lookup(f:LimitFix):Int?=withContext(Dispatchers.IO){
  val now=android.os.SystemClock.elapsedRealtime()
  if(!active.isFile||!RoadLimitPolicy.usable(f,now))return@withContext null
  runCatching{
   open(active).use database@{db->
    val meta=db.rawQuery("SELECT timestamp FROM metadata WHERE id=1",null).use{if(it.moveToFirst())it.getLong(0)else 0L}
    if(!RoadLimitPolicy.freshData(meta,System.currentTimeMillis()))return@database null
    val rows=linkedSetOf<LimitSegment>();var count=0
    val lowY=RoadLimitPolicy.cell(f.lat-.001);val highY=RoadLimitPolicy.cell(f.lat+.001)
    val lowX=RoadLimitPolicy.cell(f.lon-.001);val highX=RoadLimitPolicy.cell(f.lon+.001)
    for(y in lowY..highY){
     db.rawQuery("SELECT ay,ax,by,bx,forward,backward FROM segments WHERE cy=? AND cx BETWEEN ? AND ? LIMIT 4097",arrayOf(y.toString(),lowX.toString(),highX.toString())).use{c->
      while(c.moveToNext()){
       if(++count>RoadLimitPolicy.MAX_ROWS)return@database null
       val r=LimitSegment(c.getInt(0),c.getInt(1),c.getInt(2),c.getInt(3),c.getInt(4),c.getInt(5))
       if(r.ay !in -85_000_000..85_000_000||r.by !in -85_000_000..85_000_000||r.ax !in -180_000_000..180_000_000||r.bx !in -180_000_000..180_000_000||r.forward !in 0..150||r.backward !in 0..150)return@database null
       rows.add(r)
      }
     }
    }
    RoadLimitPolicy.match(f,android.os.SystemClock.elapsedRealtime(),rows.toList())
   }
  }.getOrNull()
 }
}
