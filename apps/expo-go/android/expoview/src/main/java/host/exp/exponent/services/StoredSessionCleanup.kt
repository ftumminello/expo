package host.exp.exponent.services

import androidx.sqlite.db.SupportSQLiteDatabase

// Earlier versions stored the session with the request headers of each update.
internal fun removeStoredSessions(database: SupportSQLiteDatabase) {
  val hasStoredSessions = database.query("SELECT 1 FROM updates WHERE headers LIKE '%Expo-Session%' LIMIT 1").use { it.moveToFirst() }
  if (!hasStoredSessions) {
    return
  }
  database.execSQL("UPDATE updates SET headers = NULL WHERE headers LIKE '%Expo-Session%'")
  // The old values stay in free pages and in the write-ahead log until these run.
  database.execSQL("VACUUM")
  database.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
}
