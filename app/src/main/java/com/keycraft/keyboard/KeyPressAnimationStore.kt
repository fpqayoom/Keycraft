package com.keycraft.keyboard

import android.content.Context

enum class KeyPressAnimationStyle { SCALE, GLOW, RIPPLE }

data class KeyPressAnimationConfig(val enabled:Boolean=true,val style:KeyPressAnimationStyle=KeyPressAnimationStyle.SCALE,val intensity:Float=0.55f,val durationMs:Long=115L)

object KeyPressAnimationStore {
 private const val PREFS="keycraft_key_animations"
 fun load(context:Context):KeyPressAnimationConfig {
  val p=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
  val style=runCatching { KeyPressAnimationStyle.valueOf(p.getString("style","SCALE") ?: "SCALE") }.getOrDefault(KeyPressAnimationStyle.SCALE)
  return KeyPressAnimationConfig(p.getBoolean("enabled",true),style,p.getFloat("intensity",0.55f).coerceIn(0.1f,1f),p.getLong("duration",115L).coerceIn(60L,260L))
 }
 fun save(context:Context,c:KeyPressAnimationConfig) { context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putBoolean("enabled",c.enabled).putString("style",c.style.name).putFloat("intensity",c.intensity.coerceIn(0.1f,1f)).putLong("duration",c.durationMs.coerceIn(60L,260L)).apply() }
}
