package com.example.data

import android.content.Context
import android.net.Uri
import com.example.ui.theme.ExpressiveColorDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/**
 * Lightweight, dependency-free JSON backup & restore utility using org.json.
 * Strictly validates every field and enforces a safe file size cap before applying.
 */
object BackupManager {

    const val SUGGESTED_FILENAME = "PixelQsControl_Backup.json"
    private const val BACKUP_FORMAT_VERSION = 1
    private const val APP_IDENTIFIER = "Pixel Qs control You 3"
    private const val MAX_BACKUP_BYTES = 512 * 1024

    sealed interface ImportOutcome {
        data class Success(val snapshot: AppPrefsSnapshot) : ImportOutcome
        data object InvalidFormat : ImportOutcome
        data object ReadError : ImportOutcome
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        snapshot: AppPrefsSnapshot
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val json = serialize(snapshot)
            val bytes = json.toByteArray(StandardCharsets.UTF_8)
            val output = context.contentResolver.openOutputStream(uri, "wt") ?: return@runCatching false
            output.use { stream ->
                stream.write(bytes)
                stream.flush()
            }
            true
        }.getOrDefault(false)
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        fallback: AppPrefsSnapshot
    ): ImportOutcome = withContext(Dispatchers.IO) {
        val rawText = runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
            input.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BACKUP_BYTES) return@runCatching null
                    buffer.write(chunk, 0, read)
                }
                buffer.toString(StandardCharsets.UTF_8.name())
            }
        }.getOrNull() ?: return@withContext ImportOutcome.ReadError

        val parsed = deserialize(rawText, fallback)
        if (parsed != null) ImportOutcome.Success(parsed) else ImportOutcome.InvalidFormat
    }

    fun serialize(snapshot: AppPrefsSnapshot): String {
        val root = JSONObject().apply {
            put("app", APP_IDENTIFIER)
            put("version", BACKUP_FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("activePaletteId", snapshot.activePaletteId)
            put("dynamicWallpaperEnabled", snapshot.dynamicWallpaperEnabled)
            put("amoledDeepBlack", snapshot.amoledDeepBlack)
            put("blockSystemShade", snapshot.blockSystemShade)
            put("appLanguage", snapshot.appLanguage.name)
            put("themeMode", snapshot.themeMode.name)

            put("triggerPosition", snapshot.triggerPosition.name)
            put("triggerHeightDp", snapshot.triggerHeightDp.coerceIn(24, 64))
            put("showTriggerGuide", snapshot.showTriggerGuide)

            put("tileHeightDp", snapshot.tileHeightDp.coerceIn(AppPreferences.MIN_TILE_HEIGHT_DP, AppPreferences.MAX_TILE_HEIGHT_DP))
            put(
                "brightnessHeightDp",
                snapshot.brightnessHeightDp.coerceIn(
                    AppPreferences.MIN_BRIGHTNESS_HEIGHT_DP,
                    AppPreferences.MAX_BRIGHTNESS_HEIGHT_DP
                )
            )
            put(
                "panelOpacity",
                snapshot.panelOpacity.coerceIn(
                    AppPreferences.MIN_PANEL_OPACITY,
                    AppPreferences.MAX_PANEL_OPACITY
                ).toDouble()
            )
            put(
                "tileInactiveOpacity",
                snapshot.tileInactiveOpacity.coerceIn(
                    AppPreferences.MIN_TILE_INACTIVE_OPACITY,
                    AppPreferences.MAX_TILE_INACTIVE_OPACITY
                ).toDouble()
            )
            put("animationSpeed", snapshot.animationSpeed.name)
            put("holidayDecorationsEnabled", snapshot.holidayDecorationsEnabled)
            if (snapshot.userName.isNotBlank()) put("userName", snapshot.userName.trim().take(28))

            val tilesArray = JSONArray()
            snapshot.tileLayout.forEach { placement ->
                tilesArray.put(
                    JSONObject().apply {
                        put("id", placement.id.name)
                        put("isLarge", placement.isLarge)
                        put("page", placement.page.coerceIn(0, 1))
                        put("order", placement.order.coerceAtLeast(0))
                        put("visible", placement.visible)
                    }
                )
            }
            put("tileLayout", tilesArray)
        }
        return root.toString(2)
    }

    fun deserialize(rawJson: String, fallback: AppPrefsSnapshot): AppPrefsSnapshot? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)

            val recognizedKeys = listOf(
                "activePaletteId",
                "tileHeightDp",
                "brightnessHeightDp",
                "panelOpacity",
                "tileInactiveOpacity",
                "animationSpeed",
                "tileLayout",
                "themeMode",
                "triggerHeightDp",
                "triggerPosition",
                "amoledDeepBlack",
                "blockSystemShade"
            )
            val appMatches = root.optString("app") == APP_IDENTIFIER
            val hasRecognizedKey = recognizedKeys.any { root.has(it) }
            if (!appMatches && !hasRecognizedKey) return null

            val validPaletteIds = ExpressiveColorDatabase.palettes.map { it.id }.toSet()
            val rawPalette = root.optString("activePaletteId", fallback.activePaletteId)
            val paletteId = if (rawPalette in validPaletteIds) rawPalette else fallback.activePaletteId

            val appLanguage = parseEnum(root.optString("appLanguage"), fallback.appLanguage)
            val themeMode = parseEnum(root.optString("themeMode"), fallback.themeMode)
            val triggerPosition = parseEnum(root.optString("triggerPosition"), fallback.triggerPosition)
            val animationSpeed = parseEnum(root.optString("animationSpeed"), fallback.animationSpeed)

            val triggerHeight = if (root.has("triggerHeightDp")) {
                root.optInt("triggerHeightDp", fallback.triggerHeightDp).coerceIn(24, 64)
            } else fallback.triggerHeightDp

            val tileHeight = if (root.has("tileHeightDp")) {
                root.optInt("tileHeightDp", fallback.tileHeightDp)
                    .coerceIn(AppPreferences.MIN_TILE_HEIGHT_DP, AppPreferences.MAX_TILE_HEIGHT_DP)
            } else fallback.tileHeightDp

            val brightnessHeight = if (root.has("brightnessHeightDp")) {
                root.optInt("brightnessHeightDp", fallback.brightnessHeightDp)
                    .coerceIn(AppPreferences.MIN_BRIGHTNESS_HEIGHT_DP, AppPreferences.MAX_BRIGHTNESS_HEIGHT_DP)
            } else fallback.brightnessHeightDp

            val panelOpacity = if (root.has("panelOpacity")) {
                val parsedDouble = root.optDouble("panelOpacity", fallback.panelOpacity.toDouble())
                if (parsedDouble.isFinite()) {
                    parsedDouble.toFloat().coerceIn(AppPreferences.MIN_PANEL_OPACITY, AppPreferences.MAX_PANEL_OPACITY)
                } else {
                    fallback.panelOpacity
                }
            } else fallback.panelOpacity

            val tileInactiveOpacity = if (root.has("tileInactiveOpacity")) {
                val parsedDouble = root.optDouble("tileInactiveOpacity", fallback.tileInactiveOpacity.toDouble())
                if (parsedDouble.isFinite()) {
                    parsedDouble.toFloat().coerceIn(
                        AppPreferences.MIN_TILE_INACTIVE_OPACITY,
                        AppPreferences.MAX_TILE_INACTIVE_OPACITY
                    )
                } else {
                    fallback.tileInactiveOpacity
                }
            } else fallback.tileInactiveOpacity

            val parsedLayout = parseTileLayout(root.optJSONArray("tileLayout")) ?: fallback.tileLayout

            fallback.copy(
                activePaletteId = paletteId,
                dynamicWallpaperEnabled = if (root.has("dynamicWallpaperEnabled")) {
                    root.optBoolean("dynamicWallpaperEnabled", fallback.dynamicWallpaperEnabled)
                } else fallback.dynamicWallpaperEnabled,
                amoledDeepBlack = if (root.has("amoledDeepBlack")) {
                    root.optBoolean("amoledDeepBlack", fallback.amoledDeepBlack)
                } else fallback.amoledDeepBlack,
                blockSystemShade = if (root.has("blockSystemShade")) {
                    root.optBoolean("blockSystemShade", fallback.blockSystemShade)
                } else fallback.blockSystemShade,
                appLanguage = appLanguage,
                themeMode = themeMode,
                triggerPosition = triggerPosition,
                triggerHeightDp = triggerHeight,
                tileHeightDp = tileHeight,
                brightnessHeightDp = brightnessHeight,
                panelOpacity = panelOpacity,
                tileInactiveOpacity = tileInactiveOpacity,
                animationSpeed = animationSpeed,
                showTriggerGuide = if (root.has("showTriggerGuide")) {
                    root.optBoolean("showTriggerGuide", fallback.showTriggerGuide)
                } else fallback.showTriggerGuide,
                holidayDecorationsEnabled = if (root.has("holidayDecorationsEnabled")) {
                    root.optBoolean("holidayDecorationsEnabled", fallback.holidayDecorationsEnabled)
                } else fallback.holidayDecorationsEnabled,
                userName = if (root.has("userName")) {
                    root.optString("userName", fallback.userName).trim().take(28)
                } else fallback.userName,
                tileLayout = parsedLayout
            )
        }.getOrNull()
    }

    private fun parseTileLayout(array: JSONArray?): List<TilePlacement>? {
        if (array == null || array.length() == 0) return null
        val seenIds = HashSet<TileId>()
        val result = ArrayList<TilePlacement>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val idName = obj.optString("id")
            val tileId = runCatching { TileId.valueOf(idName) }.getOrNull() ?: continue
            if (!seenIds.add(tileId)) continue
            result.add(
                TilePlacement(
                    id = tileId,
                    isLarge = obj.optBoolean("isLarge", tileId.defaultLarge),
                    page = obj.optInt("page", tileId.defaultPage).coerceIn(0, 1),
                    order = obj.optInt("order", i).coerceAtLeast(0),
                    visible = obj.optBoolean("visible", true)
                )
            )
        }
        if (result.isEmpty()) return null
        val missing = TileLayoutDefaults.defaultPlacements().filter { it.id !in seenIds }
        return result + missing
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String, fallback: T): T {
        if (raw.isBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
