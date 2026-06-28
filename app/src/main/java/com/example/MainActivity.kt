package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DiagnosisRecord
import com.example.ui.AppState
import com.example.ui.DiagnosisViewModel
import com.example.ui.SymptomItem
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MainScreen()
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: DiagnosisViewModel = viewModel()) {
    val currentStep = viewModel.currentAppState

    Scaffold(
        topBar = {
            TopAppBarSection(
                currentState = currentStep,
                onBack = {
                    when (currentStep) {
                        AppState.STEP_PROFILE -> viewModel.navigateTo(AppState.HOME)
                        AppState.STEP_SYMPTOMS -> viewModel.navigateTo(AppState.STEP_PROFILE)
                        AppState.STEP_SEVERITY -> viewModel.navigateTo(AppState.STEP_SYMPTOMS)
                        AppState.STEP_PROMPT -> viewModel.navigateTo(AppState.STEP_SEVERITY)
                        AppState.REPORT_RESULT -> {
                            if (viewModel.selectedHistoryRecord != null) {
                                viewModel.navigateTo(AppState.HOME)
                            } else {
                                viewModel.navigateTo(AppState.STEP_PROMPT)
                            }
                        }
                        else -> viewModel.navigateTo(AppState.HOME)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CustomProgressBar(currentState = currentStep)
            
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                    },
                    label = "ScreenTransition"
                ) { state ->
                    when (state) {
                        AppState.HOME -> HomeScreen(viewModel)
                        AppState.STEP_PROFILE -> ProfileStepScreen(viewModel)
                        AppState.STEP_SYMPTOMS -> SymptomsStepScreen(viewModel)
                        AppState.STEP_SEVERITY -> SeverityStepScreen(viewModel)
                        AppState.STEP_PROMPT -> PromptStepScreen(viewModel)
                        AppState.ANALYSIS_LOADING -> LoadingScreen()
                        AppState.REPORT_RESULT -> ReportResultScreen(viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomProgressBar(currentState: AppState) {
    val (stepNum, stepTotal, stepTitle) = when (currentState) {
        AppState.STEP_PROFILE -> Triple(1, 4, "ثبت مشخصات عمومی")
        AppState.STEP_SYMPTOMS -> Triple(2, 4, "ثبت علائم و نشانه‌ها")
        AppState.STEP_SEVERITY -> Triple(3, 4, "تعیین شدت و مدت زمان")
        AppState.STEP_PROMPT -> Triple(4, 4, "تایید پرامپت ارزیابی هوشمند")
        else -> return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            // Filled
            val fraction = stepNum.toFloat() / stepTotal.toFloat()
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "گام $stepNum از $stepTotal: $stepTitle",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

// --- Top Bar ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBarSection(currentState: AppState, onBack: () -> Unit) {
    val title = when (currentState) {
        AppState.HOME -> stringResource(R.string.app_name)
        AppState.STEP_PROFILE -> "۱. مشخصات کلی"
        AppState.STEP_SYMPTOMS -> "۲. انتخاب علائم"
        AppState.STEP_SEVERITY -> "۳. شدت و مدت"
        AppState.STEP_PROMPT -> "۴. تایید نهایی پرامپت"
        AppState.ANALYSIS_LOADING -> "در حال تحلیل سلامت..."
        AppState.REPORT_RESULT -> "📊 گزارش ارزیابی سلامت سینا"
    }

    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        },
        navigationIcon = {
            if (currentState != AppState.HOME && currentState != AppState.ANALYSIS_LOADING) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent
        )
    )
}

// --- HOME SCREEN ---
@Composable
fun HomeScreen(viewModel: DiagnosisViewModel) {
    val history by viewModel.diagnosisHistory.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = "به دستیار هوشمند سلامت سینا خوش آمدید",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 32.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "با پاسخ به چند سوال ساده و بررسی علائم توسط هوش مصنوعی، گزارش ارزیابی سلامت شخصی خود را دریافت کنید.",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.startNewDiagnosis() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_diagnosis_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "شروع ارزیابی و تشخیص بیماری",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // History Section Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "تاریخچه بررسی‌های سلامت شما",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (history.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "هنوز هیچ سابقه بررسی ثبت نشده است.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                history.forEach { record ->
                    HistoryItem(
                        record = record,
                        onView = { viewModel.viewPastRecord(record) },
                        onDelete = { viewModel.deleteHistoryRecord(record) }
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryItem(
    record: DiagnosisRecord,
    onView: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedDate = remember(record.timestamp) {
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        sdf.format(Date(record.timestamp))
    }

    val (urgencyColor, urgencyText) = when (record.urgency) {
        "HIGH" -> Color(0xFFEF4444) to "مراجعه فوری پزشک"
        "MEDIUM" -> Color(0xFFF59E0B) to "پیگیری متوسط"
        else -> Color(0xFF10B981) to "خودمراقبتی / عادی"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onView)
            .testTag("history_record_item_${record.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left urgency bar indicator
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(urgencyColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "سن: ${record.age} سال | ${record.gender}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(urgencyColor.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = urgencyText,
                            fontSize = 11.sp,
                            color = urgencyColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "علائم: " + record.symptoms.ifEmpty { "عمومی" },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedDate,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "حذف سابقه",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                )
            }
        }
    }
}

// --- STEP 1: PATIENT PROFILE ---
@Composable
fun ProfileStepScreen(viewModel: DiagnosisViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "مشخصات کلی بیمار را وارد کنید",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "این اطلاعات به تشخیص دقیق‌تر بیماری توسط هوش مصنوعی کمک می‌کند.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Age Input
        OutlinedTextField(
            value = viewModel.patientAge,
            onValueChange = { if (it.length <= 3 && it.all { char -> char.isDigit() }) viewModel.patientAge = it },
            label = { Text("سن (سال)") },
            placeholder = { Text("مثال: ۲۸") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("age_input"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Gender Selector
        Text(
            text = "جنسیت:",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            listOf("مرد", "زن").forEach { gender ->
                val isSelected = viewModel.patientGender == gender
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clickable { viewModel.patientGender = gender }
                        .testTag("gender_${if (gender == "مرد") "male" else "female"}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (gender == "مرد") Icons.Default.Person else Icons.Default.AccountBox,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = gender,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Chronic Diseases Input
        OutlinedTextField(
            value = viewModel.patientChronicDiseases,
            onValueChange = { viewModel.patientChronicDiseases = it },
            label = { Text("بیماری‌های زمینه‌ای یا بارداری") },
            placeholder = { Text("مثال: دیابت، فشار خون بالا، باردار (سه ماهه دوم)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chronic_diseases_input"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                if (viewModel.patientAge.isEmpty()) {
                    viewModel.patientAge = "0" // Default if empty
                }
                viewModel.navigateTo(AppState.STEP_SYMPTOMS)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("profile_next_btn"),
            shape = RoundedCornerShape(50.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "مرحله بعد: انتخاب علائم",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// --- STEP 2: SYMPTOMS SELECTION ---
@Composable
fun SymptomsStepScreen(viewModel: DiagnosisViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "چه علائمی را تجربه می‌کنید؟",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "لطفاً تمام مواردی که در ۲۴ ساعت گذشته داشته‌اید را انتخاب کنید.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Grid of symptoms
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(viewModel.availableSymptoms) { symptom ->
                val isSelected = viewModel.selectedSymptoms.contains(symptom.name)
                SymptomChip(
                    symptom = symptom,
                    isSelected = isSelected,
                    onToggle = { viewModel.toggleSymptom(symptom.name) }
                )
            }
        }

        // Beautiful Lavender Insight Preview Card
        InsightCardPreview()

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                viewModel.navigateTo(AppState.STEP_SEVERITY)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("symptoms_next_btn"),
            shape = RoundedCornerShape(50.dp) // pill button
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "تایید و ادامه",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun InsightCardPreview() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(24.dp), // rounded-3xl
        colors = CardDefaults.cardColors(
            containerColor = if (isSystemInDarkTheme()) Color(0xFF21113E) else Color(0xFFE8DEF8)
        ),
        border = BorderStroke(1.dp, if (isSystemInDarkTheme()) Color(0xFFCCC2DC).copy(alpha = 0.4f) else Color(0xFF6750A4).copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp)) // rounded-2xl
                    .background(if (isSystemInDarkTheme()) Color(0xFF6750A4) else Color(0xFF6750A4)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite, // representing health psychology
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تحلیل هوشمند",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSystemInDarkTheme()) Color(0xFFE8DEF8) else Color(0xFF21005D)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "هوش مصنوعی آماده ارائه گزارش دقیق بر اساس علائم شماست.",
                    fontSize = 12.sp,
                    color = if (isSystemInDarkTheme()) Color(0xFFD0C4E8) else Color(0xFF49454F),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
fun SymptomChip(
    symptom: SymptomItem,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val icon = when (symptom.iconName) {
        "headache" -> Icons.Default.Warning
        "sore_throat" -> Icons.Default.Info
        "fever" -> Icons.Default.Star
        "cough", "cough_wet", "runny_nose", "shortness_of_breath" -> Icons.Default.PlayArrow
        "body_ache" -> Icons.Default.Build
        "fatigue" -> Icons.Default.Menu
        "stomach_pain", "nausea", "diarrhea" -> Icons.Default.Favorite
        "rash" -> Icons.Default.LocationOn
        else -> Icons.Default.Check
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable(onClick = onToggle)
            .testTag("symptom_chip_${symptom.name}"),
        shape = RoundedCornerShape(16.dp), // rounded-2xl
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFD7E3FF) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFF005AC1) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color(0xFF005AC1) else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = symptom.name,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color(0xFF001B3E) else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

// --- STEP 3: SEVERITY & DURATION ---
@Composable
fun SeverityStepScreen(viewModel: DiagnosisViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "شدت و مدت زمان نشانه‌ها را مشخص کنید",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "این مورد به تشخیص درجه خطر و لزوم ارجاع به پزشک کمک شایانی می‌کند.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Severity Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "شدت علائم بیماری:",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${viewModel.severityLevel} از ۱۰",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Slider(
            value = viewModel.severityLevel.toFloat(),
            onValueChange = { viewModel.severityLevel = it.toInt() },
            valueRange = 1f..10f,
            steps = 8,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("severity_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "خفیف (۱)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Text(text = "متوسط (۵)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Text(text = "بسیار شدید (۱۰)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Symptoms Duration Options
        Text(
            text = "چه مدت است که این نشانه‌ها شروع شده‌اند؟",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        val durations = listOf("امروز شروع شده", "۲ روز", "۳ تا ۵ روز", "۱ هفته", "بیش از ۱ هفته")
        durations.forEach { duration ->
            val isSelected = viewModel.symptomsDuration == duration
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { viewModel.symptomsDuration = duration }
                    .testTag("duration_$duration"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { viewModel.symptomsDuration = duration }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = duration,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Additional Notes
        Text(
            text = "توضیحات تکمیلی (دلخواه):",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = viewModel.additionalNotes,
            onValueChange = { viewModel.additionalNotes = it },
            placeholder = { Text("مثال: سردردم ضربان‌دار است و با نور بدتر می‌شود...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .testTag("additional_notes_input"),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                viewModel.generatePrompt()
                viewModel.navigateTo(AppState.STEP_PROMPT)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("severity_next_btn"),
            shape = RoundedCornerShape(50.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "مرحله بعد: ساخت پرامپت هوشمند",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// --- STEP 4: PROMPT REVIEW ---
@Composable
fun PromptStepScreen(viewModel: DiagnosisViewModel) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "پرامپت تشخیص و ارزیابی سلامت آماده است",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "همانطور که درخواست کردید، پرامپت زیر بر اساس سوالات تا به اینجا ساخته شده است. می‌توانید آن را کپی کنید یا مستقیم در برنامه تحلیل کنید.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Display the generated prompt
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = viewModel.generatedPromptText,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.ContentOrRtl)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Show Error if API key is missing
        if (viewModel.apiErrorState == "API_KEY_MISSING") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "⚠️ کلید دسترسی به هوش مصنوعی یافت نشد!",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "می‌توانید با دکمه زیر پرامپت را کپی کرده و به چت‌بات‌های وب بفرستید، یا کلید خود را در منوی تنظیمات AI Studio (قسمت Secrets) وارد کنید.",
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Action Buttons
        Button(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Sina Health Prompt", viewModel.generatedPromptText)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "پرامپت با موفقیت در حافظه موقت کپی شد!", Toast.LENGTH_SHORT).show()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("copy_prompt_btn")
        ) {
            Icon(imageVector = Icons.Default.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "کپی کردن متن کامل پرامپت",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                viewModel.analyzeWithAI()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("analyze_ai_btn")
        ) {
            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "تحلیل مستقیم و تولید گزارش با هوش مصنوعی سینا",
                fontSize = 14.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --- ANALYSIS LOADING SCREEN ---
@Composable
fun LoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(56.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 5.dp
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "هوش مصنوعی سلامت سینا در حال ارزیابی است...",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "علائم، شدت بیماری و اطلاعات زمینه‌ای شما با جدیدترین پروتکل‌های ارزیابی سنجیده شده و تا چند ثانیه دیگر گزارش نهایی آماده می‌شود.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

// --- REPORT RESULT SCREEN ---
@Composable
fun ReportResultScreen(viewModel: DiagnosisViewModel) {
    val context = LocalContext.current
    val record = viewModel.selectedHistoryRecord

    val (urgencyColor, urgencyTitle, urgencyDesc) = when (viewModel.urgencyLevel) {
        "HIGH" -> Triple(
            Color(0xFFEF4444),
            "قرمز (مراجعه فوری به پزشک)",
            "علائم شما نشان‌دهنده لزوم پیگیری سریع یا مراجعه به مرکز درمانی است. لطفاً توصیه‌های گزارش را با دقت بخوانید."
        )
        "MEDIUM" -> Triple(
            Color(0xFFF59E0B),
            "زرد (پیگیری متوسط)",
            "علائم شما در حد متوسط ارزیابی شده است. در روزهای آینده وضعیت خود را رصد کنید و در صورت بدتر شدن به پزشک مراجعه کنید."
        )
        else -> Triple(
            Color(0xFF10B981),
            "سبز (خودمراقبتی و پیگیری عادی)",
            "علائم شما احتمالاً با استراحت، رژیم غذایی سالم و خودمراقبتی‌های خانگی برطرف می‌شوند. نگران نباشید."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start
    ) {
        // Diagnosis Source Info
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (record != null) "گزارش ارزیابی سلامت بایگانی شده" else "گزارش جدید ارزیابی سلامت",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "مشخصات ارزیابی: سن ${viewModel.patientAge} سال | جنسیت: ${viewModel.patientGender} | شدت علائم: ${viewModel.severityLevel} از ۱۰",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Urgency Alert Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = urgencyColor.copy(alpha = 0.08f)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, urgencyColor.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = urgencyColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "وضعیت درجه اضطرار: $urgencyTitle",
                        fontWeight = FontWeight.Bold,
                        color = urgencyColor,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = urgencyDesc,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Main Report Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "📝 جزئیات گزارش ارزیابی سلامت سینا:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Render the report with styled segments (Bold / Section Titles)
                val paragraphs = viewModel.aiReportContent.split("\n")
                paragraphs.forEach { para ->
                    if (para.trim().isNotEmpty()) {
                        val isHeader = para.trim().startsWith("۱.") ||
                                para.trim().startsWith("۲.") ||
                                para.trim().startsWith("۳.") ||
                                para.trim().startsWith("۴.") ||
                                para.trim().startsWith("۵.") ||
                                para.trim().startsWith("⚠️") ||
                                para.trim().startsWith("🩺") ||
                                para.trim().startsWith("📋") ||
                                para.trim().startsWith("🔍") ||
                                para.trim().startsWith("💊") ||
                                para.trim().startsWith("🚨")

                        Text(
                            text = para.replace("**", "").replace("#", ""),
                            fontSize = if (isHeader) 15.sp else 13.sp,
                            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                            color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(bottom = 8.dp),
                            style = LocalTextStyle.current.copy(textDirection = TextDirection.ContentOrRtl)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Copy Report Button
        Button(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Sina Health Report", viewModel.aiReportContent)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "کل متن گزارش در حافظه موقت کپی شد!", Toast.LENGTH_SHORT).show()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("copy_report_btn")
        ) {
            Icon(imageVector = Icons.Default.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "کپی کردن متن کامل گزارش ارزیابی",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Back to Home Button
        Button(
            onClick = {
                viewModel.navigateTo(AppState.HOME)
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("finish_report_btn")
        ) {
            Text(
                text = "بازگشت به صفحه اصلی",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
