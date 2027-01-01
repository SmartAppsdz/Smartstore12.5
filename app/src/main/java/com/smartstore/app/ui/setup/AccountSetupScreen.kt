package com.smartstore.app.ui.setup
import com.smartstore.app.ui.SmartIcons

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** الخطوة 2 من 2: حساب المدير (اسم المستخدم وكلمة السر) يُنشأ مرة واحدة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSetupScreen(
    onBack: () -> Unit,
    onFinish: (username: String, password: String) -> Unit,
    stepNumber: Int = 2,
    totalSteps: Int = 2
) {
    val scroll = rememberScrollState()
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }

    val nameOk = username.trim().length >= 3
    val passOk = password.length >= 6
    val matchOk = confirm == password && confirm.isNotEmpty()
    val canFinish = nameOk && passOk && matchOk

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) { Text("رجوع") }
                    Button(
                        onClick = { onFinish(username.trim(), password) },
                        enabled = canFinish,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(2f).height(54.dp)
                    ) { Text("إنهاء الإعداد", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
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
            SetupHeader(
                step = stepNumber,
                total = totalSteps,
                title = "إنشاء حساب المدير",
                subtitle = "ستستعمل هذا الاسم وكلمة السر لتسجيل الدخول. احتفظ بهما في مكان آمن، لأنه لا يمكن استعادتهما من التطبيق."
            )

            SectionCard(title = "بيانات الدخول") {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("اسم المستخدم") },
                    leadingIcon = { Icon(SmartIcons.User, null) },
                    singleLine = true,
                    isError = username.isNotEmpty() && !nameOk,
                    supportingText = { Text("3 أحرف على الأقل") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة السر") },
                    leadingIcon = { Icon(SmartIcons.Lock, null) },
                    singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { show = !show }) {
                            Icon(if (show) SmartIcons.VisibilityOff else SmartIcons.VisibilityOn, null)
                        }
                    },
                    isError = password.isNotEmpty() && !passOk,
                    supportingText = { Text("6 أحرف أو أرقام على الأقل") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text("تأكيد كلمة السر") },
                    leadingIcon = { Icon(SmartIcons.Lock, null) },
                    singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = confirm.isNotEmpty() && !matchOk,
                    supportingText = { if (confirm.isNotEmpty() && !matchOk) Text("كلمتا السر غير متطابقتين") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
