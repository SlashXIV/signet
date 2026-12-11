package com.gabrielifrim.signet.core.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gabrielifrim.signet.core.data.database.SignetDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Vérifie le schéma Room v1 exporté dans `core/data/schemas/` dès la première
 * version de la base, afin que toute future migration (v1 -> v2, etc.) puisse
 * rejouer une base authentique.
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

            db.query("SELECT display_name, page_theme, scroll_mode, is_favorite FROM recent_document WHERE document_key = 'sha256-doc-1'").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getString(0)).isEqualTo("Manuel.pdf")
                assertThat(c.getString(1)).isEqualTo("ORIGINAL")
                assertThat(c.getString(2)).isEqualTo("CONTINUOUS_VERTICAL")
                assertThat(c.getInt(3)).isEqualTo(1)
            }

            db.query("SELECT page_index, label FROM bookmark WHERE document_key = 'sha256-doc-1'").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getInt(0)).isEqualTo(141)
                assertThat(c.getString(1)).isEqualTo("Rendu pyramidal 512 px")
            }
        }
    }
}
