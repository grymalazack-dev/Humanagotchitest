package com.example.data.local

import androidx.room.TypeConverter
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject

class SoulConverters {

    @TypeConverter
    fun fromTraitsList(traits: List<String>?): String {
        if (traits == null) return "[]"
        val array = JSONArray()
        traits.forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toTraitsList(data: String?): List<String> {
        if (data.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(data)
            val list = mutableListOf<String>()
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromLifeTheme(theme: LifeTheme?): String {
        if (theme == null) return "{}"
        val obj = JSONObject().apply {
            put("themeId", theme.themeId)
            put("wallColor", theme.wallColor)
            put("floorColor", theme.floorColor)
            put("baseboardColor", theme.baseboardColor)
            put("accentColor", theme.accentColor)
            put("primaryColor", theme.primaryColor)
            put("roomType", theme.roomType.name)
            put("wallpaperStyle", theme.wallpaperStyle.name)
            put("vibeDescription", theme.vibeDescription)
        }
        return obj.toString()
    }

    @TypeConverter
    fun toLifeTheme(data: String?): LifeTheme {
        if (data.isNullOrBlank()) {
            return LifeTheme(
                themeId = "default_theme",
                wallColor = 0xFF2A3D34,
                floorColor = 0xFF5D4037,
                baseboardColor = 0xFF3E2723,
                accentColor = 0xFFFFD54F,
                primaryColor = 0xFF4CAF50,
                roomType = RoomType.CLASSROOM,
                wallpaperStyle = WallpaperStyle.SOLID,
                vibeDescription = "Cozy room"
            )
        }
        return try {
            val obj = JSONObject(data)
            LifeTheme(
                themeId = obj.optString("themeId", "theme_default"),
                wallColor = obj.optLong("wallColor", 0xFF2A3D34L),
                floorColor = obj.optLong("floorColor", 0xFF5D4037L),
                baseboardColor = obj.optLong("baseboardColor", 0xFF3E2723L),
                accentColor = obj.optLong("accentColor", 0xFFFFD54FL),
                primaryColor = obj.optLong("primaryColor", 0xFF4CAF50L),
                roomType = try {
                    RoomType.valueOf(obj.optString("roomType", RoomType.CLASSROOM.name))
                } catch (e: Exception) {
                    RoomType.CLASSROOM
                },
                wallpaperStyle = try {
                    WallpaperStyle.valueOf(obj.optString("wallpaperStyle", WallpaperStyle.SOLID.name))
                } catch (e: Exception) {
                    WallpaperStyle.SOLID
                },
                vibeDescription = obj.optString("vibeDescription", "Living space")
            )
        } catch (e: Exception) {
            LifeTheme(
                themeId = "fallback",
                wallColor = 0xFF2A3D34,
                floorColor = 0xFF5D4037,
                baseboardColor = 0xFF3E2723,
                accentColor = 0xFFFFD54F,
                primaryColor = 0xFF4CAF50,
                roomType = RoomType.CLASSROOM,
                wallpaperStyle = WallpaperStyle.SOLID,
                vibeDescription = "Standard space"
            )
        }
    }

    @TypeConverter
    fun fromUniqueMetersList(meters: List<UniqueMeter>?): String {
        if (meters == null) return "[]"
        val array = JSONArray()
        meters.forEach { meter ->
            val obj = JSONObject().apply {
                put("id", meter.id)
                put("name", meter.name)
                put("iconEmoji", meter.iconEmoji)
                put("value", meter.value.toDouble())
                put("optimalMin", meter.optimalMin.toDouble())
                put("optimalMax", meter.optimalMax.toDouble())
                put("decayRatePerSec", meter.decayRatePerSec.toDouble())
                put("direction", meter.direction.name)
                put("criticalConsequence", meter.criticalConsequence)
                put("accentColorHex", meter.accentColorHex)
            }
            array.put(obj)
        }
        return array.toString()
    }

    @TypeConverter
    fun toUniqueMetersList(data: String?): List<UniqueMeter> {
        if (data.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(data)
            val list = mutableListOf<UniqueMeter>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    UniqueMeter(
                        id = obj.optString("id", "meter_$i"),
                        name = obj.optString("name", "Condition"),
                        iconEmoji = obj.optString("iconEmoji", "⚡"),
                        value = obj.optDouble("value", 50.0).toFloat(),
                        optimalMin = obj.optDouble("optimalMin", 25.0).toFloat(),
                        optimalMax = obj.optDouble("optimalMax", 85.0).toFloat(),
                        decayRatePerSec = obj.optDouble("decayRatePerSec", 0.4).toFloat(),
                        direction = try {
                            MeterDirection.valueOf(obj.optString("direction", MeterDirection.DECAYS_DOWN.name))
                        } catch (e: Exception) {
                            MeterDirection.DECAYS_DOWN
                        },
                        criticalConsequence = obj.optString("criticalConsequence", "Critical strain"),
                        accentColorHex = obj.optLong("accentColorHex", 0xFFFFB300L)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromVicesList(vices: List<ViceAction>?): String {
        if (vices == null) return "[]"
        val array = JSONArray()
        vices.forEach { vice ->
            val obj = JSONObject().apply {
                put("id", vice.id)
                put("title", vice.title)
                put("iconEmoji", vice.iconEmoji)
                put("description", vice.description)
                put("satisfactionGain", vice.satisfactionGain.toDouble())
                put("healthImpact", vice.healthImpact.toDouble())
                put("sanityGain", vice.sanityGain.toDouble())
                put("uniqueMeterDelta", vice.uniqueMeterDelta.toDouble())
                put("energyImpact", vice.energyImpact.toDouble())
            }
            array.put(obj)
        }
        return array.toString()
    }

    @TypeConverter
    fun toVicesList(data: String?): List<ViceAction> {
        if (data.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(data)
            val list = mutableListOf<ViceAction>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    ViceAction(
                        id = obj.optString("id", "vice_$i"),
                        title = obj.optString("title", "Vice"),
                        iconEmoji = obj.optString("iconEmoji", "☕"),
                        description = obj.optString("description", "Coping action"),
                        satisfactionGain = obj.optDouble("satisfactionGain", 20.0).toFloat(),
                        healthImpact = obj.optDouble("healthImpact", -5.0).toFloat(),
                        sanityGain = obj.optDouble("sanityGain", 15.0).toFloat(),
                        uniqueMeterDelta = obj.optDouble("uniqueMeterDelta", 20.0).toFloat(),
                        energyImpact = obj.optDouble("energyImpact", 0.0).toFloat()
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromAnimState(state: CharacterAnimState?): String {
        return state?.name ?: CharacterAnimState.IDLE.name
    }

    @TypeConverter
    fun toAnimState(name: String?): CharacterAnimState {
        if (name.isNullOrBlank()) return CharacterAnimState.IDLE
        return try {
            CharacterAnimState.valueOf(name)
        } catch (e: Exception) {
            CharacterAnimState.IDLE
        }
    }

    @TypeConverter
    fun fromLifeStage(stage: LifeStage?): String {
        return stage?.name ?: LifeStage.ADULT.name
    }

    @TypeConverter
    fun toLifeStage(name: String?): LifeStage {
        if (name.isNullOrBlank()) return LifeStage.ADULT
        return try {
            LifeStage.valueOf(name)
        } catch (e: Exception) {
            LifeStage.ADULT
        }
    }
}
