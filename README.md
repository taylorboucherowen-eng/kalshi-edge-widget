# Kalshi Edge Android shell

A small Android app that opens the published desk in a WebView, plus a home screen widget
showing the desk's total balance and every engine's balance, with a refresh button.

Every push to `main` (or the Actions tab's Build APK button) builds the APK and publishes it here:

https://github.com/taylorboucherowen-eng/kalshi-edge-widget/releases/latest/download/app-debug.apk

Install it (Android asks once to allow installs from this source), open it once and paste the
widget key from the desk's Controls page, then long-press the home screen, Widgets, Kalshi Edge.

Builds share one signing key kept in the Actions cache, so a new APK installs over the installed
one. Only a build made before that key existed needs one uninstall.
