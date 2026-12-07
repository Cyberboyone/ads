package com.nelfrefund.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nelfrefund.app.RefundApplication
import com.nelfrefund.app.data.RefundRequestEntity
import com.nelfrefund.app.domain.ConfigStatus
import com.nelfrefund.app.domain.FieldType
import com.nelfrefund.app.domain.FieldValidator
import com.nelfrefund.app.domain.SchoolConfig
import com.nelfrefund.app.domain.SchoolField
import com.nelfrefund.app.pdf.RefundPdfSharing
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

private val AppNavy = Color(0xFF082B69)
private val AppRoyal = Color(0xFF0757D9)
private val AppGreen = Color(0xFF159447)
private val AppCream = Color(0xFFF4F7FC)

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
    var darkTheme by rememberSaveable { mutableStateOf(false) }
    var selectedSchool by remember { mutableStateOf<SchoolConfig?>(null) }
    var requestId by rememberSaveable { mutableStateOf("") }
    var sectionIndex by rememberSaveable { mutableIntStateOf(0) }
    val fieldValues = remember { mutableStateMapOf<String, String>() }
    val selectedAttachments = remember { mutableStateListOf<String>() }
    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val uris = buildList<Uri> {
                data?.clipData?.let { clip ->
                    for (index in 0 until clip.itemCount) add(clip.getItemAt(index).uri)
                }
                data?.data?.let { uri -> if (none { it == uri }) add(uri) }
            }
            uris.forEach { uri ->
                val displayName = runCatching {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                }.getOrNull() ?: uri.lastPathSegment ?: "Selected attachment"
                if (displayName !in selectedAttachments) selectedAttachments.add(displayName)
            }
        }
    }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }

    suspend fun persistRequest(): String? {
        val school = selectedSchool ?: return null
        val values = fieldValues.toMap() + if (selectedAttachments.isNotEmpty()) {
            mapOf(ATTACHMENTS_KEY to selectedAttachments.joinToString("\n"))
        } else {
            emptyMap()
        }
        return application.requestRepository.save(school.schoolId, values, requestId.takeIf { it.isNotBlank() })
            .also { requestId = it }
    }

    fun exportRequest(school: SchoolConfig, id: String, values: Map<String, String>) {
        try {
            val content = application.pdfContentBuilder.build(
                school = school,
                values = values,
                checkedAttachments = values[ATTACHMENTS_KEY].orEmpty().lines().filter(String::isNotBlank),
            )
            val file = application.pdfRenderer.render(context, id, content)
            val shareIntent = RefundPdfSharing(context).sendIntent(file)
            context.startActivity(Intent.createChooser(shareIntent, "Share request PDF"))
            message = "PDF prepared. Share it through your school's channel; it has not been submitted."
        } catch (_: Exception) {
            message = "The PDF could not be prepared. Your saved request is still on this device."
        }
    }

    val appColors = if (darkTheme) {
        androidx.compose.material3.darkColorScheme(
            primary = Color(0xFF8CB5FF),
            onPrimary = AppNavy,
            secondary = Color(0xFF73D392),
            tertiary = Color(0xFFB8CEFF),
            background = Color(0xFF0E1726),
            surface = Color(0xFF17243A),
            onSurface = Color(0xFFE8EDF5),
            error = Color(0xFFFFB4AB),
        )
    } else {
        androidx.compose.material3.lightColorScheme(
            primary = AppRoyal,
            onPrimary = Color.White,
            secondary = AppGreen,
            tertiary = AppNavy,
            background = AppCream,
            surface = Color.White,
            error = Color(0xFFB3261E),
        )
    }
    MaterialTheme(
        colorScheme = appColors,
        shapes = androidx.compose.material3.Shapes(
            small = RoundedCornerShape(9.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp),
        ),
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(37.dp).background(AppNavy, RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("FUK", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.size(10.dp))
                            Column {
                                Text("FUK NELFUND", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("REFUND WORKSPACE", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    },
                    actions = {
                        TextButton(onClick = { darkTheme = !darkTheme }) {
                            Text(if (darkTheme) "Light" else "Dark")
                        }
                        if (page != "history") {
                            TextButton(onClick = { pageBeforeHistory = page; page = "history" }) { Text("My requests") }
                        } else {
                            TextButton(onClick = { page = pageBeforeHistory }) { Text("Done") }
                        }
                    },
                )
            },
            bottomBar = {
                if (page == "schools" || page == "history") {
                    NavigationBar(containerColor = Color.White, tonalElevation = 5.dp) {
                        NavigationBarItem(
                            selected = page == "schools",
                            onClick = { page = "schools" },
                            icon = { Text("⌂", style = MaterialTheme.typography.titleMedium) },
                            label = { Text("Home") },
                        )
                        NavigationBarItem(
                            selected = page == "history",
                            onClick = { pageBeforeHistory = "schools"; page = "history" },
                            icon = { Text("▤", style = MaterialTheme.typography.titleMedium) },
                            label = { Text("My requests") },
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { insets ->
            when {
                schoolResult.isFailure -> ErrorScreen(Modifier.padding(insets))
                page == "history" -> HistoryScreen(
                    requests = history,
                    schools = schools,
                    message = message,
                    onEdit = { request ->
                        scope.launch {
                            val school = schools.firstOrNull { it.schoolId == request.schoolId }
                            if (school == null) {
                                message = "This saved request has no matching school configuration."
                            } else {
                                val values = application.requestRepository.fields(request)
                                selectedSchool = school
                                requestId = request.id
                                fieldValues.clear()
                                fieldValues.putAll(values.filterKeys { it != ATTACHMENTS_KEY })
                                selectedAttachments.clear()
                                selectedAttachments.addAll(values[ATTACHMENTS_KEY].orEmpty().lines().filter(String::isNotBlank))
                                sectionIndex = 0
                                showErrors = false
                                page = "form"
                            }
                        }
                    },
                    onExport = { request ->
                        val school = schools.firstOrNull { it.schoolId == request.schoolId }
                        if (school == null) {
                            message = "This saved request has no matching school configuration."
                        } else {
                            val values = application.requestRepository.fields(request)
                            selectedSchool = school
                            requestId = request.id
                            fieldValues.clear()
                            fieldValues.putAll(values.filterKeys { it != ATTACHMENTS_KEY })
                            selectedAttachments.clear()
                            selectedAttachments.addAll(values[ATTACHMENTS_KEY].orEmpty().lines().filter(String::isNotBlank))
                            sectionIndex = 0
                            showErrors = false
                            page = "preview"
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
                        selectedAttachments = selectedAttachments,
                        showErrors = showErrors,
                        message = message,
                        modifier = Modifier.padding(insets),
                        onValueChange = { id, value ->
                            fieldValues[id] = value
                        },
                        onPickAttachments = {
                            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "*/*"
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                            }
                            attachmentPicker.launch(intent)
                        },
                        onRemoveAttachment = {
                            selectedAttachments.remove(it)
                        },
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
                    val values = fieldValues.toMap() + if (selectedAttachments.isNotEmpty()) {
                        mapOf(ATTACHMENTS_KEY to selectedAttachments.joinToString("\n"))
                    } else emptyMap()
                    PreviewScreen(
                        school = school,
                        values = values,
                        message = message,
                        modifier = Modifier.padding(insets),
                        onBack = {
                            page = "form"
                            showErrors = false
                        },
                        onExport = {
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
                        selectedAttachments.clear()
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
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = AppNavy)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("FUK · NELFUND REFUND", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB9D2FF), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(9.dp))
                    Text("Fast, Secure and Reliable", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(7.dp))
                    Text("Prepare a clear refund request draft and keep control of your information. No request is submitted from this app.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE1EAFE))
                    Spacer(Modifier.height(14.dp))
                    val fukSchool = schools.firstOrNull { it.schoolId == "fuk" }
                    if (fukSchool != null) {
                        Button(
                            onClick = { onChoose(fukSchool) },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AppNavy),
                        ) { Text("Start FUK request", fontWeight = FontWeight.Bold) }
                    }
                }
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(14.dp))
            PrivacyNotice()
            Spacer(Modifier.height(18.dp))
            Text("AVAILABLE TEMPLATES", style = MaterialTheme.typography.labelLarge, color = AppRoyal, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("FUK template information is partial; confirm requirements with the Bursary.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
        items(schools.sortedBy { if (it.schoolId == "fuk") 0 else 1 }, key = SchoolConfig::schoolId) { school ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(school.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (school.status == ConfigStatus.partial) "Partial details — verify with your school before use."
                        else "General template only — school-specific requirements are not confirmed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(school.statusNote, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { onChoose(school) }, modifier = Modifier.fillMaxWidth()) { Text("Start a request") }
                }
            }
        }
        item { Text("No information is sent from this app.", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 20.dp)) }
    }
}

@Composable
private fun PrivacyNotice() {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE3EFE9))) {
        Column(Modifier.padding(16.dp)) {
            Text("PRIVATE BY DESIGN", style = MaterialTheme.typography.labelLarge, color = AppGreen, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("Your details stay on this device. This is an unofficial helper; it does not contact NELFUND or your university.", style = MaterialTheme.typography.bodyMedium)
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
    selectedAttachments: List<String>,
    showErrors: Boolean,
    message: String,
    modifier: Modifier,
    onValueChange: (String, String) -> Unit,
    onPickAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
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
            if (section == FormSection.Extras && school.attachments != null) {
                Text(school.attachments.note, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text("Select any file type. Only file names are listed in this draft; file contents are not embedded or sent.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onPickAttachments, modifier = Modifier.fillMaxWidth()) {
                    Text("Choose attachments")
                }
                selectedAttachments.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = true, onCheckedChange = { if (!it) onRemoveAttachment(item) })
                        Text(item, Modifier.weight(1f))
                        TextButton(onClick = { onRemoveAttachment(item) }) { Text("Remove") }
                    }
                }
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
    onExport: () -> Unit,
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
                    Text("NOT OFFICIAL OR SUBMITTED", fontWeight = FontWeight.Bold, color = Color(0xFF805019))
                    Spacer(Modifier.height(4.dp))
                    Text(resolveSchoolTemplate(school.pdf.unofficialNotice, displaySchoolName))
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE3EFE9))) {
                Column(Modifier.padding(16.dp)) {
                    Text("AMOUNTS ARE ENTERED BY YOU", fontWeight = FontWeight.Bold, color = AppGreen)
                    Spacer(Modifier.height(5.dp))
                    Text("This app does not calculate or adjust refund amounts. Check the amounts and school requirements before using this draft.")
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
            val attachmentNames = values[ATTACHMENTS_KEY].orEmpty().lines().filter(String::isNotBlank)
            if (attachmentNames.isNotEmpty()) {
                Text("Attachments listed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                attachmentNames.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                Spacer(Modifier.height(10.dp))
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(18.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Edit") }
            Button(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Create PDF") }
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onEdit(request) }) { Text("Edit") }
                            TextButton(onClick = { onExport(request) }) { Text("Create / share PDF") }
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
    Extras("Eligibility and attachments"),
}

private fun SchoolConfig.sections(): List<FormSection> = buildList {
    add(FormSection.Student)
    if (fields.any { it.section() == FormSection.Fees }) add(FormSection.Fees)
    if (fields.any { it.section() == FormSection.Bank }) add(FormSection.Bank)
    if (fields.any { it.section() == FormSection.Extras } || attachments != null) add(FormSection.Extras)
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

private const val ATTACHMENTS_KEY = "_selected_attachments"
private val BANK_FIELD_IDS = setOf("account_name", "bank_name", "account_number")
