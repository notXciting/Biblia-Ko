package com.example.biblia.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.example.biblia.domain.backup.BackupFile
import com.example.biblia.domain.backup.BackupFiles
import java.io.IOException

/** The folder the user picked, through Android's document system (no permissions). Call on IO. */
class SafBackupFolder(context: Context, private val tree: Uri) : BackupFiles {

    private val resolver = context.contentResolver
    private val rootId: String = DocumentsContract.getTreeDocumentId(tree)
    private val root: Uri = DocumentsContract.buildDocumentUriUsingTree(tree, rootId)

    /** False when access was revoked, or the folder was deleted, moved or is on a removed SD card. */
    fun isUsable(): Boolean = runCatching {
        resolver.persistedUriPermissions.any { it.uri == tree && it.isReadPermission && it.isWritePermission } &&
            resolver.query(root, arrayOf(Document.COLUMN_MIME_TYPE), null, null, null)?.use {
                it.moveToFirst() && it.getString(0) == Document.MIME_TYPE_DIR
            } == true
    }.getOrDefault(false)

    /** "Documents/BibliaKo" for phone storage, else the folder's own name. */
    fun displayName(): String {
        if (tree.authority == "com.android.externalstorage.documents") {
            rootId.substringAfter(':', "").takeIf { it.isNotEmpty() }?.let { return it }
        }
        return runCatching {
            resolver.query(root, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull() ?: rootId
    }

    override fun list(): List<BackupFile> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
        val cursor = resolver.query(children, columns, null, null, null) ?: throw IOException("Cannot list $tree")
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val id = it.getString(0) ?: continue
                    val uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)
                    add(BackupFile(uri.toString(), it.getString(1).orEmpty()))
                }
            }
        }
    }

    override fun create(name: String): BackupFile {
        val uri = DocumentsContract.createDocument(resolver, root, "application/json", name)
            ?: throw IOException("Cannot create $name")
        return BackupFile(uri.toString(), name)
    }

    override fun write(id: String, text: String) {
        val out = resolver.openOutputStream(Uri.parse(id), "wt") ?: throw IOException("Cannot write $id")
        out.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
    }

    override fun read(id: String): String {
        val input = resolver.openInputStream(Uri.parse(id)) ?: throw IOException("Cannot read $id")
        return input.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    override fun delete(id: String) {
        if (!DocumentsContract.deleteDocument(resolver, Uri.parse(id))) throw IOException("Cannot delete $id")
    }
}
