package com.trelleborg.tewra

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.trelleborg.tewra.export.PdfExporter
import com.trelleborg.tewra.export.RtfExporter
import com.trelleborg.tewra.model.RiskAssessment
import com.trelleborg.tewra.ui.AppState
import com.trelleborg.tewra.ui.RiskAssessmentApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val state = remember { AppState(applicationContext) }
            var pendingPdf by remember { mutableStateOf<RiskAssessment?>(null) }
            var pendingRtf by remember { mutableStateOf<RiskAssessment?>(null) }

            val createPdf = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/pdf")
            ) { uri ->
                val assessment = pendingPdf
                if (uri != null && assessment != null) {
                    runCatching { PdfExporter.write(context, uri, assessment) }
                        .onSuccess { Toast.makeText(context, "PDF exported", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "PDF export failed: ${it.message}", Toast.LENGTH_LONG).show() }
                }
                pendingPdf = null
            }
            val createRtf = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/rtf")
            ) { uri ->
                val assessment = pendingRtf
                if (uri != null && assessment != null) {
                    runCatching { RtfExporter.write(context, uri, assessment) }
                        .onSuccess { Toast.makeText(context, "Editable RTF exported", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "RTF export failed: ${it.message}", Toast.LENGTH_LONG).show() }
                }
                pendingRtf = null
            }

            RiskAssessmentApp(
                state = state,
                onExportPdf = { assessment ->
                    pendingPdf = assessment
                    createPdf.launch(suggestedFileName(assessment, "pdf"))
                },
                onExportRtf = { assessment ->
                    pendingRtf = assessment
                    createRtf.launch(suggestedFileName(assessment, "rtf"))
                }
            )
        }
    }

    private fun suggestedFileName(assessment: RiskAssessment, extension: String): String {
        val base = assessment.raNumber.ifBlank { assessment.activity.ifBlank { "Risk_Assessment" } }
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .trim()
            .replace(" ", "_")
        return "$base.$extension"
    }
}
