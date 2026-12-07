package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.CardDao
import com.example.data.local.dao.DailyStatDao
import com.example.data.local.dao.DeckDao
import com.example.data.local.dao.FolderDao
import com.example.data.local.dao.OptionDao
import com.example.data.local.dao.SavedFilterGroupDao
import com.example.data.local.dao.SessionRecordDao
import com.example.data.local.dao.StationDao
import com.example.data.local.dao.StationFolderDao
import com.example.data.local.dao.TagDao
import com.example.data.local.dao.TrophyDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.entities.CardEntity
import com.example.data.local.entities.CardTagCrossRef
import com.example.data.local.entities.DailyStatEntity
import com.example.data.local.entities.DeckEntity
import com.example.data.local.entities.DeckTagCrossRef
import com.example.data.local.entities.FolderDeckCrossRef
import com.example.data.local.entities.FolderEntity
import com.example.data.local.entities.FolderTagCrossRef
import com.example.data.local.entities.OptionEntity
import com.example.data.local.entities.SavedFilterGroupEntity
import com.example.data.local.entities.SessionRecordEntity
import com.example.data.local.entities.StationAttemptEntity
import com.example.data.local.entities.StationConceptEntity
import com.example.data.local.entities.StationDraftEntity
import com.example.data.local.entities.StationEntity
import com.example.data.local.entities.StationFolderEntity
import com.example.data.local.entities.TagEntity
import com.example.data.local.entities.TrophyEntity
import com.example.data.local.entities.UserProfileEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        DeckEntity::class,
        FolderEntity::class,
        FolderDeckCrossRef::class,
        CardEntity::class,
        OptionEntity::class,
        TagEntity::class,
        CardTagCrossRef::class,
        DeckTagCrossRef::class,
        FolderTagCrossRef::class,
        UserProfileEntity::class,
        DailyStatEntity::class,
        TrophyEntity::class,
        SessionRecordEntity::class,
        StationEntity::class,
        StationConceptEntity::class,
        StationAttemptEntity::class,
        StationDraftEntity::class,
        StationFolderEntity::class,
        SavedFilterGroupEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class QuizForgeDatabase : RoomDatabase() {

    abstract fun deckDao(): DeckDao
    abstract fun folderDao(): FolderDao
    abstract fun cardDao(): CardDao
    abstract fun optionDao(): OptionDao
    abstract fun tagDao(): TagDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun dailyStatDao(): DailyStatDao
    abstract fun trophyDao(): TrophyDao
    abstract fun sessionRecordDao(): SessionRecordDao
    abstract fun stationDao(): StationDao
    abstract fun stationFolderDao(): StationFolderDao
    abstract fun savedFilterGroupDao(): SavedFilterGroupDao

    companion object {
        @Volatile
        private var INSTANCE: QuizForgeDatabase? = null

        @Volatile
        private var INSTANCE_DB_PATH: String? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN explanation TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `osce_stations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `specialty` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `difficulty` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `patientSummary` TEXT NOT NULL,
                        `doorwayScenario` TEXT NOT NULL,
                        `vitalsSummary` TEXT NOT NULL,
                        `examinerSummary` TEXT NOT NULL,
                        `sourcePdfName` TEXT,
                        `isCustom` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `osce_prompts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `stationId` INTEGER NOT NULL,
                        `stage` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `promptText` TEXT NOT NULL,
                        `responseText` TEXT NOT NULL,
                        `isExpected` INTEGER NOT NULL,
                        `isPrimaryOption` INTEGER NOT NULL,
                        `rubricTag` TEXT,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`stationId`) REFERENCES `osce_stations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_osce_prompts_stationId` ON `osce_prompts` (`stationId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `osce_rubric_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `stationId` INTEGER NOT NULL,
                        `domain` TEXT NOT NULL,
                        `criterion` TEXT NOT NULL,
                        `points` INTEGER NOT NULL,
                        `isCriticalSafety` INTEGER NOT NULL,
                        `triggerKey` TEXT,
                        FOREIGN KEY(`stationId`) REFERENCES `osce_stations`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_osce_rubric_items_stationId` ON `osce_rubric_items` (`stationId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `osce_attempts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `stationId` INTEGER NOT NULL,
                        `stationTitle` TEXT NOT NULL,
                        `specialty` TEXT NOT NULL,
                        `scoreEarned` INTEGER NOT NULL,
                        `maxScore` INTEGER NOT NULL,
                        `percentage` INTEGER NOT NULL,
                        `elapsedSeconds` INTEGER NOT NULL,
                        `xpEarned` INTEGER NOT NULL,
                        `missedCriticalCount` INTEGER NOT NULL,
                        `domainBreakdown` TEXT NOT NULL,
                        `completedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN queueState INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN dueTimestamp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN dueStudyDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN intervalDays INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN learningStepIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN isSuspended INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN isLeech INTEGER NOT NULL DEFAULT 0")

                // Losslessly backfill existing reviewed cards into Anki QUEUE_REVIEW state
                db.execSQL(
                    """
                    UPDATE cards
                    SET queueState = 2,
                        dueTimestamp = COALESCE((SELECT MIN(dueDate) FROM options WHERE options.cardId = cards.id), createdAt),
                        dueStudyDay = COALESCE((SELECT MIN(dueDate) FROM options WHERE options.cardId = cards.id), createdAt) / 86400000,
                        intervalDays = MAX(1, CAST(COALESCE((SELECT AVG(stability) FROM options WHERE options.cardId = cards.id AND stability > 0), 1) AS INTEGER)),
                        isLeech = CASE WHEN COALESCE((SELECT SUM(lapses) FROM options WHERE options.cardId = cards.id), 0) >= 8 THEN 1 ELSE 0 END
                    WHERE EXISTS (SELECT 1 FROM options WHERE options.cardId = cards.id AND reps > 0)
                    """.trimIndent()
                )

                db.execSQL("ALTER TABLE daily_stats ADD COLUMN newCardsStudied INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE daily_stats ADD COLUMN reviewsCompleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE daily_stats ADD COLUMN reviewedCorrect INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE daily_stats ADD COLUMN lapsesCount INTEGER NOT NULL DEFAULT 0")

                // Drop removed OSCE tables cleanly without touching any quiz/progress tables
                db.execSQL("DROP TABLE IF EXISTS `osce_prompts`")
                db.execSQL("DROP TABLE IF EXISTS `osce_rubric_items`")
                db.execSQL("DROP TABLE IF EXISTS `osce_attempts`")
                db.execSQL("DROP TABLE IF EXISTS `osce_stations`")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN isFlagged INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stations` (
                        `caseId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `stationType` TEXT NOT NULL,
                        `level` INTEGER NOT NULL,
                        `topicGroup` TEXT NOT NULL,
                        `stem` TEXT NOT NULL,
                        `candidateInstructions` TEXT NOT NULL,
                        `timeLimitMin` INTEGER NOT NULL,
                        `modelAnswer` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `verified` INTEGER NOT NULL,
                        `twistText` TEXT,
                        `twistTimeSec` INTEGER NOT NULL,
                        `guidedHint` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `queueState` INTEGER NOT NULL,
                        `dueTimestamp` INTEGER NOT NULL,
                        `dueStudyDay` INTEGER NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `learningStepIndex` INTEGER NOT NULL,
                        `reps` INTEGER NOT NULL,
                        `lapses` INTEGER NOT NULL,
                        `stability` REAL NOT NULL,
                        `difficulty` REAL NOT NULL,
                        `lastReview` INTEGER,
                        PRIMARY KEY(`caseId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `station_concepts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `caseId` TEXT NOT NULL,
                        `conceptId` TEXT NOT NULL,
                        `seq` INTEGER NOT NULL,
                        `section` TEXT NOT NULL,
                        `concept` TEXT NOT NULL,
                        `synonyms` TEXT NOT NULL,
                        `critical` INTEGER NOT NULL,
                        `negationProne` INTEGER NOT NULL,
                        `value` TEXT NOT NULL,
                        `whyItMatters` TEXT NOT NULL,
                        `commonMistake` TEXT NOT NULL,
                        `alternatives` TEXT NOT NULL,
                        `linkedNodeId` TEXT NOT NULL,
                        FOREIGN KEY(`caseId`) REFERENCES `stations`(`caseId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_station_concepts_caseId` ON `station_concepts` (`caseId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_station_concepts_caseId_conceptId` ON `station_concepts` (`caseId`, `conceptId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `station_attempts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `caseId` TEXT NOT NULL,
                        `stationTitle` TEXT NOT NULL,
                        `stationType` TEXT NOT NULL,
                        `topicGroup` TEXT NOT NULL,
                        `contentLevel` INTEGER NOT NULL,
                        `supportMode` TEXT NOT NULL,
                        `confirmedScorePercent` INTEGER NOT NULL,
                        `band` TEXT NOT NULL,
                        `criticalMissedCount` INTEGER NOT NULL,
                        `cappedByCritical` INTEGER NOT NULL,
                        `rating` TEXT NOT NULL,
                        `sectionScoresJson` TEXT NOT NULL,
                        `confirmedFoundIdsJson` TEXT NOT NULL,
                        `confirmedMissedIdsJson` TEXT NOT NULL,
                        `confirmedUnsureIdsJson` TEXT NOT NULL,
                        `userAnswerSectionsJson` TEXT NOT NULL,
                        `createdMissCardIdsJson` TEXT NOT NULL,
                        `elapsedSeconds` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`caseId`) REFERENCES `stations`(`caseId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_station_attempts_caseId` ON `station_attempts` (`caseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_station_attempts_completedAt` ON `station_attempts` (`completedAt`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `station_drafts` (
                        `caseId` TEXT NOT NULL,
                        `supportMode` TEXT NOT NULL,
                        `stage` TEXT NOT NULL,
                        `sectionAnswersJson` TEXT NOT NULL,
                        `remainingSeconds` INTEGER NOT NULL,
                        `twistTriggered` INTEGER NOT NULL,
                        `lockedByTimeout` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`caseId`),
                        FOREIGN KEY(`caseId`) REFERENCES `stations`(`caseId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders ADD COLUMN parentId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE folders ADD COLUMN inheritParentColor INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE folders ADD COLUMN isPaused INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE folders ADD COLUMN resumeOnEpochDay INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE folders ADD COLUMN examDateEpochDay INTEGER DEFAULT NULL")

                db.execSQL("ALTER TABLE decks ADD COLUMN isPaused INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE decks ADD COLUMN resumeOnEpochDay INTEGER DEFAULT NULL")

                db.execSQL("ALTER TABLE cards ADD COLUMN recentOutcomes TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE stations ADD COLUMN folderId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE stations ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stations ADD COLUMN isPaused INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stations ADD COLUMN resumeOnEpochDay INTEGER DEFAULT NULL")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `station_folders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `parentId` INTEGER DEFAULT NULL,
                        `inheritParentColor` INTEGER NOT NULL DEFAULT 1,
                        `isPaused` INTEGER NOT NULL DEFAULT 0,
                        `resumeOnEpochDay` INTEGER DEFAULT NULL,
                        `examDateEpochDay` INTEGER DEFAULT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_filter_groups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `scope` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `folderId` INTEGER DEFAULT NULL,
                        `typeFilters` TEXT NOT NULL DEFAULT '',
                        `levelFilters` TEXT NOT NULL DEFAULT '',
                        `tagFilters` TEXT NOT NULL DEFAULT '',
                        `matchAllTags` INTEGER NOT NULL DEFAULT 0,
                        `dueOnly` INTEGER NOT NULL DEFAULT 0,
                        `verifiedOnly` INTEGER NOT NULL DEFAULT 0,
                        `query` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): QuizForgeDatabase {
            val appCtx = context.applicationContext
            val dbPath = appCtx.getDatabasePath("quizforge.db").absolutePath
            val existing = INSTANCE
            if (existing != null && INSTANCE_DB_PATH == dbPath) {
                return existing
            }
            return synchronized(this) {
                val doubleCheck = INSTANCE
                if (doubleCheck != null && INSTANCE_DB_PATH == dbPath) {
                    return@synchronized doubleCheck
                }
                DatabaseSnapshotHelper.createPreMigrationSnapshotIfNeeded(
                    context = appCtx,
                    dbName = "quizforge.db",
                    targetVersion = 7
                )
                lateinit var builtDb: QuizForgeDatabase
                builtDb = Room.databaseBuilder(
                    appCtx,
                    QuizForgeDatabase::class.java,
                    "quizforge.db"
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                DatabaseSeeder.seedInitialData(builtDb)
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                DatabaseSeeder.ensureSeedDefaults(builtDb)
                            }
                        }
                    }).build()
                INSTANCE = builtDb
                INSTANCE_DB_PATH = dbPath
                builtDb
            }
        }
    }
}
