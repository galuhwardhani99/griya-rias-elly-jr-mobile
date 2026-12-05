package wardhani.galuh.project_griyarias.util

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class SqliteBackupHelper(context: Context) : SQLiteOpenHelper(
    context, "db_griyarias_offline.db", null, 1
) {
    override fun onCreate(db: SQLiteDatabase?) {
        val createTablePaket = """
            CREATE TABLE t_backup_paket (
                id_paket TEXT PRIMARY KEY,
                nama_paket TEXT NOT NULL,
                kategori TEXT NOT NULL,
                harga INTEGER NOT NULL,
                status TEXT NOT NULL,
                waktu_sync TEXT NOT NULL
            )
        """.trimIndent()
        db?.execSQL(createTablePaket)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS t_backup_paket")
        onCreate(db)
    }

    fun insertOrUpdatePaket(
        idPaket: String,
        namaPaket: String,
        kategori: String,
        harga: Long,
        status: String,
        waktuSync: String
    ): Boolean {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id_paket", idPaket)
            put("nama_paket", namaPaket)
            put("kategori", kategori)
            put("harga", harga)
            put("status", status)
            put("waktu_sync", waktuSync)
        }
        return db.insertWithOnConflict("t_backup_paket", null, cv, SQLiteDatabase.CONFLICT_REPLACE) != -1L
    }

    fun getJumlahDataTersimpan(): Int {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM t_backup_paket", null)
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        return count
    }
}