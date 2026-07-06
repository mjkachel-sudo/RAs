package com.trelleborg.tewra.model

import java.util.UUID

data class HazardCategory(
    val id: String = UUID.randomUUID().toString(),
    var name: String,
    var hazards: MutableList<HazardTemplate> = mutableListOf()
)

data class HazardTemplate(
    val id: String = UUID.randomUUID().toString(),
    var title: String,
    var defaultRisk: String = "",
    var defaultPeopleAtRisk: String = DEFAULT_PEOPLE_AT_RISK,
    var defaultControls: String = DEFAULT_CONTROLS,
    var defaultSeverity: Int = 3,
    var defaultLikelihood: Int = 2,
    var defaultActions: String = "",
    var defaultActionOwnerAndDue: String = ""
)

data class RiskItem(
    val id: String = UUID.randomUUID().toString(),
    var hazard: String = "",
    var risk: String = "",
    var whoAtRisk: String = DEFAULT_PEOPLE_AT_RISK,
    var existingControls: String = DEFAULT_CONTROLS,
    var severity: Int = 3,
    var likelihood: Int = 2,
    var additionalActions: String = "",
    var actionOwnerAndDue: String = "",
    var residualSeverity: Int = 3,
    var residualLikelihood: Int = 1
) {
    val initialRating: Int get() = severity.coerceIn(1, 6) * likelihood.coerceIn(1, 6)
    val residualRating: Int get() = residualSeverity.coerceIn(1, 6) * residualLikelihood.coerceIn(1, 6)
}

data class RiskAssessment(
    val id: String = UUID.randomUUID().toString(),
    var activity: String = "",
    var location: String = "",
    var assessmentDate: String = todayAsText(),
    var assessor: String = "",
    var operators: String = "",
    var departmentManager: String = "",
    var plantManager: String = "",
    var hseOfficer: String = "",
    var reviewDates: MutableList<String> = mutableListOf("", "", "", ""),
    var categoryName: String = "",
    var hazards: MutableList<RiskItem> = mutableListOf(),
    var raNumber: String = "",
    var finalised: Boolean = false,
    var createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis(),
    var signatures: MutableMap<String, String> = mutableMapOf()
)

fun RiskAssessment.deepCopy(): RiskAssessment = copy(
    reviewDates = reviewDates.toMutableList(),
    hazards = hazards.map { it.copy() }.toMutableList(),
    signatures = signatures.toMutableMap()
)

fun HazardTemplate.toRiskItem(): RiskItem = RiskItem(
    hazard = title,
    risk = if (defaultRisk.isBlank()) "Potential injury or ill health associated with $title." else defaultRisk,
    whoAtRisk = defaultPeopleAtRisk,
    existingControls = defaultControls,
    severity = defaultSeverity.coerceIn(1, 6),
    likelihood = defaultLikelihood.coerceIn(1, 6),
    additionalActions = defaultActions,
    actionOwnerAndDue = defaultActionOwnerAndDue,
    residualSeverity = defaultSeverity.coerceIn(1, 6),
    residualLikelihood = 1
)

enum class RiskBand(val label: String) {
    INSIGNIFICANT("Insignificant"),
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    CRITICAL("Critical")
}

fun riskBand(rating: Int): RiskBand = when {
    rating <= 6 -> RiskBand.INSIGNIFICANT
    rating <= 12 -> RiskBand.LOW
    rating <= 29 -> RiskBand.MEDIUM
    rating <= 35 -> RiskBand.HIGH
    else -> RiskBand.CRITICAL
}

fun todayAsText(): String {
    val formatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.UK)
    return formatter.format(java.util.Date())
}

const val DEFAULT_PEOPLE_AT_RISK =
    "Operators, setters, maintenance personnel, cleaners and other persons working in the area."

const val DEFAULT_CONTROLS =
    "• Operators are trained, competent and authorised where required.\n" +
        "• The relevant SOP and safe system of work are followed.\n" +
        "• Equipment is inspected, maintained and defects are reported.\n" +
        "• Suitable PPE is provided and used where required.\n" +
        "• The work area is kept tidy and access routes are kept clear."
