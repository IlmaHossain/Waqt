// Opens the real prepackaged assets/cities.db through Room (as the app does) and checks
// that Room accepts its schema, and that English and Bangla prefix search, ranking and
// the bounding-box lookup work (FR-LOC-02, NFR-07). Runs on Robolectric (JUnit 4).

package com.aimers.waqt.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aimers.waqt.core.database.city.CityDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CityDatabaseAssetTest {
    private lateinit var database: CityDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room
                .databaseBuilder(context, CityDatabase::class.java, "test-cities.db")
                .createFromAsset(CityDatabase.ASSET)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun assetOpensWithMatchingSchema() =
        runTest {
            assertTrue(database.cityDao().count() > 30_000)
        }

    @Test
    fun englishPrefixFindsChattogramFirst() =
        runTest {
            val results = database.cityDao().search("chatt*", 5)
            assertEquals("Chattogram", results.first().name)
            assertEquals("চট্টগ্রাম", results.first().nameBn)
        }

    @Test
    fun banglaPrefixFindsCities() =
        runTest {
            assertEquals(
                "Chattogram",
                database
                    .cityDao()
                    .search("চট্ট*", 5)
                    .first()
                    .name,
            )
            assertEquals(
                "Dhaka",
                database
                    .cityDao()
                    .search("ঢাকা*", 5)
                    .first()
                    .name,
            )
        }

    @Test
    fun boundingBoxAroundDhakaContainsDhaka() =
        runTest {
            val names = database.cityDao().inBox(23.3, 24.3, 89.9, 90.9).map { it.name }
            assertTrue("Dhaka" in names)
        }
}
