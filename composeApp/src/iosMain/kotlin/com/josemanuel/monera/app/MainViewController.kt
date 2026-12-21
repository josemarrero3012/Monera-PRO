package com.josemanuel.monera.app

import androidx.compose.ui.window.ComposeUIViewController
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.initialize
import platform.UIKit.UIViewController

/** Lo que abre la app de iPhone (iosApp/Monera/MoneraApp.swift). Configura Firebase con GoogleService-Info.plist. */
fun MainViewController(): UIViewController {
    if (Firebase.apps().isEmpty()) Firebase.initialize()
    return ComposeUIViewController { AppMonera() }
}
