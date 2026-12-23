# A-VPN

A polished Android companion app for Cloudflare WARP.

## What it does
- Opens the official Cloudflare WARP Android app (or its Play Store listing if not installed).
- Checks the current public egress IP over HTTPS.
- Detects whether Android reports an active VPN transport.
- Uses an automatic-routing presentation; no fake country list, ping, throughput, or connection timer.

## Important technical limitation
Android does not provide third-party apps with a public API to silently control Cloudflare WARP. The actual VPN tunnel is created and controlled by the official WARP app. A-VPN is a companion dashboard and does not claim to be a VPN engine or a Cloudflare Workers tunnel.

Cloudflare WARP automatically selects its route; it does not offer arbitrary country/city selection in the free mode.

## Build
GitHub Actions runs **Build A-VPN APK** on pushes to main. Download the `A-VPN-debug` artifact from the completed workflow.
