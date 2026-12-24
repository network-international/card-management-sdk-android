package ae.network.nicardmanagementsdk.helpers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveClipboardTest {

    private val copiedTag = "copied-tag"

    @Test
    fun clearsWhenClipStillHasCopiedTag() {
        assertTrue(SensitiveClipboard.shouldClear(true, copiedTag, copiedTag))
    }

    @Test
    fun clearsWhenDescriptionCannotBeRead() {
        assertTrue(SensitiveClipboard.shouldClear(false, null, copiedTag))
    }

    @Test
    fun keepsClipWithAnotherTag() {
        assertFalse(SensitiveClipboard.shouldClear(true, "other-tag", copiedTag))
    }

    @Test
    fun keepsClipWithoutTag() {
        assertFalse(SensitiveClipboard.shouldClear(true, null, copiedTag))
    }
}
