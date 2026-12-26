package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.FrameThemePalette
import com.example.data.model.TemplateLayoutType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [TemplateEntity::class, SessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AlphaBoothDatabase : RoomDatabase() {
    abstract fun templateDao(): TemplateDao
    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: AlphaBoothDatabase? = null

        val defaultTemplates = listOf(
            TemplateEntity(
                id = "tpl_strip_classic",
                name = "Strip Klasik 2×6",
                layoutType = TemplateLayoutType.STRIP_3.name,
                frameTheme = FrameThemePalette.OBSIDIAN.name,
                footerTitle = "MALAM PUNCAK 2026",
                footerSubtitle = "Studio Alpha • Jakarta",
                showDate = true,
                showCornerAccent = true,
                sortOrder = 0
            ),
            TemplateEntity(
                id = "tpl_grid_party",
                name = "Grid 4R Party",
                layoutType = TemplateLayoutType.GRID_4R.name,
                frameTheme = FrameThemePalette.IVORY.name,
                footerTitle = "SERU BARENG",
                footerSubtitle = "AlphaBooth x Sony A7",
                showDate = true,
                showCornerAccent = true,
                sortOrder = 1
            ),
            TemplateEntity(
                id = "tpl_duo_editorial",
                name = "Duo Editorial",
                layoutType = TemplateLayoutType.DUO_4R.name,
                frameTheme = FrameThemePalette.SAGE.name,
                footerTitle = "MOMEN KITA",
                footerSubtitle = "Resepsi & Perayaan",
                showDate = true,
                showCornerAccent = true,
                sortOrder = 2
            ),
            TemplateEntity(
                id = "tpl_single_hero",
                name = "Potret Tunggal 4R",
                layoutType = TemplateLayoutType.SINGLE_4R.name,
                frameTheme = FrameThemePalette.OBSIDIAN.name,
                footerTitle = "EDISI SPESIAL",
                footerSubtitle = "Full-Frame Sony A7",
                showDate = true,
                showCornerAccent = true,
                sortOrder = 3
            ),
            TemplateEntity(
                id = "tpl_strip_ivory",
                name = "Strip Minimal Putih",
                layoutType = TemplateLayoutType.STRIP_3.name,
                frameTheme = FrameThemePalette.IVORY.name,
                footerTitle = "ALPHA MOMENTS",
                footerSubtitle = "Cetak Instan 2×6",
                showDate = true,
                showCornerAccent = false,
                sortOrder = 4
            ),
            TemplateEntity(
                id = "tpl_grid_amber",
                name = "Grid Amber Gala",
                layoutType = TemplateLayoutType.GRID_4R.name,
                frameTheme = FrameThemePalette.AMBER.name,
                footerTitle = "GALA NIGHT 2026",
                footerSubtitle = "Instant Photo Print",
                showDate = true,
                showCornerAccent = true,
                sortOrder = 5
            )
        )

        fun getInstance(context: Context): AlphaBoothDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AlphaBoothDatabase::class.java,
                    "alphabooth.db"
                ).build()
                INSTANCE = instance
                CoroutineScope(Dispatchers.IO).launch {
                    if (instance.templateDao().countTemplates() == 0) {
                        instance.templateDao().insertAll(defaultTemplates)
                    }
                }
                instance
            }
        }
    }
}
