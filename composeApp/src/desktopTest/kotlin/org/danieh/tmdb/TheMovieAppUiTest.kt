package org.danieh.tmdb

import androidx.compose.runtime.CompositionLocalProvider
import arrow.core.right
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import org.danieh.tmdb.domain.model.anyMovie
import org.junit.Rule
import org.junit.Test
import kotlin.test.BeforeTest

class TheMovieAppUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val movie = anyMovie(id = 1)

    private val dIScope = TestDIScope.invoke(
        observeMoviesUseCaseResult = flowOf(listOf(movie)),
        observeMovieDetailsUseCaseResult = flowOf(movie)
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @Test
    fun `display popular movies and navigate to details`() {
        val lifecycleOwnerFake = LocalLifecycleOwnerFake()

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides lifecycleOwnerFake,
            ) {
                with(dIScope) {
                    TheMovieApp(
                        popularMoviesViewModelFactory,
                        movieDetailsViewModelFactory,
                        watchLaterViewModelFactory
                    )
                }
            }
        }

        composeTestRule.runOnIdle {
            lifecycleOwnerFake.markResumed()
        }

        composeTestRule
            .onNodeWithText("Kraven the Hunter")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Kraven the Hunter")
            .performClick()

        composeTestRule
            .onNodeWithText("Overview")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Kraven Kravinoff's complex relationship with his ruthless gangster father, Nikolai, starts him down a path of vengeance with brutal consequences, motivating him to become not only the greatest hunter in the world, but also one of its most feared.")
            .assertIsDisplayed()
    }

    @Test
    fun `toggle watch later and view it in the Watch Later screen`() {
        val movies = MutableStateFlow(listOf(movie))
        val watchLaterDIScope = TestDIScope.invoke(
            observeMoviesUseCaseResult = movies,
            observeWatchLaterMoviesUseCaseResult = movies.map { list -> list.filter { it.isWatchLater } },
            toggleWatchLaterUseCase = { id, isWatchLater ->
                movies.update { list -> list.map { if (it.id == id) it.copy(isWatchLater = isWatchLater) else it } }
                Unit.right()
            }
        )
        val lifecycleOwnerFake = LocalLifecycleOwnerFake()

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides lifecycleOwnerFake,
            ) {
                with(watchLaterDIScope) {
                    TheMovieApp(
                        popularMoviesViewModelFactory,
                        movieDetailsViewModelFactory,
                        watchLaterViewModelFactory
                    )
                }
            }
        }

        composeTestRule.runOnIdle {
            lifecycleOwnerFake.markResumed()
        }

        composeTestRule
            .onNodeWithContentDescription("Toggle Watch Later")
            .performClick()

        composeTestRule
            .onNodeWithContentDescription("Watch Later")
            .performClick()

        composeTestRule
            .onNodeWithText("Kraven the Hunter")
            .assertIsDisplayed()
    }

    @Test
    fun `editing a note on the Watch Later screen shows the typed text`() {
        val movies = MutableStateFlow(listOf(movie))
        val watchLaterDIScope = TestDIScope.invoke(
            observeMoviesUseCaseResult = movies,
            observeWatchLaterMoviesUseCaseResult = movies.map { list -> list.filter { it.isWatchLater } },
            toggleWatchLaterUseCase = { id, isWatchLater ->
                movies.update { list -> list.map { if (it.id == id) it.copy(isWatchLater = isWatchLater) else it } }
                Unit.right()
            }
        )
        val lifecycleOwnerFake = LocalLifecycleOwnerFake()

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides lifecycleOwnerFake,
            ) {
                with(watchLaterDIScope) {
                    TheMovieApp(
                        popularMoviesViewModelFactory,
                        movieDetailsViewModelFactory,
                        watchLaterViewModelFactory
                    )
                }
            }
        }

        composeTestRule.runOnIdle {
            lifecycleOwnerFake.markResumed()
        }

        composeTestRule
            .onNodeWithContentDescription("Toggle Watch Later")
            .performClick()

        composeTestRule
            .onNodeWithContentDescription("Watch Later")
            .performClick()

        composeTestRule
            .onNodeWithContentDescription("Show Notes")
            .performClick()

        composeTestRule
            .onNodeWithText("My Notes")
            .performTextInput("recommended by Alex")

        composeTestRule
            .onNodeWithText("recommended by Alex")
            .assertIsDisplayed()
    }
}

private class LocalLifecycleOwnerFake : LifecycleOwner {
    private val registry = LifecycleRegistry(this)

    override val lifecycle: Lifecycle get() = registry

    fun markResumed() {
        registry.currentState = Lifecycle.State.RESUMED
    }
}
