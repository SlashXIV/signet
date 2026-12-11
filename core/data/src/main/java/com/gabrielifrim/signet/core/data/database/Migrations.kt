package com.gabrielifrim.signet.core.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration v1 -> v2 (J3) :
 * - enrichit `recent_document` sans perte de données (accès URI persistant,
 *   recadrage pair/impair et manuel, couverture seule en double page, contraste/gamma) ;
 * - crée la table `open_tab` pour les onglets multi-documents persistés.
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN is_uri_persistable INTEGER NOT NULL DEFAULT 1",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN crop_mode TEXT NOT NULL DEFAULT 'NONE'",
        )
        db.execSQL(
            "UPDATE recent_document SET crop_mode = 'AUTO_UNIFORM' WHERE auto_crop_enabled = 1",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN manual_crop_left REAL NOT NULL DEFAULT 0.0",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN manual_crop_top REAL NOT NULL DEFAULT 0.0",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN manual_crop_right REAL NOT NULL DEFAULT 0.0",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN manual_crop_bottom REAL NOT NULL DEFAULT 0.0",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN cover_page_alone INTEGER NOT NULL DEFAULT 1",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN contrast_gain REAL NOT NULL DEFAULT 1.0",
        )
        db.execSQL(
            "ALTER TABLE recent_document ADD COLUMN gamma_value REAL NOT NULL DEFAULT 1.0",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `open_tab` (
                `document_key` TEXT NOT NULL,
                `display_name` TEXT NOT NULL,
                `uri_string` TEXT NOT NULL,
                `sort_order` INTEGER NOT NULL,
                `is_active` INTEGER NOT NULL,
                `opened_at_epoch_ms` INTEGER NOT NULL,
                PRIMARY KEY(`document_key`)
            )
            """.trimIndent(),
        )
    }
}
