#!/usr/bin/env node
import { Server } from "@modelcontextprotocol/sdk/server/index.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import {
  CallToolRequestSchema,
  ErrorCode,
  ListToolsRequestSchema,
  McpError,
} from "@modelcontextprotocol/sdk/types.js";
import { open, Database } from "sqlite";
import sqlite3 from "sqlite3";
import { fileURLToPath } from "url";
import { dirname, join } from "path";

const __filename = fileURLToPath(import.meta.url);
const __dirname = dirname(__filename);

const DB_PATH = process.env.HEALTH_CONNECT_DB || join(process.cwd(), "health_connect.db");
const ANDROID_BRIDGE_URL = process.env.ANDROID_BRIDGE_URL;

class HealthConnectServer {
  private server: Server;
  private db?: Database;

  constructor() {
    this.server = new Server(
      {
        name: "healthconnect-mcp",
        version: "1.1.0",
      },
      {
        capabilities: {
          tools: {},
        },
      }
    );

    this.setupToolHandlers();
    
    // Error handling
    this.server.onerror = (error) => console.error("[MCP Error]", error);
    process.on("SIGINT", async () => {
      await this.close();
      process.exit(0);
    });
  }

  private async getDb() {
    if (!this.db) {
      try {
        this.db = await open({
          filename: DB_PATH,
          driver: sqlite3.Database,
          // Removed OPEN_READONLY to allow inserting data
        });
      } catch (error) {
        console.error(`Failed to open database at ${DB_PATH}. Make sure the file exists and is a valid SQLite database.`);
        throw new McpError(
          ErrorCode.InternalError,
          `Database not found at ${DB_PATH}. Set HEALTH_CONNECT_DB environment variable.`
        );
      }
    }
    return this.db;
  }

