package com.archimede.drivehome

/** Five Home slots. Existing saved favorites beyond the limit are never deleted. */
internal object HomeFavoritesPolicy {
 const val LIMIT=5
 fun canAdd(savedCount:Int)=savedCount<LIMIT
 fun <T> slots(favorites:List<T>,suggestions:List<T>):List<T?>{
  val visible=(favorites+suggestions).distinct().take(LIMIT)
  return visible+List(LIMIT-visible.size){null}
 }
}
