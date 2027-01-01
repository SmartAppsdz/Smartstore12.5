package com.smartstore.app.ui.setup
import com.smartstore.app.ui.SmartIcons

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale

data class StoreSetup(
    val storeName: String,
    val businessType: String,
    val currencyCode: String,
    val languageTag: String,
    val phone: String,
    val address: String,
    val latitude: Double?,
    val longitude: Double?
)

data class Option(val code: String, val label: String)

val BUSINESS_TYPES = listOf(
    Option("retail", "تجارة تجزئة وسوبرماركت"),
    Option("grocery", "بقالة ومواد غذائية"),
    Option("electronics", "إلكترونيات وهواتف"),
    Option("clothing", "ملابس وأزياء"),
    Option("restaurant", "مطاعم ومقاهي"),
    Option("services", "خدمات وصيانة"),
    Option("pharmacy", "صيدليات ومستحضرات"),
    Option("wholesale", "تجارة جملة وتوزيع"),
    Option("general", "أنشطة تجارية عامة")
)

val CURRENCIES = listOf(
    Option("DZD", "دينار جزائري (دج)"),
    Option("MAD", "درهم مغربي (د.م)"),
    Option("TND", "دينار تونسي (د.ت)"),
    Option("EUR", "يورو (€)"),
    Option("USD", "دولار أمريكي ($)")
)

val LANGUAGES = listOf(
    Option("ar", "العربية"),
    Option("fr", "Français"),
    Option("en", "English")
)

/** الخطوة 1 من 2: بيانات المتجر. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupStoreScreen(onNext: (StoreSetup) -> Unit, totalSteps: Int = 2) {
    val context = LocalContext.current
    val scroll = rememberScrollState()

    var storeName by rememberSaveable { mutableStateOf("") }
    var businessType by rememberSaveable { mutableStateOf(BUSINESS_TYPES.first().code) }
    var currency by rememberSaveable { mutableStateOf(CURRENCIES.first().code) }
    var language by rememberSaveable { mutableStateOf("ar") }
    var phone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var locating by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }

    val nameError = storeName.isBlank()
    val phoneError = phone.isNotBlank() && !phone.matches(Regex("^[+0-9 ]{6,20}$"))
    val canContinue = !nameError && !phoneError

    @SuppressLint("MissingPermission")
    fun fetchLocation() {
        locating = true
        locationError = null
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { loc ->
                locating = false
                if (loc == null) {
                    locationError = "تعذّر تحديد الموقع، جرّب في مكان مفتوح."
                    return@addOnSuccessListener
                }
                latitude = loc.latitude
                longitude = loc.longitude
                try {
                    @Suppress("DEPRECATION")
                    val line = Geocoder(context, Locale("ar"))
                        .getFromLocation(loc.latitude, loc.longitude, 1)
                        ?.firstOrNull()?.getAddressLine(0)
                    if (!line.isNullOrBlank()) address = line
                } catch (_: Exception) { }
            }
            .addOnFailureListener {
                locating = false
                locationError = "خطأ في تحديد الموقع."
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) fetchLocation()
        else locationError = "صلاحية الموقع مرفوضة. يمكنك كتابة العنوان يدوياً."
    }

    fun onLocationClick() {
        val hasPermission = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ).any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (hasPermission) fetchLocation()
        else permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Button(
                    onClick = {
                        onNext(
                            StoreSetup(
                                storeName = storeName.trim(),
                                businessType = businessType,
                                currencyCode = currency,
                                languageTag = language,
                                phone = phone.trim(),
                                address = address.trim(),
                                latitude = latitude,
                                longitude = longitude
                            )
                        )
                    },
                    enabled = canContinue,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(54.dp)
                ) {
                    Text("التالي", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SetupHeader(step = 1, total = totalSteps, title = "معلومات المتجر", subtitle = "أدخل بيانات متجرك، ويمكنك تعديلها لاحقاً من الإعدادات.")

            SectionCard(title = "الهوية") {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("اسم المتجر *") },
                    leadingIcon = { Icon(SmartIcons.StoreBrand, null) },
                    singleLine = true,
                    isError = storeName.isNotEmpty() && nameError,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectField("نوع النشاط التجاري", BUSINESS_TYPES, businessType) { businessType = it }
            }

            SectionCard(title = "الإعدادات") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) {
                        SelectField("العملة", CURRENCIES, currency) { currency = it }
                    }
                    Box(Modifier.weight(1f)) {
                        SelectField("اللغة", LANGUAGES, language) { language = it }
                    }
                }
            }

            SectionCard(title = "التواصل") {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("هاتف المتجر") },
                    leadingIcon = { Icon(SmartIcons.Phone, null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = phoneError,
                    supportingText = { if (phoneError) Text("رقم الهاتف غير صحيح") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("العنوان") },
                    leadingIcon = { Icon(SmartIcons.Location, null) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = { onLocationClick() },
                    enabled = !locating,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (locating) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("جارٍ تحديد الموقع…")
                    } else {
                        Icon(SmartIcons.MyLocation, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (latitude != null) "تحديث الموقع الحالي" else "استخدام موقعي الحالي")
                    }
                }
                locationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (latitude != null && longitude != null) {
                    Text(
                        "الإحداثيات: ${"%.5f".format(latitude)}, ${"%.5f".format(longitude)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** ترويسة مشتركة للخطوات: مؤشر التقدم وعنوان ووصف. */
@Composable
fun SetupHeader(step: Int, title: String, subtitle: String, total: Int = 2) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "الخطوة $step من $total",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        LinearProgressIndicator(
            progress = { step.toFloat() / total },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** بطاقة قسم بعنوان واضح وحواف مدوّرة. */
@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                content()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectField(label: String, options: List<Option>, selectedCode: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selected = options.firstOrNull { it.code == selectedCode }?.label ?: ""

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSelect(option.code)
                        expanded = false
                    }
                )
            }
        }
    }
}
