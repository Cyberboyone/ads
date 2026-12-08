package com.nelfrefund.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nelfrefund.app.RefundApplication
import com.nelfrefund.app.data.RefundRequestEntity
import com.nelfrefund.app.domain.ConfigStatus
import com.nelfrefund.app.domain.FieldType
import com.nelfrefund.app.domain.FieldValidator
import com.nelfrefund.app.domain.SchoolConfig
import com.nelfrefund.app.domain.SchoolField
import com.nelfrefund.app.pdf.RefundPdfSharing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

private val AppGreen = Color(0xFF176B55)
private val AppDeepGreen = Color(0xFF0E4D3D)
private val AppCream = Color(0xFFF5F7F4)
private val AppMint = Color(0xFFBFE3D2)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefundApp(application: RefundApplication) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val schoolResult = remember { runCatching { application.schoolConfigLoader.loadAll() } }
    val schools = schoolResult.getOrNull().orEmpty()
    val history by application.requestRepository.observeAll().collectAsState(initial = emptyList())
    var page by rememberSaveable { mutableStateOf("schools") }
    var pageBeforeHistory by rememberSaveable { mutableStateOf("schools") }
    var selectedSchool by remember { mutableStateOf<SchoolConfig?>(null) }
    var requestId by rememberSaveable { mutableStateOf("") }
    var sectionIndex by rememberSaveable { mutableIntStateOf(0) }
    val fieldValues = remember { mutableStateMapOf<String, String>() }
    var pendingPdf by remember { mutableStateOf<File?>(null) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val file = pendingPdf
        pendingPdf = null
        if (uri != null && file != null) {
            message = if (RefundPdfSharing(context).saveCopy(file, uri)) {
                "Saved to your phone. It has not been submitted."
            } else {
                "The PDF could not be saved to that location."
            }
        }
    }

    suspend fun persistRequest(): String? {
        val school = selectedSchool ?: return null
        return application.requestRepository.save(school.schoolId, fieldValues.toMap(), requestId.takeIf { it.isNotBlank() })
            .also { requestId = it }
    }

    fun sharePdf(file: File) {
        try {
            val shareIntent = RefundPdfSharing(context).sendIntent(file)
            context.startActivity(Intent.createChooser(shareIntent, "Share request PDF"))
            message = "PDF prepared. Share it through your school's channel; it has not been submitted."
        } catch (_: Exception) {
            message = "The PDF could not be shared. Your saved request is still on this device."
        }
    }

    /** Builds the PDF off the main thread; rendering measures and wraps every letter line. */
    fun exportRequest(school: SchoolConfig, id: String, values: Map<String, String>) {
        scope.launch {
            val file = withContext(Dispatchers.Default) {
                runCatching {
                    val content = application.pdfContentBuilder.build(school = school, values = values)
                    application.pdfRenderer.render(context, id, content)
                }.getOrNull()
            }
            if (file == null) {
                message = "The PDF could not be prepared. Your saved request is still on this device."
            } else {
                sharePdf(file)
            }
        }
    }

    fun savePdfToPhone(school: SchoolConfig, id: String, values: Map<String, String>) {
        scope.launch {
            val file = withContext(Dispatchers.Default) {
                runCatching {
                    val content = application.pdfContentBuilder.build(school = school, values = values)
                    application.pdfRenderer.render(context, id, content)
                }.getOrNull()
            }
            if (file == null) {
                message = "The PDF could not be prepared. Your saved request is still on this device."
            } else {
                pendingPdf = file
                saveLauncher.launch("${school.schoolId}-refund-request.pdf")
            }
        }
    }

    fun openSavedRequest(request: RefundRequestEntity, nextPage: String) {
        scope.launch {
            val school = schools.firstOrNull { it.schoolId == request.schoolId }
            if (school == null) {
                message = "This saved request has no matching school configuration."
            } else {
                val values = application.requestRepository.fields(request)
                selectedSchool = school
                requestId = request.id
                fieldValues.clear()
                fieldValues.putAll(values)
                sectionIndex = 0
                showErrors = false
                page = nextPage
            }
        }
    }

    MaterialTheme(
        colorScheme = androidx.compose.material3.lightColorScheme(
            primary = AppGreen,
            onPrimary = Color.White,
            secondary = Color(0xFFB86B32),
            background = AppCream,
            surface = Color.White,
            error = Color(0xFFB3261E),
        ),
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("NELFUND Refund", fontWeight = FontWeight.SemiBold) },
                    actions = {
                        if (page != "history") {
                            TextButton(onClick = { pageBeforeHistory = page; page = "history" }) { Text("My requests") }
                        } else {
                            TextButton(onClick = { page = pageBeforeHistory }) { Text("Done") }
                        }
                    },
                )
            },
            bottomBar = { if (page == "schools") PoweredByFooter() },
            containerColor = AppCream,
        ) { insets ->
            when {
                schoolResult.isFailure -> ErrorScreen(Modifier.padding(insets))
                page == "history" -> HistoryScreen(
                    requests = history,
                    schools = schools,
                    message = message,
                    onEdit = { request -> openSavedRequest(request, "form") },
                    onExport = { request ->
                        val school = schools.firstOrNull { it.schoolId == request.schoolId }
                        if (school == null) {
                            message = "This saved request has no matching school configuration."
                        } else {
                            exportRequest(school, request.id, application.requestRepository.fields(request))
                        }
                    },
                    onSave = { request ->
                        scope.launch {
                            val school = schools.firstOrNull { it.schoolId == request.schoolId }
                            if (school == null) {
                                message = "This saved request has no matching school configuration."
                            } else {
                                savePdfToPhone(school, request.id, application.requestRepository.fields(request))
                            }
                        }
                    },
                    onDelete = { request ->
                        scope.launch {
                            val pdf = File(context.filesDir, "exports/${request.id}.pdf")
                            if (pdf.exists() && !pdf.delete()) {
                                message = "The saved PDF could not be deleted. The request was kept."
                            } else {
                                application.requestRepository.delete(request.id)
                            }
                        }
                    },
                    modifier = Modifier.padding(insets),
                )
                page == "form" && selectedSchool != null -> {
                    val school = selectedSchool!!
                    val sections = school.sections()
                    val currentSection = sections.getOrElse(sectionIndex) { FormSection.Student }
                    FormScreen(
                        school = school,
                        section = currentSection,
                        step = sectionIndex + 1,
                        totalSteps = sections.size,
                        values = fieldValues,
                        showErrors = showErrors,
                        message = message,
                        modifier = Modifier.padding(insets),
                        onValueChange = { id, value -> fieldValues[id] = value },
                        onBack = {
                            if (sectionIndex == 0) {
                                if (requestId.isBlank()) {
                                    page = "schools"
                                } else {
                                    scope.launch {
                                        runCatching { persistRequest() }
                                            .onSuccess { page = "schools" }
                                            .onFailure { message = "Could not save this request on the device." }
                                    }
                                }
                            } else {
                                sectionIndex--
                            }
                            showErrors = false
                        },
                        onContinue = {
                            val invalid = school.fields
                                .filter { it.section() == currentSection }
                                .any { FieldValidator.validate(it, fieldValues[it.id].orEmpty()) != null }
                            if (invalid) {
                                showErrors = true
                            } else {
                                scope.launch {
                                    val saved = runCatching { persistRequest() }
                                    if (saved.isFailure || saved.getOrNull() == null) {
                                        message = "Could not save this request on the device."
                                    } else {
                                        message = ""
                                        showErrors = false
                                        if (sectionIndex < sections.lastIndex) sectionIndex++ else page = "preview"
                                    }
                                }
                            }
                        },
                    )
                }
                page == "preview" && selectedSchool != null -> {
                    val school = selectedSchool!!
                    val values = fieldValues.toMap()
                    PreviewScreen(
                        school = school,
                        values = values,
                        message = message,
                        modifier = Modifier.padding(insets),
                        onBack = {
                            page = "form"
                            showErrors = false
                        },
                        onSave = {
                            scope.launch {
                                val id = runCatching { persistRequest() }.getOrNull()
                                if (id == null) {
                                    message = "Could not save this request on the device."
                                } else {
                                    savePdfToPhone(school, id, values)
                                }
                            }
                        },
                        onShare = {
                            scope.launch {
                                val id = runCatching { persistRequest() }.getOrNull()
                                if (id == null) {
                                    message = "Could not save this request on the device."
                                } else {
                                    exportRequest(school, id, values)
                                }
                            }
                        },
                    )
                }
                page == "schools" -> SchoolPickerScreen(
                    schools = schools,
                    message = message,
                    onChoose = { school ->
                        selectedSchool = school
                        fieldValues.clear()
                        requestId = ""
                        sectionIndex = 0
                        showErrors = false
                        message = ""
                        page = "form"
                    },
                    modifier = Modifier.padding(insets),
                )
                else -> SchoolPickerScreen(schools, message = message, onChoose = { page = "schools" }, modifier = Modifier.padding(insets))
            }
        }
    }
}

