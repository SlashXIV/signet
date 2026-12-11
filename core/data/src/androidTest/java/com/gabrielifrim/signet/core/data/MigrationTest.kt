package com.gabrielifrim.signet.core.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gabrielifrim.signet.core.data.database.MIGRATION_1_2
import com.gabrielifrim.signet.core.data.database.SignetDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Rejoue une base v1 AUTHENTIQUE issue du schéma JSON exporté dans `core/data/schemas/1.json`,
 * puis exécute [MIGRATION_1_2] et vérifie que récents, favoris, signets et positions survivent
 * intégralement et que la table `open_tab` est prête.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val databaseName = "signet-migration-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SignetDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun le_schema_v1_stocke_recents_favoris_et_signets() {
        helper.createDatabase(databaseName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO recent_document (
                    document_key, display_name, uri_string, page_index, page_count,
                    zoom_scale, normalized_offset_x, normalized_offset_y,
                    page_theme, scroll_mode, auto_crop_enabled, horizontal_lock_enabled,
                    is_favorite, last_opened_epoch_ms
                ) VALUES (
                    'sha256-doc-1', 'Manuel.pdf', 'content://test/manuel.pdf', 141, 380,
                    1.4, 0.0, 0.25,
                    'ORIGINAL', 'CONTINUOUS_VERTICAL', 1, 1,
                    1, 1765400000000
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO bookmark (document_key, page_index, label, created_at_epoch_ms)
                VALUES ('sha256-doc-1', 141, 'Rendu pyramidal 512 px', 1765400001000)
                """.trimIndent(),
            )
        }
    }

    @Test
    fun la_migration_1_2_conserve_recents_favoris_signets_et_ajoute_open_tab() {
        helper.createDatabase(databaseName, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO recent_document (
                    document_key, display_name, uri_string, page_index, page_count,
                    zoom_scale, normalized_offset_x, normalized_offset_y,
                    page_theme, scroll_mode, auto_crop_enabled, horizontal_lock_enabled,
                    is_favorite, last_opened_epoch_ms
                ) VALUES (
                    'sha256-doc-1', 'Manuel.pdf', 'content://test/manuel.pdf', 141, 380,
                    1.4, 0.12, 0.25,
                    'ORIGINAL', 'CONTINUOUS_VERTICAL', 1, 1,
                    1, 1765400000000
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO bookmark (document_key, page_index, label, created_at_epoch_ms)
                VALUES ('sha256-doc-1', 141, 'Rendu pyramidal 512 px', 1765400001000)
                """.trimIndent(),
            )
        }

        val migrated = helper.runMigrationsAndValidate(databaseName, 2, true, MIGRATION_1_2)

        migrated.query(
            """
            SELECT display_name, page_index, zoom_scale, normalized_offset_x, normalized_offset_y,
                   page_theme, scroll_mode, is_favorite, is_uri_persistable, crop_mode,
                   cover_page_alone, contrast_gain, gamma_value
            FROM recent_document WHERE document_key = 'sha256-doc-1'
            """.trimIndent(),
        ).use { c ->
            assertThat(c.moveToFirst()).isTrue()
            assertThat(c.getString(0)).isEqualTo("Manuel.pdf")
            assertThat(c.getInt(1)).isEqualTo(141)
            assertThat(c.getFloat(2)).isWithin(0.001f).of(1.4f)
            assertThat(c.getFloat(3)).isWithin(0.001f).of(0.12f)
            assertThat(c.getFloat(4)).isWithin(0.001f).of(0.25f)
            assertThat(c.getString(5)).isEqualTo("ORIGINAL")
            assertThat(c.getString(6)).isEqualTo("CONTINUOUS_VERTICAL")
            assertThat(c.getInt(7)).isEqualTo(1)
            assertThat(c.getInt(8)).isEqualTo(1)
            assertThat(c.getString(9)).isEqualTo("AUTO_UNIFORM")
            assertThat(c.getInt(10)).isEqualTo(1)
            assertThat(c.getFloat(11)).isWithin(0.001f).of(1.0f)
            assertThat(c.getFloat(12)).isWithin(0.001f).of(1.0f)
        }

        migrated.query("SELECT page_index, label FROM bookmark WHERE document_key = 'sha256-doc-1'").use { c ->
            assertThat(c.moveToFirst()).isTrue()
            assertThat(c.getInt(0)).isEqualTo(141)
            assertThat(c.getString(1)).isEqualTo("Rendu pyramidal 512 px")
        }

        migrated.execSQL(
            """
            INSERT INTO open_tab (document_key, display_name, uri_string, sort_order, is_active, opened_at_epoch_ms)
            VALUES ('sha256-doc-1', 'Manuel.pdf', 'content://test/manuel.pdf', 0, 1, 1765400002000)
            """.trimIndent(),
        )
        migrated.query("SELECT display_name, sort_order, is_active FROM open_tab WHERE document_key = 'sha256-doc-1'").use { c ->
            assertThat(c.moveToFirst()).isTrue()
            assertThat(c.getString(0)).isEqualTo("Manuel.pdf")
            assertThat(c.getInt(1)).isEqualTo(0)
            assertThat(c.getInt(2)).isEqualTo(1)
        }
    }
}
