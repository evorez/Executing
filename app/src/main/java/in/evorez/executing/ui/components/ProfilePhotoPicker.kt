package `in`.evorez.executing.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import `in`.evorez.executing.platform.security.AppLockManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun rememberPhotoPicker(onSaved: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latestOnSaved by rememberUpdatedState(onSaved)
    val scope = rememberCoroutineScope()

    fun handle(uri: Uri?) {
        AppLockManager.clearSuppressRelock()
        if (uri == null) return
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                AvatarImageHelper.saveDownsampledAvatarDetailed(context.applicationContext, uri)
            }
            when (result) {
                is AvatarSaveResult.Success -> latestOnSaved(result.path)
                is AvatarSaveResult.Failure -> {
                    Toast.makeText(context, result.reason, Toast.LENGTH_LONG).show()
                }
            }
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
        } catch (_: Exception) {
            try {
                getContent.launch("image/*")
            } catch (e2: Exception) {
                AppLockManager.clearSuppressRelock()
                Toast.makeText(
                    context,
                    "Unable to open photo picker (${e2.javaClass.simpleName}).",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
