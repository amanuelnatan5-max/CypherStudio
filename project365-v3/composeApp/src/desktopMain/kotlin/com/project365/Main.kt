package com.project365

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

fun main() = application {
    var focused by remember { mutableStateOf(true) }
    var fullScreen by remember { mutableStateOf(false) }
    val state = rememberWindowState(width=1440.dp,height=920.dp)
    Window(
        onCloseRequest=::exitApplication,
        title="PROJECT 365 — Native Edition",
        state=state,
        resizable=true,
        onPreviewKeyEvent={ event ->
            if(event.type==KeyEventType.KeyDown && event.key==Key.F11) {
                fullScreen=!fullScreen
                state.placement=if(fullScreen) WindowPlacement.Maximized else WindowPlacement.Floating
                true
            } else if(event.type==KeyEventType.KeyDown && event.key==Key.Escape && fullScreen) {
                fullScreen=false
                state.placement=WindowPlacement.Floating
                true
            } else false
        }
    ) {
        val nativeWindow=window
        DisposableEffect(nativeWindow) {
            val listener=object:WindowAdapter() {
                override fun windowGainedFocus(e:WindowEvent) { focused=true }
                override fun windowLostFocus(e:WindowEvent) { focused=false }
            }
            nativeWindow.addWindowFocusListener(listener)
            onDispose { nativeWindow.removeWindowFocusListener(listener) }
        }
        androidx.compose.material3.MaterialTheme {
            Project365App(isWindowFocused=focused,modifier=Modifier.fillMaxSize())
        }
    }
}