@Composable
private fun SchoolPickerScreen(
    schools: List<SchoolConfig>,
    message: String = "",
    onChoose: (SchoolConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            HomeHeader()
            if (message.isNotBlank()) {
                Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "SUPPORTED SCHOOLS",
                style = MaterialTheme.typography.labelLarge,
                color = AppGreen,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            )
        }
        items(schools, key = SchoolConfig::schoolId) { school ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(school.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (school.status == ConfigStatus.partial) "Partial details. Verify with your school before use."
                        else "General template only. School-specific requirements are not confirmed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(school.statusNote, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { onChoose(school) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text("Start a request")
                    }
                }
            }
        }
        item {
            PrivacyNotice()
            Spacer(Modifier.height(4.dp))
            Text(
                "No information is sent from this app.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun HomeHeader() {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(AppGreen, AppDeepGreen)), RoundedCornerShape(24.dp))
            .padding(22.dp),
    ) {
        Column {
            Text(
                "Made by Group B software Engineers",
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp,
                letterSpacing = 0.6.sp,
                color = AppMint,
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "Prepare a request.",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 34.sp,
                color = Color.White,
            )
            Text(
                "Keep it on your terms.",
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                color = Color(0xFFE9F5EF),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Choose your university to start an offline draft. You submit the PDF yourself through your school's channel.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD4EBDF),
            )
        }
    }
}

