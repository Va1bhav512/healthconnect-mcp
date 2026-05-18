#!/usr/bin/env node
import { Server } from "@modelcontextprotocol/sdk/server/index.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import {
  CallToolRequestSchema,
  ErrorCode,
  ListToolsRequestSchema,
  McpError,
} from "@modelcontextprotocol/sdk/types.js";

const ANDROID_BRIDGE_URL = process.env.ANDROID_BRIDGE_URL;

class HealthConnectServer {
  private server: Server;

  constructor() {
    this.server = new Server(
      {
        name: "healthconnect-mcp",
        version: "2.0.0",
      },
      {
        capabilities: {
          tools: {},
        },
      }
    );

    if (!ANDROID_BRIDGE_URL) {
        console.error("Warning: ANDROID_BRIDGE_URL is not set. Tools will fail.");
    }

    this.setupToolHandlers();
    
    // Error handling
    this.server.onerror = (error) => console.error("[MCP Error]", error);
    process.on("SIGINT", async () => {
      await this.close();
      process.exit(0);
    });
  }

  private async bridgeFetch(path: string, options: RequestInit = {}) {
    if (!ANDROID_BRIDGE_URL) {
        throw new McpError(
            ErrorCode.InvalidRequest,
            "ANDROID_BRIDGE_URL environment variable is not set. This server requires the Android Bridge app to be running on your phone."
        );
    }

    const url = `${ANDROID_BRIDGE_URL.replace(/\/$/, "")}${path}`;
    try {
        const response = await fetch(url, options);
        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(`Bridge responded with ${response.status}: ${errorText}`);
        }
        return await response.json();
    } catch (error: any) {
        throw new McpError(
            ErrorCode.InternalError,
            `Failed to connect to Android Bridge at ${url}: ${error.message}`
        );
    }
  }

  private setupToolHandlers() {
    this.server.setRequestHandler(ListToolsRequestSchema, async () => ({
      tools: [
        {
          name: "get_steps",
          description: "Get step counts within a date range (directly from Android device)",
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
          description: "Get heart rate measurements within a date range (directly from Android device)",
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
          description: "Get sleep sessions within a date range (directly from Android device)",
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
          name: "add_hydration",
          description: "Log hydration data directly to your Android device",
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
          description: "Log nutrition/meal data directly to your Android device",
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
          description: "Log a sleep session directly to your Android device",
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
      switch (request.params.name) {
        case "get_steps": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);
          
          const results = await this.bridgeFetch(`/api/steps?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_heart_rate": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);
          
          const results = await this.bridgeFetch(`/api/heart_rate?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_sleep_sessions": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);
          
          const results = await this.bridgeFetch(`/api/sleep?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "add_hydration": {
          const { date, volume_liters } = request.params.arguments as { date: string; volume_liters: number };
          await this.bridgeFetch("/api/hydration", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date, volume_liters }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged ${volume_liters}L of hydration on ${date} to Android device.` }],
          };
        }

        case "add_nutrition": {
          const { date, name, calories_kcal } = request.params.arguments as { date: string; name?: string; calories_kcal: number };
          await this.bridgeFetch("/api/nutrition", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date, name: name || "Meal", calories_kcal }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged nutrition (${calories_kcal} kcal) on ${date} to Android device.` }],
          };
        }

        case "add_sleep_session": {
          const { startDate, endDate, notes } = request.params.arguments as { startDate: string; endDate: string; notes?: string };
          await this.bridgeFetch("/api/sleep", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ startDate, endDate, notes: notes || "" }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged sleep from ${startDate} to ${endDate} to Android device.` }],
          };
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
    console.error("Health Connect MCP server running on stdio (Bridge-only mode)");
  }

  async close() {
    // No-op
  }
}

const server = new HealthConnectServer();
server.run().catch(console.error);
