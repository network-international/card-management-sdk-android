package ae.network.nicardmanagementsdk.helpers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveClipboardTest {

    private val copiedText = "Card number: test-card-number"

    @Test
    fun clearsWhenClipStillHoldsCopiedText() {
        assertTrue(SensitiveClipboard.shouldClear(true, copiedText, copiedText))
    }

    @Test
    fun clearsWhenClipCannotBeRead() {
        assertTrue(SensitiveClipboard.shouldClear(false, null, copiedText))
    }

    @Test
    fun keepsClipReplacedByOtherText() {
        assertFalse(SensitiveClipboard.shouldClear(true, "something else", copiedText))
    }

    @Test
    fun keepsClipReplacedByNonTextContent() {
        assertFalse(SensitiveClipboard.shouldClear(true, null, copiedText))
    }
}
