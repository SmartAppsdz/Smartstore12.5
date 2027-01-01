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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.smartstore.app.data.ActivityRegistry
import com.smartstore.app.data.ActivityVault
import com.smartstore.app.util.findActivity
import com.smartstore.app.util.findFragmentActivity

/**
 * إنشاء نشاط جديد: 1) المتجر ونوع النشاط  2) حساب المدير  3) رمزا الحذف.
 * عند الإنهاء: إنشاء السجل، حفظ الرموز وكلمة السر المشفّرة، التبديل، ثم إعادة الإنشاء.
 */
@Composable
fun NewActivityFlow(onCancel: () -> Unit) {
    val ctx = LocalContext.current
    var step by rememberSaveable { mutableStateOf(1) }
    var store by remember { mutableStateOf<StoreSetup?>(null) }
    var account by remember { mutableStateOf<Pair<String, String>?>(null) }

    when (step) {
        1 -> SetupStoreScreen(totalSteps = 3, onNext = { s -> store = s; step = 2 })
        2 -> AccountSetupScreen(
            onBack = { step = 1 },
            onFinish = { u, p -> account = u to p; step = 3 },
            stepNumber = 2,
            totalSteps = 3
        )
        else -> ActivityCodesScreen(
            onBack = { step = 2 },
            onFinish = { reveal, confirm ->
                val s = store ?: return@ActivityCodesScreen
                val (user, pass) = account ?: return@ActivityCodesScreen
                val activity = ctx.findFragmentActivity()
                val newId = ActivityRegistry.create(ctx, s.storeName, s.businessType)
                ActivityVault.setCodes(ctx, newId, reveal, confirm)
                // كلمة السر تُشفّر بعد تأكيد البصمة ثم يبدَّل النشاط
                val finish: () -> Unit = {
                    ActivityRegistry.switchTo(ctx, newId)
                    SetupPrefs.applyStore(ctx, s)
                    PendingAdmin.set(user, pass)
                    ctx.findActivity()?.recreate()
                }
                if (activity != null) {
                    ActivityVault.storePassword(activity, newId, user, pass) { finish() }
                } else finish()
            }
        )
    }
    androidx.activity.compose.BackHandler(enabled = step == 1) { onCancel() }
}

/** الخطوة 3: رمزان مختلفان لحذف النشاط (إظهار الزر، والتأكيد). */
@Composable
fun ActivityCodesScreen(onBack: () -> Unit, onFinish: (reveal: String, confirm: String) -> Unit) {
    var reveal by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    val validFormat = { c: String -> c.length in 4..8 && c.all { it.isDigit() } }
    val revealOk = validFormat(reveal)
    val confirmOk = validFormat(confirm)
    val differ = reveal != confirm
    val canFinish = revealOk && confirmOk && differ

    Scaffold(modifier = Modifier.imePadding(), bottomBar = {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp,
            modifier = Modifier.navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(54.dp)) { Text("رجوع") }
                Button(onClick = { onFinish(reveal, confirm) }, enabled = canFinish,
                    modifier = Modifier.weight(2f).height(54.dp)) { Text("إنشاء النشاط", fontWeight = FontWeight.Bold) }
            }
        }
    }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SetupHeader(step = 3, total = 3, title = "رموز حذف النشاط",
                subtitle = "رمز الإظهار يُفعّل زر الحذف، ورمز التأكيد مطلوب لإتمام الحذف. يجب أن يكون الرمزان مختلفين (4 إلى 8 أرقام).")
            SectionCard(title = "الرموز") {
                OutlinedTextField(
                    value = reveal, onValueChange = { reveal = it.filter(Char::isDigit).take(8) },
                    label = { Text("رمز إظهار زر الحذف") },
                    leadingIcon = { Icon(SmartIcons.Lock, null) },
                    singleLine = true,
                    visualTransformation = if (show) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    isError = reveal.isNotEmpty() && !revealOk,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirm, onValueChange = { confirm = it.filter(Char::isDigit).take(8) },
                    label = { Text("رمز تأكيد الحذف") },
                    leadingIcon = { Icon(SmartIcons.Lock, null) },
                    singleLine = true,
                    visualTransformation = if (show) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    isError = confirm.isNotEmpty() && (!confirmOk || !differ),
                    supportingText = { if (confirm.isNotEmpty() && !differ) Text("يجب أن يختلف عن رمز الإظهار") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { show = !show }) { Text(if (show) "إخفاء الرموز" else "إظهار الرموز") }
            }
        }
    }
}
