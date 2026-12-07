package com.archimede.driveroad

/** Negative evidence only. A complete independently verified positive provider is
 * still required for ALLOWED. This index cannot certify legal routes. Host verifies
 * trusted hash and opens read-only SQLite on the same single worker as the matcher. */
class RestrictionFilter private constructor(
    private val sql:RoadSqlConnection, private val sourceHash:String,
    private val globalUnknown:Boolean, private val positive:TurnEvidenceProvider?
):TurnEvidenceProvider {
    private fun exists(statement:String,args:List<Long>):Boolean {
        var found=false
        sql.query(statement,args){found=true}
        return found
    }
    override fun evaluate(from:SegmentCandidate,fromDirection:Direction,
                          to:SegmentCandidate,toDirection:Direction):TurnEvidence {
        if(from.dataset!=to.dataset || from.dataset.format!=DatasetFormat.DRIVEROAD_V2_PILOT ||
            from.dataset.region!="nord-est" || from.dataset.sourceSha256!=sourceHash)
            return TurnEvidence.UNKNOWN
        val f=from.wayId ?: return TurnEvidence.UNKNOWN
        val t=to.wayId ?: return TurnEvidence.UNKNOWN
        val via= (if(fromDirection==Direction.FORWARD)from.toNode else from.fromNode) ?: return TurnEvidence.UNKNOWN
        val start=if(toDirection==Direction.FORWARD)to.fromNode else to.toNode
        val endPoint=if(fromDirection==Direction.FORWARD)Pair(from.by,from.bx) else Pair(from.ay,from.ax)
        val startPoint=if(toDirection==Direction.FORWARD)Pair(to.ay,to.ax) else Pair(to.by,to.bx)
        if(f<=0 || t<=0 || via<=0 || via!=start || endPoint!=startPoint) return TurnEvidence.UNKNOWN
        // Complex cases must be evaluated before simple rules, as exceptions may
        // modify the applicability of a seemingly unconditional restriction.
        if(globalUnknown || exists("SELECT 1 FROM uncertain_way WHERE id IN (?,?) LIMIT 1",listOf(f,t)) ||
            exists("SELECT 1 FROM uncertain_node WHERE id=? LIMIT 1",listOf(via)))
            return TurnEvidence.UNKNOWN
        val only=mutableSetOf<Long>();var blocked=false;var rows=0
        sql.query("SELECT kind,to_way FROM rule WHERE from_way=? AND via_node=? LIMIT 129",listOf(f,via)){row->
            rows++
            val dest=row.long(1);require(dest>0)
            when(row.text(0)){
                "NO" -> if(dest==t)blocked=true
                "ONLY" -> only.add(dest)
                else -> throw IllegalArgumentException("bad restriction kind")
            }
        }
        if(rows>128 || only.size>1) return TurnEvidence.UNKNOWN
        if(blocked || only.isNotEmpty() && t !in only) return TurnEvidence.FORBIDDEN
        // Even a matching ONLY relation is not proof of access/permission.
        return positive?.evaluate(from,fromDirection,to,toDirection) ?: TurnEvidence.UNKNOWN
    }
    companion object {
        const val APP_ID=0x44525254L
        private fun scalar(sql:RoadSqlConnection,statement:String):Long {
            var n:Long?=null
            sql.query(statement,emptyList()){require(n==null);n=it.long(0)}
            return requireNotNull(n)
        }
        fun open(sql:RoadSqlConnection,expectedSourceSha256:String,expectedRawSha256:String,
                 positive:TurnEvidenceProvider?=null):RestrictionFilter {
            require(expectedSourceSha256.matches(Regex("[0-9a-f]{64}")) &&
                expectedRawSha256.matches(Regex("[0-9a-f]{64}")))
            require(scalar(sql,"PRAGMA application_id")==APP_ID && scalar(sql,"PRAGMA user_version")==1L)
            val tables=mutableSetOf<String>();var index=false
            sql.query("SELECT type,name FROM sqlite_master WHERE name NOT LIKE 'sqlite_%'",emptyList()){row->
                when(row.text(0)){
                    "table" -> tables.add(requireNotNull(row.text(1)))
                    "index" -> if(row.text(1)=="rule_lookup")index=true
                    else -> throw IllegalArgumentException("unexpected object")
                }
            }
            require(tables==setOf("metadata","rule","uncertain_way","uncertain_node") && index)
            val meta=mutableMapOf<String,String>()
            sql.query("SELECT key,value FROM metadata LIMIT 17",emptyList()){row->
                val k=requireNotNull(row.text(0));val v=requireNotNull(row.text(1))
                require(meta.size<16 && k.length<=128 && v.length<=4096 && meta.put(k,v)==null)
            }
            require(meta["source_sha256"]==expectedSourceSha256 && meta["raw_sha256"]==expectedRawSha256 &&
                meta["schema"]=="1" && meta["region"]=="nord-est" && meta["license"]=="ODbL-1.0" &&
                meta["status"]=="negative-evidence-only" && meta["global_unknown"] in setOf("0","1"))
            return RestrictionFilter(sql,expectedSourceSha256,meta["global_unknown"]=="1",positive)
        }
    }
}
