package com.google.samples.apps.nowinandroid.core.datastore

import com.google.samples.apps.nowinandroid.core.datastore.test.InMemoryDataStore
import com.google.samples.apps.nowinandroid.core.model.data.DarkThemeConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class N1PreferencesClearBookmarksTest {
    private val testScope = TestScope(UnconfinedTestDispatcher())
    private val subject = NiaPreferencesDataSource(InMemoryDataStore(UserPreferences.getDefaultInstance()))

    @Test fun clearBookmarks_removesAll() = testScope.runTest {
        subject.setNewsResourceBookmarked("1", true); subject.setNewsResourceBookmarked("2", true)
        subject.clearBookmarks()
        assertTrue(subject.userData.first().bookmarkedNewsResources.isEmpty())
    }
    @Test fun clearBookmarks_keepsEverythingElse() = testScope.runTest {
        subject.setNewsResourceBookmarked("1", true)
        subject.setTopicIdFollowed("t1", true)
        subject.setNewsResourceViewed("1", true)
        subject.setShouldHideOnboarding(true)
        subject.setDarkThemeConfig(DarkThemeConfig.DARK)
        subject.clearBookmarks()
        val d = subject.userData.first()
        assertEquals(setOf("t1"), d.followedTopics)
        assertEquals(setOf("1"), d.viewedNewsResources)
        assertTrue(d.shouldHideOnboarding)
        assertEquals(DarkThemeConfig.DARK, d.darkThemeConfig)
    }
    @Test fun clearBookmarks_whenEmpty_isFine() = testScope.runTest {
        subject.clearBookmarks()
        assertTrue(subject.userData.first().bookmarkedNewsResources.isEmpty())
    }
}
