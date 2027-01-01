package com.smartstore.app

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartstore.app.ui.ActivationGate
import com.smartstore.app.ui.MainViewModel
import com.smartstore.app.ui.SmartStoreApp
import com.smartstore.app.ui.setup.SetupGate

class MainActivity : FragmentActivity() {
    override fun attachBaseContext(newBase: Context) {
        com.smartstore.app.data.ActivityRegistry.init(newBase)
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // تحميل بيانات المتجر والعملة في الذاكرة قبل رسم الواجهة (تستعملها الفواتير والأسعار)
        com.smartstore.app.ui.StoreProfilePrefs.load(this)
        enableEdgeToEdge()

        setContent {
            val vm: MainViewModel = viewModel()
            // قفل الواجهة بعد انتهاء التجربة دون حذف أي بيانات
            ActivationGate {
                // شاشة إعداد المتجر تظهر عند أول تشغيل فقط
                SetupGate(onCreateAdmin = { u, p -> vm.completeFirstSetup(u, p) }) {
                    SmartStoreApp(vm = vm)
                }
            }
        }
    }
}
