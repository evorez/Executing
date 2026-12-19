package `in`.evorez.executing

import `in`.evorez.executing.ui.components.AvatarImageHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class AvatarImageHelperTest {

    @Test
    fun computeInSampleSize_scalesDownLargeImagesSafely() {
        assertEquals(1, AvatarImageHelper.computeInSampleSize(384, 384))
        assertEquals(1, AvatarImageHelper.computeInSampleSize(700, 700))
        assertEquals(8, AvatarImageHelper.computeInSampleSize(4000, 3000))
        assertEquals(16, AvatarImageHelper.computeInSampleSize(12000, 9000))
        assertEquals(1, AvatarImageHelper.computeInSampleSize(0, 0))
    }

    @Test
    fun copyBoundedToOutput_copiesValidStreamAndRejectsOversizedStream() {
        val valid = ByteArray(1024) { 42 }
        val out = ByteArrayOutputStream()
        val count = AvatarImageHelper.copyBoundedToOutput(ByteArrayInputStream(valid), out, maxBytes = 2048)
        assertEquals(1024L, count)
        assertEquals(1024, out.size())

        val oversized = ByteArray(4096) { 7 }
        var threw = false
        try {
            AvatarImageHelper.copyBoundedToOutput(ByteArrayInputStream(oversized), ByteArrayOutputStream(), maxBytes = 2048)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected oversized stream to be rejected safely", threw)
    }

    @Test
    fun decodeSampledAvatarBitmap_returnsNullGracefullyForEmptyPath() {
        assertEquals(null, AvatarImageHelper.decodeSampledAvatarBitmap(""))
        assertEquals(null, AvatarImageHelper.decodeSampledAvatarBitmap("/non/existent/avatar.jpg"))
    }
}
