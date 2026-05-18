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
          name: "get_heart_points",
          description: "Get heart points within a date range (estimated from move minutes/exercise sessions)",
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
          name: "get_energy_expended",
          description: "Get energy expended measurements within a date range",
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
          name: "get_distance",
          description: "Get distance measurements within a date range",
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
          name: "get_move_minutes",
          description: "Get move minutes within a date range",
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
          name: "get_speed",
          description: "Get speed measurements within a date range",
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
          name: "get_weight",
          description: "Get weight measurements within a date range",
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
          name: "add_weight",
          description: "Log a weight measurement directly to your Android device",
          inputSchema: {
            type: "object",
            properties: {
              date: { type: "string", description: "ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              kilograms: { type: "number", description: "Weight in kilograms" },
            },
            required: ["date", "kilograms"],
          },
        },
        {
          name: "get_height",
          description: "Get height measurements within a date range",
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
          name: "add_height",
          description: "Log a height measurement directly to your Android device",
          inputSchema: {
            type: "object",
            properties: {
              date: { type: "string", description: "ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              meters: { type: "number", description: "Height in meters" },
            },
            required: ["date", "meters"],
          },
        },
        {
          name: "add_heart_rate",
          description: "Log a heart rate measurement directly to your Android device",
          inputSchema: {
            type: "object",
            properties: {
              date: { type: "string", description: "ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              beats_per_minute: { type: "number", description: "Heart rate in BPM" },
            },
            required: ["date", "beats_per_minute"],
          },
        },
        {
          name: "get_calories_consumed",
          description: "Get calories consumed/nutrition within a date range",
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
          name: "get_hydration",
          description: "Get hydration measurements within a date range",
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
          name: "add_calories_consumed",
          description: "Log calories consumed directly to your Android device",
          inputSchema: {
            type: "object",
            properties: {
              date: { type: "string", description: "ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              name: { type: "string", description: "Meal name" },
              calories_kcal: { type: "number", description: "Calories in kilocalories" },
            },
            required: ["date", "calories_kcal"],
          },
        },
        {
          name: "add_energy_expended",
          description: "Log energy expended directly to your Android device",
          inputSchema: {
            type: "object",
            properties: {
              date: { type: "string", description: "ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              calories_kcal: { type: "number", description: "Energy in kilocalories" },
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
        {
          name: "get_sleep_duration",
          description: "Get sleep duration sessions within a date range",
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
          name: "add_sleep_duration",
          description: "Log a sleep duration session directly to your Android device",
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
        {
          name: "get_bedtime_schedule",
          description: "Get bedtime schedule entries within a date range",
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
          name: "add_bedtime_schedule",
          description: "Log a bedtime schedule entry directly to your Android device",
          inputSchema: {
            type: "object",
            properties: {
              startDate: { type: "string", description: "Start ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              endDate: { type: "string", description: "End ISO date and time (YYYY-MM-DDTHH:mm:ss)" },
              notes: { type: "string", description: "Notes about bedtime schedule" },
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

        case "get_heart_points": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/heart_points?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_energy_expended": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/energy_expended?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_distance": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/distance?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_move_minutes": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/move_minutes?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_speed": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/speed?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_weight": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/weight?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_height": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/height?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_calories_consumed": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/calories_consumed?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "get_hydration": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/hydration?${params.toString()}`);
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

        case "add_calories_consumed": {
          const { date, name, calories_kcal } = request.params.arguments as { date: string; name?: string; calories_kcal: number };
          await this.bridgeFetch("/api/nutrition", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date, name: name || "Meal", calories_kcal }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged calories consumed (${calories_kcal} kcal) on ${date} to Android device.` }],
          };
        }

        case "add_energy_expended": {
          const { date, calories_kcal } = request.params.arguments as { date: string; calories_kcal: number };
          await this.bridgeFetch("/api/energy_expended", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date, calories_kcal }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged ${calories_kcal} kcal energy expended on ${date} to Android device.` }],
          };
        }

        case "add_weight": {
          const { date, kilograms } = request.params.arguments as { date: string; kilograms: number };
          await this.bridgeFetch("/api/weight", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date, kilograms }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged weight (${kilograms} kg) on ${date} to Android device.` }],
          };
        }

        case "add_height": {
          const { date, meters } = request.params.arguments as { date: string; meters: number };
          await this.bridgeFetch("/api/height", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date, meters }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged height (${meters} m) on ${date} to Android device.` }],
          };
        }

        case "add_heart_rate": {
          const { date, beats_per_minute } = request.params.arguments as { date: string; beats_per_minute: number };
          await this.bridgeFetch("/api/heart_rate", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date, beats_per_minute }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged heart rate (${beats_per_minute} bpm) on ${date} to Android device.` }],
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

        case "get_sleep_duration": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/sleep_duration?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "add_sleep_duration": {
          const { startDate, endDate, notes } = request.params.arguments as { startDate: string; endDate: string; notes?: string };
          await this.bridgeFetch("/api/sleep_duration", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ startDate, endDate, notes: notes || "" }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged sleep duration from ${startDate} to ${endDate} to Android device.` }],
          };
        }

        case "get_bedtime_schedule": {
          const { startDate, endDate } = request.params.arguments as { startDate: string; endDate?: string };
          const params = new URLSearchParams({ startDate });
          if (endDate) params.append("endDate", endDate);

          const results = await this.bridgeFetch(`/api/bedtime_schedule?${params.toString()}`);
          return {
            content: [{ type: "text", text: JSON.stringify(results, null, 2) }],
          };
        }

        case "add_bedtime_schedule": {
          const { startDate, endDate, notes } = request.params.arguments as { startDate: string; endDate: string; notes?: string };
          await this.bridgeFetch("/api/bedtime_schedule", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ startDate, endDate, notes: notes || "" }),
          });
          return {
            content: [{ type: "text", text: `Successfully logged bedtime schedule from ${startDate} to ${endDate} to Android device.` }],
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
