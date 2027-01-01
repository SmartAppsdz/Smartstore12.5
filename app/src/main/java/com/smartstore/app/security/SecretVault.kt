package com.smartstore.app.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64

/**
 * تشفير قابل للفك لكلمات السر، بمفتاح في Android Keystore لا يغادر الجهاز.
 * المفتاح يتطلب البصمة لكل عملية (CryptoObject)، فلا يمكن فك أي كلمة سر دون تأكيد بيومتري.
 *
 * التخزين: Base64(iv) + ":" + Base64(ciphertext). لا تُخزَّن كلمة السر الأصلية أبداً.
 */
object SecretVault {
    private const val ALIAS = "smartstore_vault_v1"
    private const val TRANSFORM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val builder = KeyGenParameterSpec.Builder(
            ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
        if (Build.VERSION.SDK_INT >= 30) {
            // مصادقة بيومترية لكل عملية، بلا مهلة زمنية
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }
        gen.init(builder.build())
        return gen.generateKey()
    }

    /** يرجع null إذا تعذّر إنشاء الشفرة (مثلاً لا توجد بصمة مسجّلة على الجهاز). */
    fun newEncryptCipher(): Cipher? = try {
        Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key()) }
    } catch (e: Exception) { null }

    fun newDecryptCipher(stored: String): Cipher? = try {
        val iv = Base64.decode(stored.substringBefore(':'), Base64.NO_WRAP)
        Cipher.getInstance(TRANSFORM).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(GCM_TAG_BITS, iv))
        }
    } catch (e: Exception) { null }

    /** تشفير كلمة السر بعد تأكيد البصمة. */
    fun encrypt(cipher: Cipher, plain: String): String {
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ct, Base64.NO_WRAP)
    }

    /** فك كلمة السر بعد تأكيد البصمة. */
    fun decrypt(cipher: Cipher, stored: String): String {
        val ct = Base64.decode(stored.substringAfter(':'), Base64.NO_WRAP)
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    /**
     * يطلب البصمة ثم ينفّذ العملية داخل الـ CryptoObject.
     * onSuccess يستقبل الشفرة المُفعَّلة، onError رسالة للمستخدم.
     */
    fun authenticate(
        activity: FragmentActivity,
        cipher: Cipher,
        title: String,
        onSuccess: (Cipher) -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                result.cryptoObject?.cipher?.let(onSuccess) ?: onError("تعذّر التحقق")
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle("أكّد بصمتك للمتابعة")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("إلغاء")
            .build()
        prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
    }

    enum class BioStatus { AVAILABLE, NONE_ENROLLED, NO_HARDWARE, UNAVAILABLE }

    /** حالة دعم البصمة على الجهاز الحالي. */
    fun biometricStatus(context: Context): BioStatus {
        val mgr = androidx.biometric.BiometricManager.from(context)
        return when (mgr.canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS -> BioStatus.AVAILABLE
            androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BioStatus.NONE_ENROLLED
            androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            androidx.biometric.BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BioStatus.NO_HARDWARE
            else -> BioStatus.UNAVAILABLE
        }
    }
}

