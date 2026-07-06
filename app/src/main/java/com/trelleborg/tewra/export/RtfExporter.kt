package com.trelleborg.tewra.export

import android.content.Context
import android.net.Uri
import com.trelleborg.tewra.model.RiskAssessment

object RtfExporter {
    fun write(context: Context, uri: Uri, assessment: RiskAssessment) {
        val rtf = buildString {
            append("{\\rtf1\\ansi\\deff0\n")
            append("{\\fonttbl{\\f0 Arial;}}\n")
            append("\\fs22\\b Risk Assessment: ")
            append(escape(assessment.raNumber.ifBlank { "TEW_RA_XX_XXX" }))
            append("\\b0\\par\n\\par\n")
            appendField("Activity", assessment.activity)
            appendField("Location", assessment.location)
            appendField("Date of Assessment", assessment.assessmentDate)
            appendField("Assessor(s)", assessment.assessor)
            appendField("Operator(s)", assessment.operators)
            appendField("Department Manager", assessment.departmentManager)
            appendField("Plant Manager", assessment.plantManager)
            appendField("HSE Officer", assessment.hseOfficer)
            append("\\par\\b Review dates\\b0\\par\n")
            assessment.reviewDates.forEachIndexed { index, date -> append("${index + 1}. ${escape(date)}\\par\n") }
            append("\\par\\b Risk rating matrix\\b0\\par\n")
            append("1-6 Insignificant; 7-12 Low; 13-29 Medium; 30-35 High; 36 Critical. Ratings above 12 require action.\\par\\par\n")
            append("\\b Hazards and controls\\b0\\par\n")
            assessment.hazards.forEachIndexed { index, item ->
                append("\\par\\b ${index + 1}. ${escape(item.hazard)}\\b0\\par\n")
                appendField("Risk", item.risk)
                appendField("Who is at risk", item.whoAtRisk)
                appendField("Existing control measures", item.existingControls)
                appendField("Initial rating", "Severity ${item.severity} × Likelihood ${item.likelihood} = ${item.initialRating}")
                appendField("Additional actions", item.additionalActions)
                appendField("By who and when", item.actionOwnerAndDue)
                appendField("Residual rating", "Severity ${item.residualSeverity} × Likelihood ${item.residualLikelihood} = ${item.residualRating}")
            }
            append("}")
        }
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(rtf) }
            ?: error("Unable to open destination file")
    }

    private fun StringBuilder.appendField(label: String, value: String) {
        append("\\b ${escape(label)}: \\b0 ${escape(value)}\\par\n")
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace("{", "\\{")
        .replace("}", "\\}")
        .replace("\n", "\\line ")
}
