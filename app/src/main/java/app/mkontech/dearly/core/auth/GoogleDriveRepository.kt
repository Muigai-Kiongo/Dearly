package app.mkontech.dearly.core.auth

import android.content.Context
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.FileContent
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoogleDriveRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val googleAuthManager: GoogleAuthManager
) {

    private suspend fun getDriveClient(): Drive? = withContext(Dispatchers.IO) {
        val account = googleAuthManager.getSignedInAccount() ?: return@withContext null
        val accountName = account.email ?: return@withContext null

        val credential = GoogleAccountCredential.usingOAuth2(
            context, Collections.singleton(DriveScopes.DRIVE_FILE)
        ).apply {
            selectedAccountName = accountName
        }

        Drive.Builder(
            com.google.api.client.http.javanet.NetHttpTransport(),
            com.google.api.client.json.gson.GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("Dearly").build()
    }

    suspend fun getOrCreateAppFolder(folderName: String = "MKON Invoices"): String? = withContext(Dispatchers.IO) {
        val client = getDriveClient() ?: return@withContext null
        
        try {
            val query = "name = '$folderName' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
            val result = client.files().list().setQ(query).execute()
            val existingFolder = result.files.firstOrNull()

            if (existingFolder != null) {
                return@withContext existingFolder.id
            }

            val folderMetadata = File().apply {
                name = folderName
                mimeType = "application/vnd.google-apps.folder"
            }
            val newFolder = client.files().create(folderMetadata).setFields("id").execute()
            newFolder.id
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun uploadInvoice(pdfFile: java.io.File, folderId: String): String? = withContext(Dispatchers.IO) {
        val client = getDriveClient() ?: return@withContext null

        try {
            val fileMetadata = File().apply {
                name = pdfFile.name
                parents = listOf(folderId)
            }
            val mediaContent = FileContent("application/pdf", pdfFile)
            
            val uploadedFile = client.files().create(fileMetadata, mediaContent)
                .setFields("id, webViewLink")
                .execute()
            
            uploadedFile.webViewLink
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
