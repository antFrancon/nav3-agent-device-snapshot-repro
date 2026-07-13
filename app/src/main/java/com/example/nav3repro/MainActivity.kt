package com.example.nav3repro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable

// Three Navigation 3 destinations. Navigation is `backStack.add(...)`; every screen renders
// through the same NavDisplay inside a single AndroidComposeView — Nav3 swaps content in place,
// the Activity/window never changes. The tools disagree only on the SECOND consecutive swap
// (Screen2 -> Screen3): the first swap (Home -> Screen2) is seen correctly by everyone; the
// second leaves agent-device's snapshot frozen on Screen2 while uiautomator shows Screen3.
// See README.
@Serializable private data object Home : NavKey

@Serializable private data object Screen2 : NavKey

@Serializable private data object Screen3 : NavKey

class MainActivity : ComponentActivity() {
  @OptIn(ExperimentalComposeUiApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      MaterialTheme {
        // testTagsAsResourceId surfaces each testTag as an Android resource-id, so BOTH
        // agent-device (`id=` selectors) and `adb shell uiautomator dump` (resource-id)
        // address the same nodes. Standard Compose + UiAutomator setup.
        Surface(modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
          App()
        }
      }
    }
  }
}

@Composable
private fun App() {
  val backStack = rememberNavBackStack(Home)
  NavDisplay(
      backStack = backStack,
      onBack = { backStack.removeLastOrNull() },
      entryProvider =
          entryProvider {
            entry<Home> {
              Screen(title = "Home", titleTag = "home-title") {
                Button(
                    onClick = { backStack.add(Screen2) },
                    modifier = Modifier.testTag("to-screen2"),
                ) {
                  Text("Open screen 2")
                }
              }
            }
            entry<Screen2> {
              Screen(title = "Screen 2", titleTag = "screen2-title") {
                Button(
                    onClick = { backStack.add(Screen3) },
                    modifier = Modifier.testTag("to-screen3"),
                ) {
                  Text("Open screen 3")
                }
              }
            }
            entry<Screen3> {
              Screen(title = "Screen 3", titleTag = "screen3-title") {
                var text by rememberSaveable { mutableStateOf("") }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Type here") },
                    modifier = Modifier.testTag("screen3-field"),
                )
              }
            }
          },
  )
}

@Composable
private fun Screen(title: String, titleTag: String, content: @Composable () -> Unit) {
  Column(
      modifier = Modifier.fillMaxSize().padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.testTag(titleTag),
    )
    content()
  }
}
