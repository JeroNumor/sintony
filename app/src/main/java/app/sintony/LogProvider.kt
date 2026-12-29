package app.sintony

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

/**
 * Permite leer el registro por cable. El manifiesto exige el permiso DUMP, que tiene adb y no
 * pueden obtener las apps normales:
 *
 *     adb shell content read --uri content://app.sintony.log/log.txt
 */
class LogProvider : ContentProvider() {
    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r" || uri.path != "/log.txt") throw FileNotFoundException()
        val app = requireNotNull(context).applicationContext
        EventLog.start(app)
        val copy = File.createTempFile("log", ".txt", app.cacheDir)
        try {
            EventLog.export(copy).get()
            return ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY)
        } finally {
            // Una vez abierto, se puede seguir leyendo.
            copy.delete()
        }
    }

    override fun getType(uri: Uri) = "text/plain"

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?,
    ) = 0
}
