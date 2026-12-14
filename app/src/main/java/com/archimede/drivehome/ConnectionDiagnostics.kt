package com.archimede.drivehome

/** Local diagnostic codes; never copy exception messages, URLs or account data. */
internal object ConnectionDiagnostics {
 fun failure(stage:String,error:Throwable?):String {
  val cause=if(error is java.util.concurrent.ExecutionException)error.cause?:error else error
  val kind=when(cause){
   is SecurityException->"SECURITY_EXCEPTION"
   is java.util.concurrent.CancellationException->"CANCELLED"
   is java.util.concurrent.TimeoutException->"TIMEOUT"
   is IllegalArgumentException->"INVALID_ARGUMENT"
   is IllegalStateException->"ILLEGAL_STATE"
   is InterruptedException->"INTERRUPTED"
   null->"UNKNOWN"
   else->"OTHER_EXCEPTION"
  }
  return "$stage:$kind"
 }
}
