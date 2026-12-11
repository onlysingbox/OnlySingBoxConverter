# OnlySingBoxConverter

Standalone Android application for converting proxy share links and server entries into Sing-box JSON.

## Planned features
- Import proxy links individually or in batches.
- Support VLESS, VMess, Shadowsocks, Trojan, Hysteria, Hysteria2, SSH, SOCKS, HTTP and HTTPS.
- Assign sequential tags from a user-provided prefix (for example `uk01`, `uk02`). Country flags are based only on the manually entered code, never inferred from IP addresses.
- Preserve a user-supplied base Sing-box configuration while adding imported outbounds and updating selector/urltest groups.
- Separate clear-input and clear-output actions.
- Copy the generated JSON.
- Optional HTTP detour/upstream configuration.

The app does not connect to, scan, or test imported servers.

## Build
Open this repository in Android Studio or run the included Gradle wrapper workflow after the Android project files are added.

Launcher icon updated in version 1.1.2 using the provided wolf artwork.
