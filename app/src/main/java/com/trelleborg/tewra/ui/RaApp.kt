package com.trelleborg.tewra.ui

import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Signature
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trelleborg.tewra.model.HazardCategory
import com.trelleborg.tewra.model.HazardTemplate
import com.trelleborg.tewra.model.RiskAssessment
import com.trelleborg.tewra.model.RiskBand
import com.trelleborg.tewra.model.RiskItem
import com.trelleborg.tewra.model.deepCopy
import com.trelleborg.tewra.model.riskBand
import com.trelleborg.tewra.model.toRiskItem

private enum class AppScreen { HOME, EDITOR, LIBRARY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskAssessmentApp(
    state: AppState,
    onExportPdf: (RiskAssessment) -> Unit,
    onExportRtf: (RiskAssessment) -> Unit
) {
    var screen by remember { mutableStateOf(AppScreen.HOME) }
    var editingId by remember { mutableStateOf<String?>(null) }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            assessments = state.assessments,
            onCreate = {
                val assessment = state.newAssessment()
                state.saveAssessment(assessment)
                editingId = assessment.id
                screen = AppScreen.EDITOR
            },
            onOpen = { assessment ->
                editingId = assessment.id
                screen = AppScreen.EDITOR
            },
            onOpenLibrary = { screen = AppScreen.LIBRARY },
            onDelete = { state.deleteAssessment(it) }
        )
        AppScreen.EDITOR -> {
            val assessment = editingId?.let { state.getAssessment(it) }
            if (assessment == null) {
                screen = AppScreen.HOME
            } else {
                EditorScreen(
                    assessment = assessment,
                    categories = state.categories,
                    onBack = { screen = AppScreen.HOME },
                    onPersist = { state.saveAssessment(it) },
                    onSignatureSave = { current, role, bitmap -> state.attachSignature(current, role, bitmap) },
                    onSignatureClear = { current, role -> state.clearSignature(current, role) },
                    onExportPdf = onExportPdf,
                    onExportRtf = onExportRtf
                )
            }
        }
        AppScreen.LIBRARY -> LibraryScreen(
            categories = state.categories,
            onBack = { screen = AppScreen.HOME },
            onAddCategory = state::addCategory,
            onUpdateCategory = state::updateCategory,
            onDeleteCategory = state::deleteCategory,
            onAddHazard = state::addHazard,
            onUpdateHazard = state::updateHazard,
            onDeleteHazard = state::deleteHazard
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    assessments: List<RiskAssessment>,
    onCreate: () -> Unit,
    onOpen: (RiskAssessment) -> Unit,
    onOpenLibrary: () -> Unit,
    onDelete: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TEW Risk Assessment") },
                actions = {
                    IconButton(onClick = onOpenLibrary) {
                        Icon(Icons.Default.LibraryBooks, contentDescription = "Hazard library")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreate) {
                Icon(Icons.Default.Add, contentDescription = "New risk assessment")
            }
        }
    ) { padding ->
        if (assessments.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No risk assessments yet", style = MaterialTheme.typography.titleLarge)
                Text("Create a draft, choose hazards from the library, then enter the RA number only when finalising.")
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onCreate) { Text("Create first RA") }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(assessments, key = { it.id }) { assessment ->
                    AssessmentCard(assessment, onOpen, onDelete)
                }
            }
        }
    }
}

