package com.zavedahmad.yaHabit.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v6 -> v7: routines gain first-class steps.
 *
 * Creates [com.zavedahmad.yaHabit.database.entities.RoutineStepEntity] and
 * [com.zavedahmad.yaHabit.database.entities.RoutineStepCompletionEntity], then seeds one step per
 * existing habit-linked RoutineItem, copying the habit's name/description once (no live link).
 *
 * Past routine history is not attributable to steps, so no step completions are backfilled;
 * habit completions are untouched. The legacy RoutineItem table is intentionally left in place so
 * the current routine screens keep working until the step UI lands.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `RoutineStep` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`routineId` INTEGER NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, " +
                "`position` INTEGER NOT NULL, FOREIGN KEY(`routineId`) REFERENCES `RoutineTable`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_RoutineStep_routineId` ON `RoutineStep` (`routineId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `RoutineStepCompletion` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`stepId` INTEGER NOT NULL, `completionDate` INTEGER NOT NULL, `isDone` INTEGER NOT NULL, " +
                "`isSkip` INTEGER NOT NULL, FOREIGN KEY(`stepId`) REFERENCES `RoutineStep`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_RoutineStepCompletion_stepId_completionDate` " +
                "ON `RoutineStepCompletion` (`stepId`, `completionDate`)"
        )

        db.execSQL(
            "INSERT INTO `RoutineStep` (`routineId`, `name`, `description`, `position`) " +
                "SELECT `ri`.`routineId`, `h`.`name`, `h`.`description`, `ri`.`index` " +
                "FROM `RoutineItem` AS `ri` JOIN `HabitTable` AS `h` ON `h`.`id` = `ri`.`habitId`"
        )
    }
}

/**
 * v7 -> v8:
 * 1. Deduplicate any duplicate (habitId, completionDate) rows in `habitCompletion`, preserving
 *    real entries (repetitions > 0, skip, or note) over placeholders, then enforce uniqueness.
 * 2. Add `dayPart` to `HabitTable` (default 'ANYTIME') for Morning/Afternoon/Evening/Anytime grouping.
 * 3. Add `source` and `updatedAt` to `habitCompletion`.
 * 4. Drop the legacy `RoutineItem` table (replaced by `RoutineStep` in v7).
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Deduplicate (habitId, completionDate) before creating the unique index.
        db.execSQL(
            """
            DELETE FROM `habitCompletion`
            WHERE EXISTS (
                SELECT 1 FROM `habitCompletion` AS `other`
                WHERE `other`.`habitId` = `habitCompletion`.`habitId`
                  AND `other`.`completionDate` = `habitCompletion`.`completionDate`
                  AND (
                      (CASE WHEN `other`.`repetitionsOnThisDay` > 0 OR `other`.`skip` = 1 OR `other`.`note` IS NOT NULL THEN 1 ELSE 0 END)
                      > (CASE WHEN `habitCompletion`.`repetitionsOnThisDay` > 0 OR `habitCompletion`.`skip` = 1 OR `habitCompletion`.`note` IS NOT NULL THEN 1 ELSE 0 END)
                      OR (
                          (CASE WHEN `other`.`repetitionsOnThisDay` > 0 OR `other`.`skip` = 1 OR `other`.`note` IS NOT NULL THEN 1 ELSE 0 END)
                          = (CASE WHEN `habitCompletion`.`repetitionsOnThisDay` > 0 OR `habitCompletion`.`skip` = 1 OR `habitCompletion`.`note` IS NOT NULL THEN 1 ELSE 0 END)
                          AND (
                              `other`.`repetitionsOnThisDay` > `habitCompletion`.`repetitionsOnThisDay`
                              OR (`other`.`repetitionsOnThisDay` = `habitCompletion`.`repetitionsOnThisDay` AND `other`.`id` > `habitCompletion`.`id`)
                          )
                      )
                  )
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_habitCompletion_habitId_completionDate` " +
                "ON `habitCompletion` (`habitId`, `completionDate`)"
        )
        db.execSQL("ALTER TABLE `HabitTable` ADD COLUMN `dayPart` TEXT NOT NULL DEFAULT 'ANYTIME'")
        db.execSQL("ALTER TABLE `habitCompletion` ADD COLUMN `source` TEXT NOT NULL DEFAULT 'manual'")
        db.execSQL("ALTER TABLE `habitCompletion` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("DROP TABLE IF EXISTS `RoutineItem`")
    }
}
