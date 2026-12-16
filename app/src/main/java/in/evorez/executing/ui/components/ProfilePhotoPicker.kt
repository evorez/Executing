package `in`.evorez.executing.ui.components

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import `in`.evorez.executing.platform.security.AppLockManager
import java.io.File

@Composable
fun rememberPhotoPicker(onSaved: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latestOnSaved by rememberUpdatedState(onSaved)

    fun handle(uri: Uri?) {
        if (uri == null) return
        try {
            val savedPath = copyToApp(context, uri)
            latestOnSaved(savedPath)
        } catch (e: Exception) {
            Log.e("PhotoPicker", "Copy failed", e)
            Toast.makeText(context, "Save failed: ${e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
        }
    }

    val openDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { handle(it) }

    val getContent = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { handle(it) }

    return {
        AppLockManager.suppressNextRelockForSystemActivity()
        try {
            openDoc.launch(arrayOf("image/*"))
        } catch (e: Exception) {
            Log.e("PhotoPicker", "OpenDocument failed", e)
            try {
                getContent.launch("image/*")
            } catch (e2: Exception) {
                Log.e("PhotoPicker", "GetContent failed", e2)
                Toast.makeText(context, "Picker: ${e2.javaClass.simpleName}: ${e2.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}

private fun copyToApp(context: Context, uri: Uri): String {
    val file = File(context.filesDir, "profile_${System.currentTimeMillis()}.jpg")
    val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open image")
    input.use { src -> file.outputStream().use { src.copyTo(it) } }
    context.filesDir.listFiles()?.filter {
        (it.name.startsWith("profile_") || it.name.startsWith("profile_avatar_")) &&
            it.absolutePath != file.absolutePath
    }?.forEach { runCatching { it.delete() } }
    return file.absolutePath
}