@Composable
private fun AssessmentCard(assessment: RiskAssessment, onOpen: (RiskAssessment) -> Unit, onDelete: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpen(assessment) },
        colors = CardDefaults.cardColors(
            containerColor = if (assessment.finalised) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    assessment.activity.ifBlank { "Untitled risk assessment" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    listOfNotNull(
                        assessment.raNumber.takeIf { it.isNotBlank() },
                        assessment.categoryName.takeIf { it.isNotBlank() },
                        assessment.location.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").ifBlank { "Draft" },
                    style = MaterialTheme.typography.bodySmall
                )
                Text("${assessment.hazards.size} hazard(s) • Updated ${assessment.assessmentDate}", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { onDelete(assessment.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete assessment")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScreen(
    assessment: RiskAssessment,
    categories: List<HazardCategory>,
    onBack: () -> Unit,
    onPersist: (RiskAssessment) -> Unit,
    onSignatureSave: (RiskAssessment, String, Bitmap) -> RiskAssessment,
    onSignatureClear: (RiskAssessment, String) -> RiskAssessment,
    onExportPdf: (RiskAssessment) -> Unit,
    onExportRtf: (RiskAssessment) -> Unit
) {
    var current by remember(assessment.id) { mutableStateOf(assessment.deepCopy()) }
    var showPicker by remember { mutableStateOf(false) }
    var showCustomHazard by remember { mutableStateOf(false) }
    var showFinalise by remember { mutableStateOf(false) }
    var captureRole by remember { mutableStateOf<String?>(null) }

    fun update(change: (RiskAssessment) -> Unit): RiskAssessment {
        val updated = current.deepCopy()
        change(updated)
        current = updated
        onPersist(updated)
        return updated
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = { Text(current.activity.ifBlank { "Risk assessment draft" }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onPersist(current) }) {
                        Icon(Icons.Default.Save, contentDescription = "Save draft")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionCard("Assessment details") {
                    LabeledText("Activity", current.activity) { value -> update { it.activity = value } }
                    LabeledText("Location", current.location) { value -> update { it.location = value } }
                    LabeledText("Date of Assessment", current.assessmentDate) { value -> update { it.assessmentDate = value } }
                    LabeledText("Equipment / process category", current.categoryName) { value -> update { it.categoryName = value } }
                }
            }
            item {
                SectionCard("People and review dates") {
                    LabeledText("Assessor(s)", current.assessor) { value -> update { it.assessor = value } }
                    LabeledText("Operator(s)", current.operators) { value -> update { it.operators = value } }
                    LabeledText("Department Manager", current.departmentManager) { value -> update { it.departmentManager = value } }
                    LabeledText("Plant Manager", current.plantManager) { value -> update { it.plantManager = value } }
                    LabeledText("HSE Officer", current.hseOfficer) { value -> update { it.hseOfficer = value } }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Review dates", fontWeight = FontWeight.SemiBold)
                    current.reviewDates.forEachIndexed { index, date ->
                        LabeledText("Review ${index + 1}", date) { value ->
                            update { it.reviewDates[index] = value }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { showPicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Library hazards")
                    }
                    OutlinedButton(onClick = { showCustomHazard = true }, modifier = Modifier.weight(1f)) {
                        Text("Custom hazard")
                    }
                }
            }
            if (current.hazards.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text("No hazards selected. Add items from the library or create a one-off custom hazard.", modifier = Modifier.padding(14.dp))
                    }
                }
            }
            items(current.hazards, key = { it.id }) { riskItem ->
                RiskItemEditor(
                    item = riskItem,
                    onUpdate = { changed ->
                        update { ra ->
                            val position = ra.hazards.indexOfFirst { it.id == changed.id }
                            if (position >= 0) ra.hazards[position] = changed
                        }
                    },
                    onDelete = {
                        update { ra -> ra.hazards.removeAll { it.id == riskItem.id } }
                    }
                )
            }
            item {
                SectionCard("Optional electronic signatures") {
                    Text("Leave these blank to print the PDF and sign the normal signature fields by hand.", style = MaterialTheme.typography.bodySmall)
                    listOf("Assessor(s)", "Operator(s)", "Department Manager", "Plant Manager", "HSE Officer").forEach { role ->
                        val hasSignature = current.signatures.containsKey(role)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(role, modifier = Modifier.weight(1f))
                            if (hasSignature) {
                                AssistChip(onClick = { captureRole = role }, label = { Text("Saved") })
                                IconButton(onClick = { current = onSignatureClear(current, role) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Clear signature")
                                }
                            } else {
                                OutlinedButton(onClick = { captureRole = role }) {
                                    Icon(Icons.Default.Signature, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sign")
                                }
                            }
                        }
                    }
                }
            }
            item {
                val actionGaps = current.hazards.count { it.initialRating > 12 && it.additionalActions.isBlank() }
                if (actionGaps > 0) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            "$actionGaps hazard(s) have an initial rating above 12 without additional actions recorded.",
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                if (current.finalised) {
                    SectionCard("Finalised") {
                        Text("RA number: ${current.raNumber}", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            ElevatedButton(onClick = { onExportPdf(current) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(5.dp))
                                Text("Export PDF")
                            }
                            OutlinedButton(onClick = { onExportRtf(current) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Edit, contentDescription = null)
                                Spacer(Modifier.width(5.dp))
                                Text("Editable RTF")
                            }
                        }
                        OutlinedButton(onClick = { showFinalise = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Text("Change RA number")
                        }
                    }
                } else {
                    Button(onClick = { showFinalise = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Finalise and export")
                    }
                }
            }
        }
    }

    if (showPicker) {
        HazardPickerDialog(
            categories = categories,
            onDismiss = { showPicker = false },
            onAdd = { category, templates ->
                update { ra ->
                    ra.categoryName = category.name
                    ra.hazards.addAll(templates.map { it.toRiskItem() })
                }
                showPicker = false
            }
        )
    }
    if (showCustomHazard) {
        CustomHazardDialog(
            onDismiss = { showCustomHazard = false },
            onAdd = { title ->
                update { ra -> ra.hazards.add(RiskItem(hazard = title, risk = "Potential injury or ill health associated with $title.")) }
                showCustomHazard = false
            }
        )
    }
    if (showFinalise) {
        FinaliseDialog(
            currentNumber = current.raNumber,
            actionGaps = current.hazards.count { it.initialRating > 12 && it.additionalActions.isBlank() },
            onDismiss = { showFinalise = false },
            onFinalise = { number ->
                val finalised = update {
                    it.raNumber = number.trim()
                    it.finalised = true
                }
                showFinalise = false
                onExportPdf(finalised)
            }
        )
    }
    captureRole?.let { role ->
        SignaturePadDialog(
            role = role,
            onDismiss = { captureRole = null },
            onSave = { bitmap ->
                current = onSignatureSave(current, role, bitmap)
                captureRole = null
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun LabeledText(label: String, value: String, minLines: Int = 1, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines
    )
}

@Composable
private fun RiskItemEditor(item: RiskItem, onUpdate: (RiskItem) -> Unit, onDelete: () -> Unit) {
    var expanded by remember(item.id) { mutableStateOf(true) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f).clickable { expanded = !expanded }) {
                    Text(item.hazard.ifBlank { "Unnamed hazard" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Initial ${item.initialRating} (${riskBand(item.initialRating).label}) • Residual ${item.residualRating} (${riskBand(item.residualRating).label})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete hazard") }
            }
            if (expanded) {
                LabeledText("Hazard", item.hazard) { onUpdate(item.copy(hazard = it)) }
                LabeledText("Risk / possible harm", item.risk, minLines = 2) { onUpdate(item.copy(risk = it)) }
                LabeledText("Who is at risk", item.whoAtRisk, minLines = 2) { onUpdate(item.copy(whoAtRisk = it)) }
                LabeledText("Existing control measures", item.existingControls, minLines = 4) { onUpdate(item.copy(existingControls = it)) }
                RatingRow(
                    severity = item.severity,
                    likelihood = item.likelihood,
                    rating = item.initialRating,
                    label = "Initial risk",
                    onSeverity = { onUpdate(item.copy(severity = it)) },
                    onLikelihood = { onUpdate(item.copy(likelihood = it)) }
                )
                LabeledText("Additional actions", item.additionalActions, minLines = 3) { onUpdate(item.copy(additionalActions = it)) }
                LabeledText("By who and when", item.actionOwnerAndDue, minLines = 2) { onUpdate(item.copy(actionOwnerAndDue = it)) }
                RatingRow(
                    severity = item.residualSeverity,
                    likelihood = item.residualLikelihood,
                    rating = item.residualRating,
                    label = "Residual risk",
                    onSeverity = { onUpdate(item.copy(residualSeverity = it)) },
                    onLikelihood = { onUpdate(item.copy(residualLikelihood = it)) }
                )
            }
        }
    }
}

@Composable
private fun RatingRow(
    severity: Int,
    likelihood: Int,
    rating: Int,
    label: String,
    onSeverity: (Int) -> Unit,
    onLikelihood: (Int) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        NumberPicker("Severity", severity, onSeverity, Modifier.weight(1f))
        NumberPicker("Likelihood", likelihood, onLikelihood, Modifier.weight(1f))
        RiskBadge(rating, Modifier.weight(0.9f))
    }
}

@Composable
private fun NumberPicker(label: String, value: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("$label: $value") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (1..6).forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.toString()) },
                    onClick = { onValueChange(option); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun RiskBadge(rating: Int, modifier: Modifier = Modifier) {
    val band = riskBand(rating)
    val colour = when (band) {
        RiskBand.INSIGNIFICANT -> Color(0xFF81B64C)
        RiskBand.LOW -> Color(0xFF9CCF59)
        RiskBand.MEDIUM -> Color(0xFFFFB82E)
        RiskBand.HIGH -> Color(0xFFFF6248)
        RiskBand.CRITICAL -> Color(0xFFE00000)
    }
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = colour)) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(rating.toString(), fontWeight = FontWeight.Bold)
            Text(band.label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun HazardPickerDialog(
    categories: List<HazardCategory>,
    onDismiss: () -> Unit,
    onAdd: (HazardCategory, List<HazardTemplate>) -> Unit
) {
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id.orEmpty()) }
    var selectedHazards by remember { mutableStateOf(setOf<String>()) }
    val category = categories.firstOrNull { it.id == selectedCategoryId }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select library hazards") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                var categoryMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick = { categoryMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(category?.name ?: "Select category")
                }
                DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                    categories.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.name) },
                            onClick = {
                                selectedCategoryId = option.id
                                selectedHazards = emptySet()
                                categoryMenu = false
                            }
                        )
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(category?.hazards.orEmpty(), key = { it.id }) { hazard ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedHazards = if (hazard.id in selectedHazards) selectedHazards - hazard.id else selectedHazards + hazard.id
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = hazard.id in selectedHazards,
                                onCheckedChange = { checked ->
                                    selectedHazards = if (checked) selectedHazards + hazard.id else selectedHazards - hazard.id
                                }
                            )
                            Text(hazard.title, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = category != null && selectedHazards.isNotEmpty(),
                onClick = { category?.let { onAdd(it, it.hazards.filter { hazard -> hazard.id in selectedHazards }) } }
            ) { Text("Add selected") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CustomHazardDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add custom hazard") },
        text = { LabeledText("Hazard", title, minLines = 2) { title = it } },
        confirmButton = { Button(enabled = title.isNotBlank(), onClick = { onAdd(title.trim()) }) { Text("Add") } },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FinaliseDialog(
    currentNumber: String,
    actionGaps: Int,
    onDismiss: () -> Unit,
    onFinalise: (String) -> Unit
) {
    var number by remember { mutableStateOf(currentNumber) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finalise risk assessment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Check the RA register first, then enter the exact number to use in the final document.")
                LabeledText("Risk Assessment Number", number) { number = it }
                if (actionGaps > 0) {
                    Text(
                        "Warning: $actionGaps initial rating(s) above 12 have no additional actions entered.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = { Button(enabled = number.isNotBlank(), onClick = { onFinalise(number) }) { Text("Generate PDF") } },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryScreen(
    categories: List<HazardCategory>,
    onBack: () -> Unit,
    onAddCategory: (String) -> Unit,
    onUpdateCategory: (HazardCategory) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onAddHazard: (String, HazardTemplate) -> Unit,
    onUpdateHazard: (String, HazardTemplate) -> Unit,
    onDeleteHazard: (String, String) -> Unit
) {
    var addCategory by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hazard library") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                actions = { IconButton(onClick = { addCategory = true }) { Icon(Icons.Default.Add, contentDescription = "Add category") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(categories, key = { it.id }) { category ->
                CategoryCard(
                    category = category,
                    onUpdateCategory = onUpdateCategory,
                    onDeleteCategory = onDeleteCategory,
                    onAddHazard = onAddHazard,
                    onUpdateHazard = onUpdateHazard,
                    onDeleteHazard = onDeleteHazard
                )
            }
        }
    }
    if (addCategory) {
        CategoryDialog(
            initial = "",
            onDismiss = { addCategory = false },
            onSave = { name -> onAddCategory(name); addCategory = false }
        )
    }
}

@Composable
private fun CategoryCard(
    category: HazardCategory,
    onUpdateCategory: (HazardCategory) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onAddHazard: (String, HazardTemplate) -> Unit,
    onUpdateHazard: (String, HazardTemplate) -> Unit,
    onDeleteHazard: (String, String) -> Unit
) {
    var expanded by remember(category.id) { mutableStateOf(false) }
    var editCategory by remember { mutableStateOf(false) }
    var addHazard by remember { mutableStateOf(false) }
    var editingHazard by remember { mutableStateOf<HazardTemplate?>(null) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f).clickable { expanded = !expanded }) {
                    Text(category.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${category.hazards.size} hazard(s)", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { editCategory = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit category") }
                IconButton(onClick = { onDeleteCategory(category.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete category") }
            }
            if (expanded) {
                OutlinedButton(onClick = { addHazard = true }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add hazard")
                }
                category.hazards.forEach { hazard ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clickable { editingHazard = hazard },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(hazard.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onDeleteHazard(category.id, hazard.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete hazard")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
    if (editCategory) {
        CategoryDialog(
            initial = category.name,
            onDismiss = { editCategory = false },
            onSave = { name ->
                onUpdateCategory(category.copy(name = name.trim()))
                editCategory = false
            }
        )
    }
    if (addHazard) {
        HazardTemplateDialog(
            initial = null,
            onDismiss = { addHazard = false },
            onSave = { template -> onAddHazard(category.id, template); addHazard = false }
        )
    }
    editingHazard?.let { original ->
        HazardTemplateDialog(
            initial = original,
            onDismiss = { editingHazard = null },
            onSave = { template -> onUpdateHazard(category.id, template); editingHazard = null }
        )
    }
}

@Composable
private fun CategoryDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.isBlank()) "Add category" else "Edit category") },
        text = { LabeledText("Category name", name) { name = it } },
        confirmButton = { Button(enabled = name.isNotBlank(), onClick = { onSave(name) }) { Text("Save") } },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun HazardTemplateDialog(initial: HazardTemplate?, onDismiss: () -> Unit, onSave: (HazardTemplate) -> Unit) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var risk by remember { mutableStateOf(initial?.defaultRisk.orEmpty()) }
    var people by remember { mutableStateOf(initial?.defaultPeopleAtRisk.orEmpty()) }
    var controls by remember { mutableStateOf(initial?.defaultControls.orEmpty()) }
    var severity by remember { mutableStateOf(initial?.defaultSeverity ?: 3) }
    var likelihood by remember { mutableStateOf(initial?.defaultLikelihood ?: 2) }
    var actions by remember { mutableStateOf(initial?.defaultActions.orEmpty()) }
    var ownerDue by remember { mutableStateOf(initial?.defaultActionOwnerAndDue.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add library hazard" else "Edit library hazard") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                item { LabeledText("Hazard", title, minLines = 2) { title = it } }
                item { LabeledText("Default risk / possible harm", risk, minLines = 2) { risk = it } }
                item { LabeledText("Default people at risk", people, minLines = 2) { people = it } }
                item { LabeledText("Default existing controls", controls, minLines = 4) { controls = it } }
                item { RatingRow(severity, likelihood, severity * likelihood, "Default initial rating", { severity = it }, { likelihood = it }) }
                item { LabeledText("Default additional actions", actions, minLines = 3) { actions = it } }
                item { LabeledText("Default by who and when", ownerDue, minLines = 2) { ownerDue = it } }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        HazardTemplate(
                            id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                            title = title.trim(),
                            defaultRisk = risk,
                            defaultPeopleAtRisk = people,
                            defaultControls = controls,
                            defaultSeverity = severity,
                            defaultLikelihood = likelihood,
                            defaultActions = actions,
                            defaultActionOwnerAndDue = ownerDue
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
