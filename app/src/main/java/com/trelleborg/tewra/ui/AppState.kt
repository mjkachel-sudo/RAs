package com.trelleborg.tewra.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.trelleborg.tewra.data.RiskRepository
import com.trelleborg.tewra.model.HazardCategory
import com.trelleborg.tewra.model.HazardTemplate
import com.trelleborg.tewra.model.RiskAssessment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileOutputStream

class AppState(context: Context) {
    private val appContext = context.applicationContext
    private val repository = RiskRepository(appContext)

    var categories by mutableStateOf(repository.loadLibrary())
        private set

    var assessments by mutableStateOf(repository.loadAssessments())
        private set

    fun newAssessment(): RiskAssessment = RiskAssessment()

    fun getAssessment(id: String): RiskAssessment? = assessments.firstOrNull { it.id == id }

    fun saveAssessment(assessment: RiskAssessment) {
        assessment.updatedAt = System.currentTimeMillis()
        assessments = assessments.filterNot { it.id == assessment.id }.toMutableList().apply {
            add(0, assessment)
        }
        repository.saveAssessments(assessments)
    }

    fun deleteAssessment(id: String) {
        assessments = assessments.filterNot { it.id == id }.toMutableList()
        repository.saveAssessments(assessments)
        File(appContext.filesDir, "signatures/$id").deleteRecursively()
    }

    fun saveLibrary() {
        repository.saveLibrary(categories)
    }

    fun addCategory(name: String) {
        val cleaned = name.trim()
        if (cleaned.isBlank()) return
        categories = (categories + HazardCategory(name = cleaned)).toMutableList()
        saveLibrary()
    }

    fun updateCategory(updated: HazardCategory) {
        categories = categories.map { if (it.id == updated.id) updated else it }.toMutableList()
        saveLibrary()
    }

    fun deleteCategory(id: String) {
        categories = categories.filterNot { it.id == id }.toMutableList()
        saveLibrary()
    }

    fun addHazard(categoryId: String, hazard: HazardTemplate) {
        val category = categories.firstOrNull { it.id == categoryId } ?: return
        val updated = category.copy(hazards = (category.hazards + hazard).toMutableList())
        updateCategory(updated)
    }

    fun updateHazard(categoryId: String, hazard: HazardTemplate) {
        val category = categories.firstOrNull { it.id == categoryId } ?: return
        val updated = category.copy(
            hazards = category.hazards.map { if (it.id == hazard.id) hazard else it }.toMutableList()
        )
        updateCategory(updated)
    }

    fun deleteHazard(categoryId: String, hazardId: String) {
        val category = categories.firstOrNull { it.id == categoryId } ?: return
        val updated = category.copy(hazards = category.hazards.filterNot { it.id == hazardId }.toMutableList())
        updateCategory(updated)
    }

    fun attachSignature(assessment: RiskAssessment, role: String, bitmap: Bitmap): RiskAssessment {
        val signatureFolder = File(appContext.filesDir, "signatures/${assessment.id}")
        signatureFolder.mkdirs()
        val imageFile = File(signatureFolder, "${role.replace(Regex("[^A-Za-z0-9]"), "_")}.png")
        FileOutputStream(imageFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        val updated = assessment.copy(signatures = assessment.signatures.toMutableMap().apply {
            put(role, imageFile.absolutePath)
        })
        saveAssessment(updated)
        return updated
    }

    fun clearSignature(assessment: RiskAssessment, role: String): RiskAssessment {
        assessment.signatures[role]?.let { File(it).delete() }
        val updated = assessment.copy(signatures = assessment.signatures.toMutableMap().apply { remove(role) })
        saveAssessment(updated)
        return updated
    }

    fun loadSignature(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }
}
