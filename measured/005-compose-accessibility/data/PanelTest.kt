package dev.pachulski.lab

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class PanelTest {
    @get:Rule val compose = createComposeRule()

    private val clickableButton = hasClickAction() and
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    // Locate by role and action so a missing name cannot hide the target.
    private fun button(sample: Sample): SemanticsNodeInteraction {
        var calls = 0
        compose.setContent { Panel(sample) { calls++ } }
        val node = compose.onNode(clickableButton)
        node.assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(1, calls) }
        return node
    }

    @Test fun labelFromChild() {
        button(Sample.R7).assertContentDescriptionEquals("Search")
        compose.onNode(clickableButton, useUnmergedTree = true)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test fun labelOnButton() {
        button(Sample.N4).assertContentDescriptionEquals("Search")
        compose.onNode(clickableButton, useUnmergedTree = true)
            .assertContentDescriptionEquals("Search")
    }

    @Test fun regression() {
        button(Sample.K2).assertContentDescriptionEquals("Search")
    }
}
