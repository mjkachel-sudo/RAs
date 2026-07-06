package com.trelleborg.tewra.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.trelleborg.tewra.model.HazardCategory
import com.trelleborg.tewra.model.RiskAssessment

class RiskRepository(context: Context) {
    private val prefs = context.getSharedPreferences("tew_ra_store", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadLibrary(): MutableList<HazardCategory> {
        val json = prefs.getString(KEY_LIBRARY, null)
        if (json.isNullOrBlank()) return SeedLibrary.create()
        return runCatching {
            val type = object : TypeToken<MutableList<HazardCategory>>() {}.type
            gson.fromJson<MutableList<HazardCategory>>(json, type) ?: SeedLibrary.create()
        }.getOrElse { SeedLibrary.create() }
    }

    fun saveLibrary(library: List<HazardCategory>) {
        prefs.edit().putString(KEY_LIBRARY, gson.toJson(library)).apply()
    }

    fun loadAssessments(): MutableList<RiskAssessment> {
        val json = prefs.getString(KEY_ASSESSMENTS, null)
        if (json.isNullOrBlank()) return mutableListOf()
        return runCatching {
            val type = object : TypeToken<MutableList<RiskAssessment>>() {}.type
            gson.fromJson<MutableList<RiskAssessment>>(json, type) ?: mutableListOf()
        }.getOrElse { mutableListOf() }
    }

    fun saveAssessments(assessments: List<RiskAssessment>) {
        prefs.edit().putString(KEY_ASSESSMENTS, gson.toJson(assessments)).apply()
    }

    companion object {
        private const val KEY_LIBRARY = "hazard_library"
        private const val KEY_ASSESSMENTS = "risk_assessments"
    }
}
