package com.google.samples.apps.nowinandroid.feature.bookmarks.impl

import com.google.samples.apps.nowinandroid.core.data.repository.CompositeUserNewsResourceRepository
import com.google.samples.apps.nowinandroid.core.testing.data.newsResourcesTestData
import com.google.samples.apps.nowinandroid.core.testing.repository.TestNewsRepository
import com.google.samples.apps.nowinandroid.core.testing.repository.TestUserDataRepository
import com.google.samples.apps.nowinandroid.core.testing.util.MainDispatcherRule
import com.google.samples.apps.nowinandroid.core.ui.NewsFeedUiState.Success
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class N1BookmarksClearAllTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()
    private val userDataRepository = TestUserDataRepository()
    private val newsRepository = TestNewsRepository()
    private lateinit var viewModel: BookmarksViewModel

    @Before fun setup() {
        viewModel = BookmarksViewModel(userDataRepository, CompositeUserNewsResourceRepository(newsRepository, userDataRepository))
    }
    private suspend fun bookmarkAll() {
        newsRepository.sendNewsResources(newsResourcesTestData)
        newsResourcesTestData.forEach { userDataRepository.setNewsResourceBookmarked(it.id, true) }
    }
    private fun feedSize() = (viewModel.feedUiState.value as Success).feed.size

    @Test fun clearAll_emptiesFeed_andOffersUndo() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.feedUiState.collect() }
        bookmarkAll()
        assertEquals(newsResourcesTestData.size, feedSize())
        viewModel.clearAllBookmarks()
        assertEquals(0, feedSize())
        assertTrue(viewModel.shouldDisplayUndoBookmark)
        assertTrue(userDataRepository.userData.first().bookmarkedNewsResources.isEmpty())
    }
    @Test fun clearAll_thenUndo_restoresEveryBookmark() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.feedUiState.collect() }
        bookmarkAll()
        viewModel.clearAllBookmarks()
        viewModel.undoBookmarkRemoval()
        assertFalse(viewModel.shouldDisplayUndoBookmark)
        assertEquals(newsResourcesTestData.map { it.id }.toSet(), userDataRepository.userData.first().bookmarkedNewsResources)
        assertEquals(newsResourcesTestData.size, feedSize())
    }
    @Test fun clearAll_withNothingBookmarked_offersNoUndo() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.feedUiState.collect() }
        newsRepository.sendNewsResources(newsResourcesTestData)
        userDataRepository.setTopicIdFollowed("topic-x", false)
        viewModel.clearAllBookmarks()
        assertFalse(viewModel.shouldDisplayUndoBookmark)
        assertEquals(0, feedSize())
    }
    @Test fun clearAll_keepsViewedAndFollowed() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.feedUiState.collect() }
        bookmarkAll()
        userDataRepository.setNewsResourceViewed(newsResourcesTestData[0].id, true)
        userDataRepository.setTopicIdFollowed("topic-x", true)
        viewModel.clearAllBookmarks()
        val data = userDataRepository.userData.first()
        assertTrue(newsResourcesTestData[0].id in data.viewedNewsResources)
        assertTrue("topic-x" in data.followedTopics)
    }
    @Test fun singleRemovalAfterClearAllUndo_undoesOnlyThatOne() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.feedUiState.collect() }
        bookmarkAll()
        viewModel.clearAllBookmarks()
        viewModel.undoBookmarkRemoval()
        viewModel.removeFromSavedResources(newsResourcesTestData[0].id)
        viewModel.undoBookmarkRemoval()
        assertEquals(newsResourcesTestData.size, feedSize())
        viewModel.removeFromSavedResources(newsResourcesTestData[1].id)
        assertEquals(newsResourcesTestData.size - 1, feedSize())
    }
    @Test fun clearAll_afterSingleRemoval_undoRestoresOnlyWhatClearAllRemoved() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.feedUiState.collect() }
        bookmarkAll()
        viewModel.removeFromSavedResources(newsResourcesTestData[0].id)
        viewModel.clearUndoState()
        viewModel.clearAllBookmarks()
        viewModel.undoBookmarkRemoval()
        val ids = userDataRepository.userData.first().bookmarkedNewsResources
        assertFalse(newsResourcesTestData[0].id in ids)
        assertEquals(newsResourcesTestData.size - 1, ids.size)
    }
    @Test fun clearUndoState_afterClearAll_undoDoesNothing() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.feedUiState.collect() }
        bookmarkAll()
        viewModel.clearAllBookmarks()
        viewModel.clearUndoState()
        viewModel.undoBookmarkRemoval()
        assertEquals(0, feedSize())
    }
}
