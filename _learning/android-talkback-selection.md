---
title: Your app looks correct. What does TalkBack know?
date: 2026-12-21
status: seedling
tags: [Android, Compose, accessibility, testing]
summary: A delivery selector can work visually while hiding its selected state from accessibility services. Fix the semantics and test the state, not just the tap.
---

## The gap

You open checkout and choose Express delivery. The indicator moves from Standard to Express. A sighted tester sees the change and approves the screen.

What if you cannot see the indicator? The important question is not whether Express can be tapped, but whether a screen reader can tell you which option is selected.

Here is a documentation-based walkthrough in Jetpack Compose, not a finding from a real customer's app. The code and expected results are illustrative; the Android execution check is still open.

```kotlin
@Composable
fun BrokenDeliveryOptions(
    selected: String,
    onSelect: (String) -> Unit
) {
    Column {
        listOf("Standard", "Express").forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(option) }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected == option,
                    onClick = null
                )
                Text(option)
            }
        }
    }
}
```

The row responds to taps and the radio indicator draws the right state. But the row is described as a clickable element. It does not expose the selected property or the radio-button role. The indicator has no click handler of its own.

## The click

Compose has two relevant representations: the UI that gets drawn and the semantics that convey meaning to accessibility services and UI tests. A visual change does not automatically add the missing meaning to a custom clickable row.

The fix is to describe the actual interaction: one choice from a group, with an explicit selected state.

```kotlin
@Composable
fun DeliveryOptions(
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(Modifier.selectableGroup()) {
        listOf("Standard", "Express").forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected == option,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) }
                    )
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected == option,
                    onClick = null
                )
                Text(option)
            }
        }
    }
}
```

Both examples use Material 3 RadioButton and Text, Foundation layout and input modifiers, and Compose runtime. Import `androidx.compose.foundation.selection.selectable`, `androidx.compose.foundation.selection.selectableGroup` and `androidx.compose.ui.semantics.Role` for the fix.

The row now owns the selection action and its state. The indicator remains a visual child; it does not introduce a second independent click action. The group communicates that the rows belong together.

### Before and after

| Contract | Before | After |
| --- | --- | --- |
| Tap selects Express | Yes | Yes |
| Row exposes radio role | No | Yes |
| Row exposes selected state | No | Yes |
| Choices grouped semantically | No | Yes |

This is the expected semantics contract from the example, not a recorded TalkBack transcript. Spoken wording depends on the device, TalkBack version, locale and settings.

### Catch the regression

A test that only calls `performClick()` proves little about how the control describes itself. Add assertions for the meaning of the control and for both options after the selection changes.

```kotlin
@get:Rule
val compose = createComposeRule()

@Test
fun selectingExpressUpdatesBothOptions() {
    compose.setContent {
        var selected by remember { mutableStateOf("Standard") }
        DeliveryOptions(selected) { selected = it }
    }

    val radio = SemanticsMatcher.expectValue(
        SemanticsProperties.Role, Role.RadioButton
    )
    compose.onNodeWithText("Standard")
        .assert(radio)
        .assertIsSelected()
    compose.onNodeWithText("Express")
        .assert(radio)
        .assertIsNotSelected()
        .performClick()
        .assertIsSelected()
    compose.onNodeWithText("Standard")
        .assertIsNotSelected()
}
```

The test belongs in an Android Compose UI test class with JUnit and `androidx.compose.ui.test.junit4.v2.createComposeRule`, the Compose UI test assertions, `SemanticsMatcher`, `SemanticsProperties`, and the runtime state imports. Use the v2 API with a compatible Compose UI version (1.11 or newer) and follow the [test setup guide](https://developer.android.com/develop/ui/compose/testing#setup).

The broken implementation should fail because its clickable rows do not expose selection semantics. The corrected implementation should pass. The role matcher also catches a change that leaves the selected state intact but drops the radio role. This test does not assert group membership; that remains a separate check.

## How I checked it

I checked the proposed code against the official Android documentation for radio buttons, semantics and Compose UI testing. The Android SDK and a physical Android device were not available in this session. I have not compiled these snippets, run the instrumented test or recorded TalkBack speech. The example is a documented repair pattern, not an experimentally verified case study.

### Manual acceptance check on a device

- Enable TalkBack and navigate to both delivery choices. Confirm that each has a meaningful label and role and that its selection state can be determined.
- Activate Express. Confirm that the state has changed for both options, then navigate away and back to each.
- Repeat with a hardware keyboard if the app supports keyboard navigation. Check focus order, visibility and activation separately from TalkBack focus.
- Record the Android version, TalkBack version, app build, steps and actual observations before and after. Keep the automated regression test alongside the change.

This is one control, not a full app accessibility audit or certification. A passing semantics test does not verify actual speech, focus order throughout the app or every relevant accessibility requirement.

### Have a similar finding?

If an accessibility audit has identified a specific issue in an Android app, I can help scope the fix, implement it in a buildable project and verify the agreed behaviour. [Android accessibility fixes after an audit](https://pachulski.dev/#android-accessibility).

## Check yourself

- Does changing the colour or the position of a radio marker automatically expose its selection state?::No. The relevant semantics need to represent the selection.
- Why set the inner radio button's click handler to null?::So the outer selectable row owns the selection action instead of creating a second interactive target.
- Does a passing selected-state assertion prove what TalkBack will say?::No. It checks Compose semantics, not the actual device's spoken output.

## Sources

- [Android Developers: Radio button](https://developer.android.com/develop/ui/compose/components/radio-button)
- [Android Developers: Semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics)
- [Android Developers: Testing APIs](https://developer.android.com/develop/ui/compose/testing/apis)
- [Android Developers: Configure the v2 test environment](https://developer.android.com/develop/ui/compose/testing/migrate-v2)
