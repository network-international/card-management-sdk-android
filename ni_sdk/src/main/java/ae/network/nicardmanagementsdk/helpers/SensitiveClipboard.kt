package ae.network.nicardmanagementsdk.helpers

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import androidx.annotation.VisibleForTesting
import java.util.UUID

/**
 * Copies card data to the clipboard flagged as sensitive, so the system and keyboards
 * do not preview it, and clears it again after [CLEAR_DELAY_MS]. Each clip carries a random
 * tag, so a replaced clip is recognised from its description without reading its content.
 * Must be called on the main thread.
 */
internal object SensitiveClipboard {

    const val CLEAR_DELAY_MS = 60_000L

    // Value of ClipDescription.EXTRA_IS_SENSITIVE, which is only exposed from API 33.
    private const val EXTRA_IS_SENSITIVE_COMPAT = "android.content.extra.IS_SENSITIVE"

    private const val EXTRA_CLIP_TAG = "ae.network.nicardmanagementsdk.extra.CLIP_TAG"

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
        val tag = UUID.randomUUID().toString()
        // Clip extras need API 24; the label carries the tag on API 23.
        val label = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) "" else tag
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            clip.description.extras = PersistableBundle().apply {
                putString(EXTRA_CLIP_TAG, tag)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                } else {
                    putBoolean(EXTRA_IS_SENSITIVE_COMPAT, true)
                }
            }
        }
        clipboardManager.setPrimaryClip(clip)
        scheduleClear(clearingClipboardManager, tag)
    }

    private fun scheduleClear(clipboardManager: ClipboardManager, copiedTag: String) {
        pendingClear?.let { handler.removeCallbacks(it) }
        val clear = Runnable {
            pendingClear = null
            // Only the description is read: reading the content could access another app's data
            // and show a paste notice. Since API 29 it is null while the app is in the
            // background; the clipboard is cleared anyway rather than leaving card data behind.
            val description = clipboardManager.primaryClipDescription
            if (shouldClear(description != null, description?.let(::tagOf), copiedTag)) {
                clear(clipboardManager)
            }
        }
        pendingClear = clear
        handler.postDelayed(clear, CLEAR_DELAY_MS)
    }

    private fun tagOf(description: ClipDescription): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            description.extras?.getString(EXTRA_CLIP_TAG)
        } else {
            description.label?.toString()
        }

    private fun clear(clipboardManager: ClipboardManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboardManager.clearPrimaryClip()
        } else {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }

    @VisibleForTesting
    internal fun shouldClear(isDescriptionReadable: Boolean, currentTag: String?, copiedTag: String): Boolean =
        !isDescriptionReadable || currentTag == copiedTag
}
