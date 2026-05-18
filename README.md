# Health Connect MCP Server (Android Bridge Mode)

This MCP server allows you to query and log your Google Health Connect data directly from your Android device. It acts as a proxy to a companion Android app (the "Bridge") running on your phone.

## How it works
Since Google Health Connect is an on-device-only database, this server communicates with the **Health Connect Bridge** app running on your Android device over your local network.

## Setup Instructions

### 1. Install & Run the Android Bridge App
You must run the companion app located in the `/android-bridge` directory of this repository.

1. **Open in Android Studio**: Import the `android-bridge` directory.
2. **Build & Run**: Deploy the app to your Android device (Android 14+ recommended).
3. **Grant Permissions**: 
   - Open the app on your phone.
   - Tap **"Grant Health Permissions"**.
   - You will be prompted to allow read/write access for Steps, Heart Rate, Sleep, Hydration, and Nutrition.
4. **Get IP Address**: The app will display your phone's local IP (e.g., `http://192.168.1.15:8080`).

### 2. Configure the MCP Server
You must provide the address of your phone via the `ANDROID_BRIDGE_URL` environment variable.

#### For Claude Desktop
Add this to your `claude_desktop_config.json`:

```json
{
  "mcpServers": {
    "healthconnect": {
      "command": "node",
      "args": ["/path/to/healthconnect-mcp/build/index.js"],
      "env": {
        "ANDROID_BRIDGE_URL": "http://192.168.1.15:8080"
      }
    }
  }
}
```

*Troubleshooting*: If you are on an emulator or cannot connect directly, use `adb forward tcp:8080 tcp:8080` and set `ANDROID_BRIDGE_URL` to `http://localhost:8080`.

### 3. Build the Server
```bash
npm install
npm run build
```

## Available Tools

### Reading Data (Live from Phone)
- `get_steps`: Get daily step counts.
- `get_heart_rate`: Get heart rate samples.
- `get_sleep_sessions`: Get sleep duration and notes.

### Writing Data (Sync to Phone)
- `add_hydration`: Log hydration volume in liters.
- `add_nutrition`: Log meals and their total kilocalories.
- `add_sleep_session`: Log new sleep sessions with custom notes.

## Requirements
- Android Device with Health Connect installed.
- Both the computer and the Android device must be on the same local network (unless using `adb forward`).
- `ANDROID_BRIDGE_URL` must be set for any tool to function.
