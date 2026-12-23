@file:JsModule("firebase/auth")
@file:OptIn(ExperimentalWasmJsInterop::class)

package com.josemanuel.monera.app

import dev.gitlive.firebase.auth.externals.AuthProvider
import kotlin.js.Promise

/** La única función de Firebase que la librería de GitLive no declara para la web. */
external fun reauthenticateWithPopup(user: JsAny, provider: AuthProvider): Promise<JsAny?>