  private setupToolHandlers() {
    this.server.setRequestHandler(ListToolsRequestSchema, async () => ({
      tools: [
        {
          name: "get_steps",
          description: "Get step counts within a date range",
          inputSchema: {
            type: "object",
            properties: {
              startDate: { type: "string", description: "ISO date (YYYY-MM-DD)" },
              endDate: { type: "string", description: "ISO date (YYYY-MM-DD)" },
            },
            required: ["startDate"],
          },
        },
        {
          name: "get_heart_rate",
          description: "Get heart rate measurements within a date range",
          inputSchema: {
            type: "object",
            properties: {
              startDate: { type: "string", description: "ISO date (YYYY-MM-DD)" },
              endDate: { type: "string", description: "ISO date (YYYY-MM-DD)" },
            },
            required: ["startDate"],
          },
        },
        {
          name: "get_sleep_sessions",
          description: "Get sleep sessions within a date range",
          inputSchema: {
            type: "object",
            properties: {
              startDate: { type: "string", description: "ISO date (YYYY-MM-DD)" },
              endDate: { type: "string", description: "ISO date (YYYY-MM-DD)" },
            },
            required: ["startDate"],
          },
        },
        {
          name: "list_available_data_types",
          description: "Lists all record types (tables) available in the Health Connect database",
          inputSchema: {
            type: "object",
            properties: {},
          },
        },
        {
          name: "add_hydration",
          description: "Log hydration data to the local database",
          inputSchema: {
            type: "object",
            properties: {
              date: { type: "string", description: "ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              volume_liters: { type: "number", description: "Volume in liters" },
            },
            required: ["date", "volume_liters"],
          },
        },
        {
          name: "add_nutrition",
          description: "Log nutrition/meal data to the local database",
          inputSchema: {
            type: "object",
            properties: {
              date: { type: "string", description: "ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              name: { type: "string", description: "Name of the meal or food" },
              calories_kcal: { type: "number", description: "Total energy in kilocalories" },
            },
            required: ["date", "calories_kcal"],
          },
        },
        {
          name: "add_sleep_session",
          description: "Log a sleep session to the local database",
          inputSchema: {
            type: "object",
            properties: {
              startDate: { type: "string", description: "Start ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              endDate: { type: "string", description: "End ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              notes: { type: "string", description: "Notes about the sleep" },
            },
            required: ["startDate", "endDate"],
          },
        },
      ],
    }));

    this.server.setRequestHandler(CallToolRequestSchema, async (request) => {
      const db = await this.getDb();

      switch (request.params.name) {
        case "list_available_data_types": {
          const tables = await db.all("SELECT name FROM sqlite_master WHERE type='table' AND name LIKE '%_record'");
          return {
            content: [
              {
                type: "text",
                text: `Available data types:\n${tables.map((t: any) => t.name).join("\n")}`,
              },
            ],
          };
        }

        case "get_steps": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const startMs = new Date(startDate).getTime();
          const endMs = endDate ? new Date(endDate).getTime() : startMs + 86400000;

          const query = `
            SELECT 
              date(start_time / 1000, 'unixepoch') as day,
              SUM(count) as total_steps
            FROM steps_record
            WHERE start_time >= ? AND start_time < ?
            GROUP BY day
            ORDER BY day
          `;
          
          try {
            const results = await db.all(query, [startMs, endMs]);
            return {
              content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
            };
          } catch (e: any) {
            return {
              content: [{ type: "text", text: `Error querying steps: ${e.message}. Note: You might need to check the table names using list_available_data_types.` }],
              isError: true,
            };
          }
        }

        case "get_heart_rate": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const startMs = new Date(startDate).getTime();
          const endMs = endDate ? new Date(endDate).getTime() : startMs + 86400000;

          const query = `
            SELECT 
              datetime(start_time / 1000, 'unixepoch') as time,
              beats_per_minute
            FROM heart_rate_record
            JOIN heart_rate_samples ON heart_rate_record.id = heart_rate_samples.record_id
            WHERE start_time >= ? AND start_time < ?
            ORDER BY start_time
          `;
          
          try {
            const results = await db.all(query, [startMs, endMs]);
            return {
              content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
            };
          } catch (e: any) {
            return {
              content: [{ type: "text", text: `Error querying heart rate: ${e.message}` }],
              isError: true,
            };
          }
        }

        case "get_sleep_sessions": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const startMs = new Date(startDate).getTime();
          const endMs = endDate ? new Date(endDate).getTime() : startMs + 86400000;

          const query = `
            SELECT 
              datetime(start_time / 1000, 'unixepoch') as start,
              datetime(end_time / 1000, 'unixepoch') as end,
              (end_time - start_time) / 1000 / 60 as duration_minutes,
              notes
            FROM sleep_session_record
            WHERE start_time >= ? AND start_time < ?
            ORDER BY start_time
          `;
          
          try {
            const results = await db.all(query, [startMs, endMs]);
            return {
              content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
            };
          } catch (e: any) {
            return {
              content: [{ type: "text", text: `Error querying sleep: ${e.message}` }],
              isError: true,
            };
          }
        }

        case "add_hydration": {
          const { date, volume_liters } = request.params.arguments as { date: string; volume_liters: number };
          const startMs = new Date(date).getTime();
          
          let syncStatus = "Note: This only modifies the local database backup and does not sync to your Android device.";
          if (ANDROID_BRIDGE_URL) {
            try {
              const res = await fetch(`${ANDROID_BRIDGE_URL}/api/hydration`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ date, volume_liters }),
              });
              if (res.ok) {
                syncStatus = "Successfully synced to Android device via bridge.";
              } else {
                syncStatus = `Failed to sync to Android device (Status: ${res.status}).`;
              }
            } catch (err: any) {
              syncStatus = `Failed to connect to Android bridge: ${err.message}`;
            }
          }
          
          try {
            await db.run("CREATE TABLE IF NOT EXISTS metadata (id INTEGER PRIMARY KEY AUTOINCREMENT, data_origin TEXT)");
            await db.run("CREATE TABLE IF NOT EXISTS hydration_record (id INTEGER PRIMARY KEY AUTOINCREMENT, start_time INTEGER, end_time INTEGER, volume REAL, metadata_id INTEGER)");
            
            const metaResult = await db.run("INSERT INTO metadata (data_origin) VALUES (?)", ["mcp_server"]);
            const metaId = metaResult.lastID;
            
            await db.run(
              "INSERT INTO hydration_record (start_time, end_time, volume, metadata_id) VALUES (?, ?, ?, ?)",
              [startMs, startMs, volume_liters, metaId]
            );
            
            return {
              content: [{ type: "text", text: `Successfully logged ${volume_liters}L of hydration on ${date}. ${syncStatus}` }],
            };
          } catch (e: any) {
            return {
              content: [{ type: "text", text: `Error logging hydration: ${e.message}` }],
              isError: true,
            };
          }
        }

        case "add_nutrition": {
          const { date, name, calories_kcal } = request.params.arguments as { date: string; name?: string; calories_kcal: number };
          const startMs = new Date(date).getTime();
          
          let syncStatus = "Note: This only modifies the local database backup and does not sync to your Android device.";
          if (ANDROID_BRIDGE_URL) {
            try {
              const res = await fetch(`${ANDROID_BRIDGE_URL}/api/nutrition`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ date, name: name || "Meal", calories_kcal }),
              });
              if (res.ok) {
                syncStatus = "Successfully synced to Android device via bridge.";
              } else {
                syncStatus = `Failed to sync to Android device (Status: ${res.status}).`;
              }
            } catch (err: any) {
              syncStatus = `Failed to connect to Android bridge: ${err.message}`;
            }
          }
          
          try {
            await db.run("CREATE TABLE IF NOT EXISTS metadata (id INTEGER PRIMARY KEY AUTOINCREMENT, data_origin TEXT)");
            await db.run("CREATE TABLE IF NOT EXISTS nutrition_record (id INTEGER PRIMARY KEY AUTOINCREMENT, start_time INTEGER, end_time INTEGER, name TEXT, energy REAL, metadata_id INTEGER)");
            
            const metaResult = await db.run("INSERT INTO metadata (data_origin) VALUES (?)", ["mcp_server"]);
            const metaId = metaResult.lastID;
            
            await db.run(
              "INSERT INTO nutrition_record (start_time, end_time, name, energy, metadata_id) VALUES (?, ?, ?, ?, ?)",
              [startMs, startMs, name || "Meal", calories_kcal, metaId]
            );
            
            return {
              content: [{ type: "text", text: `Successfully logged nutrition (${calories_kcal} kcal) on ${date}. ${syncStatus}` }],
            };
          } catch (e: any) {
            return {
              content: [{ type: "text", text: `Error logging nutrition: ${e.message}` }],
              isError: true,
            };
          }
        }

        case "add_sleep_session": {
          const { startDate, endDate, notes } = request.params.arguments as { startDate: string; endDate: string; notes?: string };
          const startMs = new Date(startDate).getTime();
          const endMs = new Date(endDate).getTime();
          
          let syncStatus = "Note: This only modifies the local database backup and does not sync to your Android device.";
          if (ANDROID_BRIDGE_URL) {
            try {
              const res = await fetch(`${ANDROID_BRIDGE_URL}/api/sleep`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ startDate, endDate, notes: notes || "" }),
              });
              if (res.ok) {
                syncStatus = "Successfully synced to Android device via bridge.";
              } else {
                syncStatus = `Failed to sync to Android device (Status: ${res.status}).`;
              }
            } catch (err: any) {
              syncStatus = `Failed to connect to Android bridge: ${err.message}`;
            }
          }
          
          try {
            await db.run("CREATE TABLE IF NOT EXISTS metadata (id INTEGER PRIMARY KEY AUTOINCREMENT, data_origin TEXT)");
            await db.run("CREATE TABLE IF NOT EXISTS sleep_session_record (id INTEGER PRIMARY KEY AUTOINCREMENT, start_time INTEGER, end_time INTEGER, notes TEXT, metadata_id INTEGER)");
            
            const metaResult = await db.run("INSERT INTO metadata (data_origin) VALUES (?)", ["mcp_server"]);
            const metaId = metaResult.lastID;
            
            await db.run(
              "INSERT INTO sleep_session_record (start_time, end_time, notes, metadata_id) VALUES (?, ?, ?, ?)",
              [startMs, endMs, notes || "", metaId]
            );
            
            return {
              content: [{ type: "text", text: `Successfully logged sleep from ${startDate} to ${endDate}. ${syncStatus}` }],
            };
          } catch (e: any) {
            return {
              content: [{ type: "text", text: `Error logging sleep: ${e.message}` }],
              isError: true,
            };
          }
        }

        default:
          throw new McpError(
            ErrorCode.MethodNotFound,
            `Unknown tool: ${request.params.name}`
          );
      }
    });
  }

  async run() {
    const transport = new StdioServerTransport();
    await this.server.connect(transport);
    console.error("Health Connect MCP server running on stdio");
  }

  async close() {
    if (this.db) {
      await this.db.close();
    }
  }
}

const server = new HealthConnectServer();
server.run().catch(console.error);
