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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.coroutineContext

internal data class RoadLimitDataset(val region:String,val timestamp:Long,val rows:Long,val bytes:Long=0)
internal class RoadLimitStore(private val context:Context){
 private val directory=File(context.noBackupFilesDir,"road-limits")
 private val legacy=File(directory,"roads.sqlite")
 private val mutex=Mutex()
 private data class Installed(val file:File,val data:RoadLimitDataset)
 private var catalog:List<Installed>?=null
 private data class Grid(val lowY:Int,val highY:Int,val lowX:Int,val highX:Int)
 private data class CachedRows(val grid:Grid,val rows:RegionalLimitRows,val elapsed:Long,val wall:Long)
 private var cachedRows:CachedRows?=null
 companion object {
  const val MAX_BYTES=1_800_000_000L
  const val APPLICATION_ID=1145588813
  val REGIONS=linkedSetOf("nord-ovest","nord-est","centro","sud","isole","italy")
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
 private fun regionFile(region:String):File{
  require(region in REGIONS)
  return File(directory,"roads-$region.sqlite")
 }
 private fun readInstalled(file:File)=Installed(file,open(file).use{inspect(it)}.copy(bytes=file.length()))
 /** Preserve the v1 archive via same-directory atomic rename; if unavailable, read it in place. */
 private fun installed():List<Installed>{
  catalog?.let{return it}
  val result=linkedMapOf<String,Installed>()
  for(region in REGIONS){
   val file=regionFile(region)
   if(file.isFile){
    val entry=readInstalled(file)
    require(entry.data.region==region)
    result[region]=entry
   }
  }
  if(legacy.isFile){
   val entry=readInstalled(legacy)
   if(entry.data.region !in result){
    val target=regionFile(entry.data.region)
    val migrated=runCatching{Files.move(legacy.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE);entry.copy(file=target)}.getOrDefault(entry)
    result[entry.data.region]=migrated
   }
  }
  return REGIONS.mapNotNull{result[it]}.also{catalog=it}
 }
 suspend fun info():List<RoadLimitDataset> = withContext(Dispatchers.IO){
  mutex.withLock{installed().map{it.data}}
 }
 /** Experimental shadow reader shares the existing catalog mutex. Open validated
  * app-private v1 files read-only, with no second archive or migration of data
  * beyond the store's existing legacy-file handling. Caller owns one worker. */
 suspend fun <T> withShadowReader(block:(com.archimede.driveroad.RegionalRoadReader)->T):T=mutex.withLock{
  val connections=mutableListOf<com.archimede.driveroad.android.AndroidRoadSqlConnection>()
  try{
   val readers=installed().map{entry->
    val sql=com.archimede.driveroad.android.AndroidRoadSqlConnection.open(entry.file.toPath())
    connections.add(sql)
    com.archimede.driveroad.RoadDatasetReader.open(sql).also{
     require(it.info.format==com.archimede.driveroad.DatasetFormat.DRIVEHOME_V1&&
      it.info.region==entry.data.region&&it.info.timestampMs==entry.data.timestamp)
    }
   }
   block(com.archimede.driveroad.RegionalRoadReader(readers))
  }finally{connections.asReversed().forEach{it.close()}}
 }
 /** Explicit removal of only the named region, never the source file selected via SAF. */
 suspend fun remove(region:String)=withContext(Dispatchers.IO){
  mutex.withLock{
   val selected=installed().firstOrNull{it.data.region==region}?:return@withLock
   catalog=null;cachedRows=null
   if(legacy.isFile&&selected.file!=legacy&&readInstalled(legacy).data.region==region)check(legacy.delete())
   check(selected.file.delete())
  }
 }
 /** Copy a user-selected official archive, validate and atomically replace only its own region. */
 suspend fun install(uri:Uri):RoadLimitDataset=withContext(Dispatchers.IO){mutex.withLock{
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
   val target=regionFile(data.region)
   Files.move(temp.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
   catalog=null;cachedRows=null
   if(legacy.isFile&&runCatching{readInstalled(legacy).data.region==data.region}.getOrDefault(false))legacy.delete()
   data.copy(bytes=target.length())
  }finally{temp.delete()}
 }}
 suspend fun lookup(f:LimitFix):LimitResult=withContext(Dispatchers.IO){mutex.withLock{
  val now=android.os.SystemClock.elapsedRealtime()
  if(!RoadLimitPolicy.usable(f,now))return@withLock LimitResult(LimitStatus.SLOW)
  try{
   val entries=installed()
   if(entries.isEmpty())return@withLock LimitResult(LimitStatus.NO_ARCHIVE)
   val wall=System.currentTimeMillis()
   if(entries.none{RoadLimitPolicy.freshData(it.data.timestamp,wall)})return@withLock LimitResult(LimitStatus.EXPIRED)
   val grid=Grid(RoadLimitPolicy.cell(f.lat-.001),RoadLimitPolicy.cell(f.lat+.001),RoadLimitPolicy.cell(f.lon-.001),RoadLimitPolicy.cell(f.lon+.001))
   val cache=cachedRows?.takeIf{it.grid==grid&&now-it.elapsed in 0L..5000L&&wall-it.wall in 0L..5000L&&entries.all{e->RoadLimitPolicy.freshData(e.data.timestamp,it.wall)==RoadLimitPolicy.freshData(e.data.timestamp,wall)}}
   val rows=cache?.rows?:RegionalLimitRows().also{pool->
    for(entry in entries){
     coroutineContext.ensureActive()
     val fresh=RoadLimitPolicy.freshData(entry.data.timestamp,wall)
     val ok=open(entry.file).use database@{db->
      for(y in grid.lowY..grid.highY){
       db.rawQuery("SELECT ay,ax,by,bx,forward,backward FROM segments WHERE cy=? AND cx BETWEEN ? AND ? LIMIT 4097",arrayOf(y.toString(),grid.lowX.toString(),grid.highX.toString())).use{cursor->
        while(cursor.moveToNext()){
         val row=LimitSegment(cursor.getInt(0),cursor.getInt(1),cursor.getInt(2),cursor.getInt(3),cursor.getInt(4),cursor.getInt(5))
         if(!pool.add(row,fresh))return@database false
        }
       }
      }
      true
     }
     if(!ok)return@withLock LimitResult(LimitStatus.ERROR)
     if(!RoadLimitPolicy.usable(f,android.os.SystemClock.elapsedRealtime()))return@withLock LimitResult(LimitStatus.SLOW)
    }
    cachedRows=CachedRows(grid,pool,now,wall)
   }
   val completed=android.os.SystemClock.elapsedRealtime()
   if(!RoadLimitPolicy.usable(f,completed))LimitResult(LimitStatus.SLOW)else rows.diagnose(f,completed)
  }catch(e:kotlinx.coroutines.CancellationException){throw e}
   catch(_:Exception){catalog=null;cachedRows=null;LimitResult(LimitStatus.ERROR)}
 }}
}
