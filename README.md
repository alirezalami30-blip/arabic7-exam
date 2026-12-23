# IP Guard

Android privacy checker companion app.

## Features
- Checks the public egress IP over HTTPS.
- Detects whether Android reports an active VPN transport.
- Links to the official Play Store listings for Proton VPN and Cloudflare WARP.
- Builds a debug APK through GitHub Actions.

## Important limitations
This app is **not itself a VPN**. It does not create a tunnel, change your public IP, or guarantee DNS-leak protection. Install and connect a VPN provider separately, then return to IP Guard to check the visible public IP. Android normally allows only one active VPN service per user/profile.

## Build
Run the workflow named Build IP Guard APK in GitHub Actions. Download the IP-Guard-debug artifact from the completed run.
