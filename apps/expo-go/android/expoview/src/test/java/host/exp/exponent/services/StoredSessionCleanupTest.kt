package host.exp.exponent.services

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import host.exp.exponent.TestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestApplication::class)
class StoredSessionCleanupTest {
  private val context: Context = RuntimeEnvironment.getApplication()

  private val helper = FrameworkSQLiteOpenHelperFactory().create(
    SupportSQLiteOpenHelper.Configuration.builder(context)
      .name("updates-test.db")
      .callback(object : SupportSQLiteOpenHelper.Callback(1) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL("CREATE TABLE updates (id INTEGER PRIMARY KEY, headers TEXT)")
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()
  ).apply { setWriteAheadLoggingEnabled(true) }

  @Test
  fun removesTheSessionFromTheDatabaseFiles() {
    val database = helper.writableDatabase
    database.execSQL("INSERT INTO updates (headers) VALUES ('{\"Expo-Session\":\"stored-secret\"}'), ('{\"expo-channel-name\":\"main\"}')")

    removeStoredSessions(database)

    val headers = database.query("SELECT headers FROM updates ORDER BY id").use { cursor ->
      generateSequence { cursor.takeIf { it.moveToNext() } }.map { it.getString(0) }.toList()
    }
    assertEquals(listOf(null, "{\"expo-channel-name\":\"main\"}"), headers)
    context.getDatabasePath("updates-test.db").parentFile?.listFiles().orEmpty().forEach {
      assertFalse(it.name, it.readBytes().decodeToString().contains("stored-secret"))
    }
    helper.close()
  }
}
