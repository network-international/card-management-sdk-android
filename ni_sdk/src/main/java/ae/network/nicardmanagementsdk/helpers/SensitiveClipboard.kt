package ae.network.nicardmanagementsdk.helpers

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import androidx.annotation.VisibleForTesting

/**
 * Copies card data to the clipboard flagged as sensitive, so the system and keyboards
 * do not preview it, and clears it again after [CLEAR_DELAY_MS] if it was not replaced.
 * Must be called on the main thread.
 */
internal object SensitiveClipboard {

    const val CLEAR_DELAY_MS = 60_000L

    // Value of ClipDescription.EXTRA_IS_SENSITIVE, which is only exposed from API 33.
    private const val EXTRA_IS_SENSITIVE_COMPAT = "android.content.extra.IS_SENSITIVE"

    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private var pendingClear: Runnable? = null

    /**
     * [clearingClipboardManager] is retained until the clip is cleared, so it must not be
     * bound to an Activity context.
     */
    fun copy(
        clipboardManager: ClipboardManager,
        text: String,
        clearingClipboardManager: ClipboardManager = clipboardManager,
    ) {
        val clip = ClipData.newPlainText("", text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            clip.description.extras = PersistableBundle().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                } else {
                    putBoolean(EXTRA_IS_SENSITIVE_COMPAT, true)
                }
            }
        }
        clipboardManager.setPrimaryClip(clip)
        scheduleClear(clearingClipboardManager, text)
    }

    private fun scheduleClear(clipboardManager: ClipboardManager, copiedText: String) {
        pendingClear?.let { handler.removeCallbacks(it) }
        val clear = Runnable {
            pendingClear = null
            // Since API 29 the clip cannot be read from the background; it is cleared anyway
            // rather than leaving card data behind.
            val current = clipboardManager.primaryClip
            val currentText = current?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text
            if (shouldClear(current != null, currentText, copiedText)) {
                clear(clipboardManager)
            }
        }
        pendingClear = clear
        handler.postDelayed(clear, CLEAR_DELAY_MS)
    }

    private fun clear(clipboardManager: ClipboardManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboardManager.clearPrimaryClip()
        } else {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }

    @VisibleForTesting
    internal fun shouldClear(isClipReadable: Boolean, currentText: CharSequence?, copiedText: String): Boolean =
        !isClipReadable || currentText?.toString() == copiedText
}