@Composable
private fun PoweredByFooter() {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Powered by ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        Text(
            "Albaniy",
            style = MaterialTheme.typography.labelLarge,
            color = AppGreen,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.clickable {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:08145455720")))
            },
        )
    }
}

@Composable
private fun PrivacyNotice() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3EFE9)),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("PRIVATE BY DESIGN", style = MaterialTheme.typography.labelLarge, color = AppGreen, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(5.dp))
            Text(
                "Your details stay on this device. This is an unofficial helper; it does not contact NELFUND or your university.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun FormScreen(
    school: SchoolConfig,
    section: FormSection,
    step: Int,
    totalSteps: Int,
    values: Map<String, String>,
    showErrors: Boolean,
    message: String,
    modifier: Modifier,
    onValueChange: (String, String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val fields = school.fields.filter { it.section() == section }
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
            Text("STEP $step OF $totalSteps", style = MaterialTheme.typography.labelLarge, color = AppGreen, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(section.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(school.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            if (message.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
            if (section == FormSection.Student && school.statusNote.isNotBlank()) {
                Text("School details need verification before you rely on this draft.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(12.dp))
            }
            fields.forEach { field ->
                val error = if (showErrors) FieldValidator.validate(field, values[field.id].orEmpty()) else null
                FieldEditor(
                    field = field,
                    value = values[field.id].orEmpty(),
                    choices = when (field.source) {
                        "eligibility_categories" -> school.eligibilityCategories
                        "academic_sessions" -> academicSessions()
                        else -> emptyList()
                    },
                    error = error,
                    onValueChange = { onValueChange(field.id, it) },
                )
                Spacer(Modifier.height(14.dp))
            }
            if (fields.any { it.required == null }) {
                Spacer(Modifier.height(8.dp))
                Text("Some requirements are not confirmed by the school. They are left optional here; check the official instructions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(20.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text(if (step == 1) "Cancel" else "Back") }
            Button(onClick = onContinue, modifier = Modifier.weight(1f)) { Text(if (step == totalSteps) "Review request" else "Continue") }
        }
    }
}

@Composable
private fun FieldEditor(
    field: SchoolField,
    value: String,
    choices: List<String>,
    error: String?,
    onValueChange: (String) -> Unit,
) {
    if (field.type == FieldType.choice) {
        var expanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(value.ifBlank { field.label + if (field.required == true) " *" else "" }, modifier = Modifier.fillMaxWidth())
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                choices.forEach { choice ->
                    DropdownMenuItem(text = { Text(choice) }, onClick = { onValueChange(choice); expanded = false })
                }
            }
        }
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    } else {
        val keyboard = when (field.type) {
            FieldType.money -> KeyboardType.Decimal
            FieldType.digits -> KeyboardType.Number
            FieldType.phone -> KeyboardType.Phone
            else -> KeyboardType.Text
        }
        OutlinedTextField(
            value = value,
            onValueChange = { proposed ->
                val filtered = when (field.type) {
                    FieldType.digits -> proposed.filter(Char::isDigit).take(field.length ?: Int.MAX_VALUE)
                    FieldType.money -> proposed.filter { it.isDigit() || it == ',' || it == '.' }
                    else -> proposed
                }
                onValueChange(filtered)
            },
            label = { Text(field.label + if (field.required == true) " *" else "") },
            supportingText = {
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                else if (field.required == null) Text("Requirement not confirmed")
            },
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PreviewScreen(
    school: SchoolConfig,
    values: Map<String, String>,
    message: String,
    modifier: Modifier,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    val displaySchoolName = school.pdf.schoolNameField?.let(values::get)?.takeIf(String::isNotBlank) ?: school.name
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 14.dp)) {
            Text("REVIEW", style = MaterialTheme.typography.labelLarge, color = AppGreen, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(resolveSchoolTemplate(school.pdf.title, displaySchoolName), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(displaySchoolName, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1DE))) {
                Column(Modifier.padding(16.dp)) {
                    Text("NOT SUBMITTED", fontWeight = FontWeight.Bold, color = Color(0xFF805019))
                    Spacer(Modifier.height(4.dp))
                    Text("This draft has not been sent to your school. Save or share the PDF, then submit it through the school's channel.")
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE3EFE9))) {
                Column(Modifier.padding(16.dp)) {
                    Text("AMOUNTS ARE ENTERED BY YOU", fontWeight = FontWeight.Bold, color = AppGreen)
                    Spacer(Modifier.height(5.dp))
                    Text("This app does not calculate or adjust refund amounts. Check the amount and school requirements before using this draft.")
                }
            }
            Spacer(Modifier.height(16.dp))
            school.fields.forEach { field ->
                val shownValue = values[field.id].orEmpty()
                if (shownValue.isNotBlank()) {
                    Text(field.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Text(shownValue, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(18.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Edit") }
            Button(onClick = onSave, modifier = Modifier.weight(1f)) { Text("Save to phone") }
        }
        OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp)) {
            Text("Share PDF")
        }
    }
}

@Composable
private fun HistoryScreen(
    requests: List<RefundRequestEntity>,
    schools: List<SchoolConfig>,
    message: String,
    onEdit: (RefundRequestEntity) -> Unit,
    onExport: (RefundRequestEntity) -> Unit,
    onSave: (RefundRequestEntity) -> Unit,
    onDelete: (RefundRequestEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (requests.isEmpty()) {
        Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No saved requests yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Your drafts and exported PDFs will appear here. They remain on this device.")
            if (message.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }
    } else {
        LazyColumn(modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Saved on this device", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Nothing here is submitted to a school.", style = MaterialTheme.typography.bodyMedium)
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(8.dp))
            }
            items(requests, key = RefundRequestEntity::id) { request ->
                val schoolName = schools.firstOrNull { it.schoolId == request.schoolId }?.name ?: "Unknown school"
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(schoolName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Draft saved locally", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onEdit(request) }) { Text("Edit") }
                            TextButton(onClick = { onSave(request) }) { Text("Save to phone") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onExport(request) }) { Text("Share PDF") }
                            TextButton(onClick = { onDelete(request) }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("School information could not be loaded", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("No information was sent anywhere. Please try again after restarting the app.")
    }
}

private enum class FormSection(val title: String) {
    Student("Student details"),
    Fees("Fee details"),
    Bank("Bank details"),
    Extras("Eligibility"),
}

private fun SchoolConfig.sections(): List<FormSection> = buildList {
    add(FormSection.Student)
    if (fields.any { it.section() == FormSection.Fees }) add(FormSection.Fees)
    if (fields.any { it.section() == FormSection.Bank }) add(FormSection.Bank)
    if (fields.any { it.section() == FormSection.Extras }) add(FormSection.Extras)
}

private fun SchoolField.section(): FormSection = when {
    source == "eligibility_categories" -> FormSection.Extras
    id in BANK_FIELD_IDS -> FormSection.Bank
    type == FieldType.money -> FormSection.Fees
    else -> FormSection.Student
}

private fun resolveSchoolTemplate(text: String, schoolName: String): String =
    text.replace("{{school_name}}", schoolName)

private fun academicSessions(): List<String> {
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    return (currentYear + 1 downTo currentYear - 10).map { "$it/${it + 1}" }
}

private val BANK_FIELD_IDS = setOf("account_name", "bank_name", "account_number")
