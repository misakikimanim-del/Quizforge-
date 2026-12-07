package com.example.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

object DatabaseSnapshotHelper {

    private const val SNAPSHOT_DIR_NAME = "migration_snapshots"
    private const val MAX_SNAPSHOTS = 3

    /**
     * Checks the current SQLite user_version of [dbName]. If a pre-existing database from an
     * earlier schema version (1 until [targetVersion]) exists on disk, copies a safety snapshot
     * before Room runs migrations. Never throws so database opening stays resilient.
     */
    fun createPreMigrationSnapshotIfNeeded(
        context: Context,
        dbName: String = "quizforge.db",
        targetVersion: Int
    ): File? {
        return try {
            val appCtx = context.applicationContext
            val dbFile = appCtx.getDatabasePath(dbName)
            if (!dbFile.exists() || dbFile.length() == 0L) {
                return null
            }
            val currentVersion = readDatabaseUserVersion(dbFile)
            if (currentVersion <= 0 || currentVersion >= targetVersion) {
                return null
            }
            val snapshotsDir = File(appCtx.filesDir, SNAPSHOT_DIR_NAME)
            createSnapshotFile(
                dbFile = dbFile,
                snapshotsDir = snapshotsDir,
                fromVersion = currentVersion,
                context = appCtx
            )
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "DatabaseSnapshotHelper", t)
            null
        }
    }

    fun createSnapshotFile(
        dbFile: File,
        snapshotsDir: File,
        fromVersion: Int,
        context: Context? = null
    ): File? {
        return try {
            if (!dbFile.exists()) return null
            if (!snapshotsDir.exists()) {
                snapshotsDir.mkdirs()
            }
            val timestamp = System.currentTimeMillis()
            val destFile = File(snapshotsDir, "quizforge_v${fromVersion}_${timestamp}.db")
            dbFile.copyTo(destFile, overwrite = true)

            val walFile = File("${dbFile.absolutePath}-wal")
            if (walFile.exists() && walFile.length() > 0L) {
                walFile.copyTo(File("${destFile.absolutePath}-wal"), overwrite = true)
            }
            val shmFile = File("${dbFile.absolutePath}-shm")
            if (shmFile.exists() && shmFile.length() > 0L) {
                shmFile.copyTo(File("${destFile.absolutePath}-shm"), overwrite = true)
            }

            pruneOldSnapshots(snapshotsDir)
            destFile
        } catch (t: Throwable) {
            ErrorLogStore.record(context, "DatabaseSnapshotHelper.createSnapshotFile", t)
            null
        }
    }

    fun listSnapshots(context: Context): List<File> {
        val dir = File(context.applicationContext.filesDir, SNAPSHOT_DIR_NAME)
        if (!dir.exists()) return emptyList()
        return dir.listFiles { file ->
            file.isFile && file.name.endsWith(".db")
        }?.sortedByDescending { it.lastModified() }.orEmpty()
    }

    private fun readDatabaseUserVersion(dbFile: File): Int {
        var db: SQLiteDatabase? = null
        return try {
            db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            db.version
        } catch (_: Throwable) {
            -1
        } finally {
            try {
                db?.close()
            } catch (_: Throwable) {
            }
        }
    }

    private fun pruneOldSnapshots(snapshotsDir: File) {
        val dbFiles = snapshotsDir.listFiles { file ->
            file.isFile && file.name.endsWith(".db")
        }?.sortedByDescending { it.lastModified() }.orEmpty()

        if (dbFiles.size <= MAX_SNAPSHOTS) return
        dbFiles.drop(MAX_SNAPSHOTS).forEach { oldDb ->
            oldDb.delete()
            File("${oldDb.absolutePath}-wal").delete()
            File("${oldDb.absolutePath}-shm").delete()
        }
    }
}
