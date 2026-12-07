package com.archimede.driveroad.android

import android.content.Context
import android.os.Looper
import com.archimede.driveroad.*
import java.io.Closeable
import java.io.InputStream
import java.nio.file.Path

/** Expected size and digest come from independently trusted metadata.
 * Trusted expanded SQLite metadata; gzip imports additionally require trusted compressed metadata. */
data class TrustedRoadArchive(val region:String,val format:DatasetFormat,
    val sha256:String,val bytes:Long,val sourceSha256:String?=null){
    init{
        require(region.matches(Regex("[a-z-]{1,32}")))
        require(sha256.matches(Regex("[0-9a-f]{64}")) && bytes in 1..8_000_000_000L)
        if(format==DatasetFormat.DRIVEROAD_V2_PILOT)
            require(sourceSha256?.matches(Regex("[0-9a-f]{64}"))==true)
        else require(sourceSha256==null)
    }
    internal fun check(info:DatasetInfo){
        require(info.region==region && info.format==format && info.sourceSha256==sourceSha256)
    }
}

/** App-private non-backup storage, one worker and one selected archive per region.
 * Host closes active sessions before changing the active archive and owns GPS lifecycle. */
class AndroidRoadArchiveManager(context:Context):Closeable{
    private val owner=Thread.currentThread()
    private val root:Path=context.applicationContext.noBackupFilesDir.toPath().resolve("driveroad")
    private var session:AndroidRoadSession?=null
    private var closed=false
    init{checkWorker()}
    private fun checkWorker(){
        check(!closed && Thread.currentThread()===owner && Looper.myLooper()!=Looper.getMainLooper()){
            "archive manager requires one background worker"
        }
    }
    private fun store(spec:TrustedRoadArchive)=VerifiedDatasetStore(root.resolve(spec.region))
    private fun validate(path:Path,spec:TrustedRoadArchive){
        AndroidRoadSqlConnection.open(path).use{sql->
            sql.checkIntegrity()
            spec.check(RoadDatasetReader.open(sql).info)
        }
    }
    /** Caller owns input. Does not change the active pointer. */
    fun install(input:InputStream,spec:TrustedRoadArchive){
        checkWorker();check(session==null){"close active session first"}
        store(spec).install(input,spec.sha256,spec.bytes){validate(it,spec)}
    }
    /** Install a trusted gzip payload without changing the active archive.
     * Both compressed and expanded byte counts and hashes are mandatory.
     * Caller owns input and must ensure sufficient private storage. */
    fun installGzip(input:InputStream,spec:TrustedRoadArchive,gzipSha256:String,gzipBytes:Long){
        checkWorker();check(session==null){"close active session first"}
        store(spec).installGzip(input,gzipSha256,gzipBytes,spec.sha256,spec.bytes){validate(it,spec)}
    }
    /** Also used for explicit rollback to a previously installed trusted archive. */
    fun activate(spec:TrustedRoadArchive){
        checkWorker();check(session==null){"close active session first"}
        store(spec).activate(spec.sha256,spec.bytes){validate(it,spec)}
    }
    fun open(specs:List<TrustedRoadArchive>):AndroidRoadSession{
        checkWorker();check(session==null){"session already open"}
        require(specs.size in 1..16 && specs.map{it.region}.distinct().size==specs.size)
        val connections=mutableListOf<AndroidRoadSqlConnection>()
        try{
            val readers=specs.map{spec->
                val path=requireNotNull(store(spec).active(spec.sha256,spec.bytes)){"no active archive"}
                val sql=AndroidRoadSqlConnection.open(path)
                connections.add(sql)
                RoadDatasetReader.open(sql).also{spec.check(it.info)}
            }
            // No positive turn-evidence provider yet; never enable cross-way
            // transitions based on the incomplete restriction research index.
            val result=AndroidRoadSession(connections,RegionalRoadReader(readers)){
                session=null
            }
            session=result
            return result
        }catch(t:Throwable){
            connections.asReversed().forEach{try{it.close()}catch(c:Throwable){t.addSuppressed(c)}}
            throw t
        }
    }
    override fun close(){
        check(Thread.currentThread()===owner){"wrong worker"}
        if(closed)return
        try{session?.close()}finally{closed=true}
    }
}

/** Synchronous experimental session; caller supplies GPS fixes on the owner worker.
 * No GPS acquisition or persisted positions. UI reads a revocable, fresh limit only. */
class AndroidRoadSession internal constructor(
    private val connections:List<AndroidRoadSqlConnection>,
    private val reader:RegionalRoadReader,
    private val onClose:()->Unit
):Closeable{
    private val owner=Thread.currentThread()
    private val live=LiveRoadLimit(ContinuityMatcher(reader))
    private var closed=false
    private fun checkWorker(){
        check(!closed && Thread.currentThread()===owner && Looper.myLooper()!=Looper.getMainLooper())
    }
    fun candidates(fix:GpsFix,radiusM:Double,nowWallMs:Long):CandidateBatch{
        checkWorker()
        if(!fix.isValid())return CandidateBatch(CandidateStatus.INVALID_FIX)
        return reader.query(fix.latitude,fix.longitude,radiusM,nowWallMs)
    }
    fun observe(fix:GpsFix,nowElapsedMs:Long,nowWallMs:Long):ContinuityResult{
        checkWorker()
        return live.observe(fix,nowElapsedMs,nowWallMs)
    }
    /** UI-safe point-in-time read. Host must poll and clear on expiry; do not
     * render a cached observe() result or reuse a previous non-null value. */
    fun currentLimit(nowElapsedMs:Long,nowWallMs:Long):SpeedLimit.Known?=
        live.currentLimit(nowElapsedMs,nowWallMs)
    /** Thread-safe; immediately revoke display and in-flight publication. */
    fun invalidateLocation(){live.invalidate()}
    fun reset(){checkWorker();live.reset()}
    override fun close(){
        check(Thread.currentThread()===owner){"wrong worker"}
        if(closed)return
        live.reset()
        var failure:Throwable?=null
        for(sql in connections.asReversed()){
            try{sql.close()}catch(t:Throwable){
                val previous=failure
                if(previous==null)failure=t else previous.addSuppressed(t)
            }
        }
        closed=true
        onClose()
        failure?.let{throw it}
    }
}
