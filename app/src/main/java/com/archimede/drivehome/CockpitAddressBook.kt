package com.archimede.drivehome

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import org.json.JSONArray
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class CockpitPlaces(val home:String="",val work:String="",val favorites:List<String> = emptyList(),val names:Map<String,String> = emptyMap())

/** Explicitly saved addresses only; distinct key and encrypted blob, never reads legacy navigation data. */
internal class CockpitAddressBook(context:Context){
 private val prefs=context.getSharedPreferences("cockpit-addresses-v1",Context.MODE_PRIVATE)
 private val alias="drivehome-cockpit-addresses-v1"
 private fun key(create:Boolean):SecretKey{
  val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  (store.getKey(alias,null) as? SecretKey)?.let{return it}
  check(create)
  return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
   init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
  }.generateKey()
 }
 fun load():Result<CockpitPlaces> = runCatching{
  val stored=prefs.getString("ciphertext",null)?:return@runCatching CockpitPlaces()
  require(stored.length<=40000)
  val bytes=Base64.decode(stored,Base64.NO_WRAP)
  require(bytes.size>28)
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,bytes.copyOfRange(0,12)))
  val json=JSONObject(String(cipher.doFinal(bytes.copyOfRange(12,bytes.size)),Charsets.UTF_8))
  val items=json.optJSONArray("favorites")?:JSONArray()
  val favorites=(0 until minOf(items.length(),12)).map{DestinationLaunchPolicy.clean(items.optString(it))}.filter{it.isNotBlank()}.distinct()
  val names=json.optJSONObject("favoriteNames")
  CockpitPlaces(DestinationLaunchPolicy.clean(json.optString("home")),DestinationLaunchPolicy.clean(json.optString("work")),favorites,
   favorites.mapNotNull{address->names?.optString(address)?.trim()?.take(80)?.takeIf{it.isNotBlank()}?.let{address to it}}.toMap())
 }
 fun save(value:CockpitPlaces):Boolean=runCatching{
  // Fail closed on unreadable existing data: never silently replace it.
  load().getOrThrow()
  val json=JSONObject().put("home",DestinationLaunchPolicy.clean(value.home)).put("work",DestinationLaunchPolicy.clean(value.work))
   .put("favorites",JSONArray(value.favorites.map{DestinationLaunchPolicy.clean(it)}.filter{it.isNotBlank()}.distinct().take(12)))
  val names=JSONObject()
  value.favorites.take(12).forEach{address->value.names[address]?.trim()?.take(80)?.takeIf{it.isNotBlank()}?.let{names.put(address,it)}}
  json.put("favoriteNames",names)
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.ENCRYPT_MODE,key(true));require(cipher.iv.size==12)
  prefs.edit().putString("ciphertext",Base64.encodeToString(cipher.iv+cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)).commit()
 }.getOrDefault(false)
}
