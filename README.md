# Health Connect MCP Server

This MCP server allows you to query your Google Health Connect data from any MCP-compatible client (like Claude Desktop or Gemini CLI).

## How it works
Google Health Connect is an on-device-only database. To access it, this server reads from a **SQLite backup** of your Health Connect data.

## Setup Instructions

### 1. Export Data from Android
1. On your Android device, go to **Settings** > **Security & privacy** > **Health Connect**.
2. Tap **Manage data** > **Backup and restore**.
3. Tap **Export data** and follow the prompts to save the export (e.g., to Google Drive).
4. Download the resulting `.zip` file to your computer and extract it.
5. Locate the `Health Connect.db` file (or similar `.db` file) in the extracted folder.

### 2. Configure the MCP Server
You need to provide the path to your database file via the `HEALTH_CONNECT_DB` environment variable.

*(Optional) Syncing to Phone:* If you want the POST tools to sync data back to your phone, you can build a companion Android app that acts as an HTTP server and pass its address via `ANDROID_BRIDGE_URL`. 

#### For Claude Desktop
Add this to your `claude_desktop_config.json`:

```json
{
  "mcpServers": {
    "healthconnect": {
      "command": "node",
      "args": ["/path/to/healthconnect-mcp/build/index.js"],
      "env": {
        "HEALTH_CONNECT_DB": "/path/to/your/Health Connect.db",
        "ANDROID_BRIDGE_URL": "http://192.168.1.100:8080"
      }
    }
  }
}
```

### 3. Build the Server
If you are running from source:
```bash
npm install
npm run build
```

## Available Tools
### Reading Data
- `get_steps`: Get daily step counts.
- `get_heart_rate`: Get heart rate samples.
- `get_sleep_sessions`: Get sleep duration and notes.
- `list_available_data_types`: Lists all tables in your specific database to help discover more data.

### Writing Data (Local Only)
*Note: The tools below log data to the local SQLite database backup used by this MCP server. They do **not** sync this data back to Google Health Connect on your Android device.*
- `add_hydration`: Log hydration volume in liters.
- `add_nutrition`: Log meals and their total kilocalories.
- `add_sleep_session`: Log new sleep sessions with custom notes.

## Note on Schema
Health Connect schemas can vary slightly between versions. If a tool fails, use `list_available_data_types` to see which tables are present in your backup.
