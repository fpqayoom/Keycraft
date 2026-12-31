package com.keycraft.keyboard

import android.content.Context

/**
 * One-time, non-destructive migration from the legacy mobile and PC layout stores.
 *
 * Legacy stores are deliberately retained during the transition. The migration
 * copies compatible data into the universal store and never clears old preferences.
 */
object UniversalLayoutMigration {
    private const val PREFS = "keycraft_universal_migration"
    private const val COMPLETE = "legacy_layouts_copied_v1"

    data class Result(
        val migratedMobileLayouts: Int,
        val migratedPcLayouts: Int,
        val activeLayoutId: String?,
        val alreadyComplete: Boolean
    )

    @Synchronized
    fun migrateIfNeeded(context: Context): Result {
        val appContext = context.applicationContext
        val marker = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (marker.getBoolean(COMPLETE, false)) {
            return Result(0, 0, UnifiedKeyboardStore.active(appContext)?.id, true)
        }

        // Preserve an already selected universal layout; never replace user choice.
        val existingActive = UnifiedKeyboardStore.active(appContext)
        var mobileCount = 0
        var pcCount = 0

        val legacyLayouts = LayoutStore.getLayouts(appContext)
        val activeLegacy = LayoutStore.getActive(appContext)
        // A clean install should start from the current universal KeyCraft keyboard,
        // not import the obsolete legacy "Default QWERTY" seed as a separate layout.
        val freshDefaultInstall = existingActive == null &&
            UnifiedKeyboardStore.all(appContext).isEmpty() &&
            legacyLayouts.size == 1 && legacyLayouts.single().id == "default-qwerty"

        legacyLayouts.forEach { saved ->
            if (freshDefaultInstall) return@forEach
            if (UnifiedKeyboardStore.get(appContext, saved.id) != null) return@forEach
            val editable = AdvancedKeyStore.get(appContext, saved)
            val converted = UnifiedKeyboardLayoutAdapter.fromMobile(
                editable,
                saved.name,
                KeyboardFormFactor.UNIVERSAL
            ).copy(
                id = saved.id,
                name = saved.name,
                languageTag = when (saved.preset) {
                    "Arabic" -> "ar"
                    "Chinese" -> "zh"
                    else -> "en"
                }
            )
            if (UnifiedKeyboardStore.save(appContext, converted)) mobileCount++
        }

        val legacyPcLayouts = PcCustomLayoutStore.all(appContext)
        val activePc = PcCustomLayoutStore.active(appContext)
        legacyPcLayouts.forEach { saved ->
            if (UnifiedKeyboardStore.get(appContext, saved.id) != null) return@forEach
            val converted = UnifiedKeyboardLayoutAdapter.fromPcCustom(saved).copy(
                id = saved.id,
                formFactor = KeyboardFormFactor.UNIVERSAL
            )
            if (UnifiedKeyboardStore.save(appContext, converted)) pcCount++
        }

        var activeId = existingActive?.id
        if (activeId == null) {
            // When the legacy PC Full profile is active, prefer its custom profile
            // if one was selected. Otherwise keep the old PC Full renderer as a
            // safe fallback instead of silently switching the user to QWERTY.
            val legacyPcIsActive = activeLegacy.preset == "PC Full"
            activeId = when {
                freshDefaultInstall -> CustomKeyboardPanelStore.mainLayout(appContext)?.id
                legacyPcIsActive && activePc != null &&
                    UnifiedKeyboardStore.get(appContext, activePc.id) != null -> activePc.id
                legacyPcIsActive -> null
                UnifiedKeyboardStore.get(appContext, activeLegacy.id) != null -> activeLegacy.id
                else -> UnifiedKeyboardStore.all(appContext).firstOrNull()?.id
            }
        }
        if (activeId != null) UnifiedKeyboardStore.setActive(appContext, activeId)

        // Mark only after all migration writes have been attempted. Legacy data
        // remains intact and can still be used as a fallback if a copy was rejected.
        marker.edit().putBoolean(COMPLETE, true).commit()

        return Result(mobileCount, pcCount, activeId, false)
    }
}
