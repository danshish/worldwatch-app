# WORLDWATCH
A standalone Android-first global situation awareness and emergency preparedness app.

## Version 1
- Global map of selected conflict and tension locations (contextual overview, not a live threat score).
- Open-source news headlines via GDELT with links to original publishers.
- Household emergency checklist saved locally.
- Installable Android debug APK through GitHub Actions.

## Latest development
- Premium dark intelligence command-centre visual refresh.
- Alert test-notification and alert-diagnostics controls.
- Background news, video and nuclear-related report monitoring.
- Nuclear-related alerts are based on public news-feed reports, not official missile-warning infrastructure.

## Build locally
`npm install`, `npm run build`, `npx cap add android`, `npx cap sync android`.
Open the generated Android project in Android Studio or run the workflow under Actions.

News and map tiles require internet. The checklist is stored on-device. Always follow official emergency-service instructions.
