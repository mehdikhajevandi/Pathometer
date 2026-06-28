package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiApiClient
import com.example.data.AppDatabase
import com.example.data.DiagnosisRecord
import com.example.data.DiagnosisRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Simple UI state enum for managing navigation/view transitions inside a single screen
enum class AppState {
    HOME,             // Main onboarding and past history
    STEP_PROFILE,     // Patient Profile (Age, Gender, Chronic diseases)
    STEP_SYMPTOMS,    // Symptom Selection
    STEP_SEVERITY,    // Severity & Duration
    STEP_PROMPT,      // Prompt review & direct analysis option
    ANALYSIS_LOADING, // AI calling state
    REPORT_RESULT     // Final diagnosis report view
}

data class SymptomItem(
    val name: String,
    val iconName: String, // mapped to icons in UI
    val category: String
)

class DiagnosisViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DiagnosisRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = DiagnosisRepository(database.diagnosisDao())
    }

    // List of past diagnostic records from the local Room database
    val diagnosisHistory: StateFlow<List<DiagnosisRecord>> = repository.allRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current screen navigation state
    var currentAppState by mutableStateOf(AppState.HOME)
        private set

    // Current Diagnosis Inputs
    var patientAge by mutableStateOf("")
    var patientGender by mutableStateOf("مرد") // Default: مرد (Male)
    var patientChronicDiseases by mutableStateOf("") // e.g. دیابت، فشار خون

    val availableSymptoms = listOf(
        SymptomItem("سردرد", "headache", "عمومی"),
        SymptomItem("گلو درد", "sore_throat", "تنفسی"),
        SymptomItem("تب", "fever", "عمومی"),
        SymptomItem("سرفه خشک", "cough", "تنفسی"),
        SymptomItem("سرفه خلط‌دار", "cough_wet", "تنفسی"),
        SymptomItem("آبریزش بینی", "runny_nose", "تنفسی"),
        SymptomItem("بدن درد و کوفتگی", "body_ache", "عمومی"),
        SymptomItem("خستگی شدید", "fatigue", "عمومی"),
        SymptomItem("تنگی نفس", "shortness_of_breath", "تنفسی"),
        SymptomItem("سرگیجه", "dizziness", "عمومی"),
        SymptomItem("دل درد", "stomach_pain", "گوارشی"),
        SymptomItem("تهوع یا استفراغ", "nausea", "گوارشی"),
        SymptomItem("اسهال", "diarrhea", "گوارشی"),
        SymptomItem("لرز و عرق کردن", "chills", "عمومی"),
        SymptomItem("از دست دادن بویایی یا چشایی", "loss_of_taste", "عمومی"),
        SymptomItem("حساسیت یا جوش پوستی", "rash", "پوستی")
    )

    var selectedSymptoms by mutableStateOf(setOf<String>())
        private set

    var severityLevel by mutableIntStateOf(5) // Scale 1 to 10
    var symptomsDuration by mutableStateOf("۲ روز") // e.g. "۲ روز", "۱ هفته"
    var additionalNotes by mutableStateOf("")

    // Constructed Prompt and AI Response States
    var generatedPromptText by mutableStateOf("")
        private set

    var aiReportContent by mutableStateOf("")
        private set

    var urgencyLevel by mutableStateOf("MEDIUM") // LOW, MEDIUM, HIGH
        private set

    var apiErrorState by mutableStateOf<String?>(null)

    // Selected record for viewing from history
    var selectedHistoryRecord by mutableStateOf<DiagnosisRecord?>(null)

    fun navigateTo(state: AppState) {
        currentAppState = state
    }

    fun startNewDiagnosis() {
        patientAge = ""
        patientGender = "مرد"
        patientChronicDiseases = ""
        selectedSymptoms = emptySet()
        severityLevel = 5
        symptomsDuration = "۲ روز"
        additionalNotes = ""
        generatedPromptText = ""
        aiReportContent = ""
        urgencyLevel = "MEDIUM"
        apiErrorState = null
        selectedHistoryRecord = null
        navigateTo(AppState.STEP_PROFILE)
    }

    fun toggleSymptom(symptomName: String) {
        selectedSymptoms = if (selectedSymptoms.contains(symptomName)) {
            selectedSymptoms - symptomName
        } else {
            selectedSymptoms + symptomName
        }
    }

    fun generatePrompt() {
        val ageText = if (patientAge.isNotEmpty()) "$patientAge ساله" else "سن نامشخص"
        val symptomsText = if (selectedSymptoms.isNotEmpty()) selectedSymptoms.joinToString("، ") else "علامت خاصی انتخاب نشده است"
        val chronicText = if (patientChronicDiseases.isNotEmpty()) "دارای بیماری‌های زمینه‌ای: $patientChronicDiseases" else "بدون بیماری زمینه‌ای خاص"

        val prompt = """
            شما یک دستیار هوش مصنوعی پزشکی و سلامت هوشمند و بسیار دقیق به نام «سینا» هستید. 
            یک کاربر مشخصات و علائم بیماری خود را به شرح زیر اعلام کرده است. لطفاً یک ارزیابی و گزارش سلامت دقیق، علمی، همدلانه و به زبان فارسی بنویسید.
            
            مشخصات کاربر:
            - سن: $ageText
            - جنسیت: $patientGender
            - بیماری‌های زمینه‌ای یا داروهای مصرفی: $chronicText
            
            نشانه‌های بیماری (علائم):
            - علائم انتخاب شده: $symptomsText
            - شدت علائم (از ۱ تا ۱۰): $severityLevel از ۱۰
            - مدت زمان شروع علائم: $symptomsDuration
            - توضیحات تکمیلی بیمار: ${additionalNotes.ifEmpty { "توضیحاتی ارائه نشده است." }}
            
            ساختار گزارش خروجی شما باید دقیقاً به این شکل باشد و از علامت‌های مناسب برای خوانایی (مانند بولت‌ها و هدینگ‌ها) استفاده کنید:
            
            ۱. 🩺 خلاصه وضعیت بیمار:
            [یک پاراگراف کوتاه تحلیل کلی از مشخصات و شدت حال بیمار]
            
            ۲. 📋 تشخیص‌های احتمالی (تا ۳ مورد):
            [ذکر علل احتمالی به ترتیب شانس و با درصد حدودی احتمال یا شدت خطر]
            
            ۳. 🔍 تحلیل و بررسی نشانه‌ها:
            [تحلیل اینکه چرا این نشانه‌ها در کنار هم رخ داده‌اند و چه فرضیاتی وجود دارد]
            
            ۴. 💊 توصیه‌ها و مراقبت‌های اولیه (طب سنتی ملایم، خودمراقبتی، مصرف مایعات):
            [اقدامات خانگی ایمن، داروها یا دمنوش‌های عمومی بدون ضرر، استراحت و رژیم غذایی پیشنهادی]
            
            ۵. 🚨 درجه اضطرار و لزوم مراجعه به پزشک:
            [مشخص کردن وضعیت اضطرار: سبز (عادی/خودمراقبتی)، زرد (پیگیری متوسط در روزهای آینده)، قرمز (مراجعه فوری به پزشک یا اورژانس) به همراه علائم خطرناکی که اگر دیده شوند باید سریعاً اقدام کرد]
            
            ⚠️ سلب مسئولیت پزشکی:
            تأکید کنید که این گزارش صرفاً یک تحلیل مبتنی بر هوش مصنوعی است و به هیچ وجه جایگزین نظر، تشخیص یا تجویز پزشک متخصص نیست.
        """.trimIndent()

        generatedPromptText = prompt
    }

    fun viewPastRecord(record: DiagnosisRecord) {
        selectedHistoryRecord = record
        aiReportContent = record.aiReport
        generatedPromptText = record.generatedPrompt
        urgencyLevel = record.urgency
        // Set other fields to reflect the selected record details
        patientAge = record.age.toString()
        patientGender = record.gender
        symptomsDuration = record.duration
        severityLevel = record.severity
        additionalNotes = record.additionalNotes
        selectedSymptoms = record.symptoms.split("، ").filter { it.isNotEmpty() }.toSet()

        navigateTo(AppState.REPORT_RESULT)
    }

    fun analyzeWithAI() {
        navigateTo(AppState.ANALYSIS_LOADING)
        apiErrorState = null

        viewModelScope.launch {
            val response = GeminiApiClient.generateContent(generatedPromptText)

            if (response == "ERROR_KEY_MISSING") {
                apiErrorState = "API_KEY_MISSING"
                navigateTo(AppState.STEP_PROMPT)
                return@launch
            }

            aiReportContent = response

            // Determine urgency based on keywords in the AI response
            urgencyLevel = when {
                response.contains("قرمز") || response.contains("فوری") || response.contains("اورژانس") || response.contains("🚨") -> "HIGH"
                response.contains("زرد") || response.contains("متوسط") || response.contains("پزشک مراجعه") -> "MEDIUM"
                else -> "LOW"
            }

            // Save the report to local Room database
            saveDiagnosisToHistory()

            navigateTo(AppState.REPORT_RESULT)
        }
    }

    private suspend fun saveDiagnosisToHistory() {
        try {
            val record = DiagnosisRecord(
                age = patientAge.toIntOrNull() ?: 0,
                gender = patientGender,
                symptoms = selectedSymptoms.joinToString("، "),
                severity = severityLevel,
                duration = symptomsDuration,
                additionalNotes = additionalNotes,
                generatedPrompt = generatedPromptText,
                aiReport = aiReportContent,
                urgency = urgencyLevel
            )
            repository.insert(record)
        } catch (e: Exception) {
            Log.e("DiagnosisViewModel", "Failed to save record", e)
        }
    }

    fun deleteHistoryRecord(record: DiagnosisRecord) {
        viewModelScope.launch {
            repository.delete(record)
        }
    }
}
