package dev.pachulski.lab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

internal enum class Sample { R7, K2, N4 }

@Composable
internal fun Panel(sample: Sample, onSearch: () -> Unit = {}) {
    val label = stringResource(R.string.search)
    val iconName = when (sample) {
        Sample.R7 -> label
        Sample.K2 -> label
        Sample.N4 -> null
    }
    val button = if (sample == Sample.N4) {
        Modifier.semantics { contentDescription = label }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier.size(96.dp).background(Color(0xFFFFF9ED)),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onSearch,
            modifier = button,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Color(0xFF173349),
                contentColor = Color.White
            )
        ) {
            Icon(painterResource(R.drawable.lens), contentDescription = iconName)
        }
    }
}

@Preview(locale = "en")
@Composable
fun R7() = Panel(Sample.R7)

@Preview(locale = "en")
@Composable
fun K2() = Panel(Sample.K2)

@Preview(locale = "en")
@Composable
fun N4() = Panel(Sample.N4)
