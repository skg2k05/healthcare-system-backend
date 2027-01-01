import process from "node:process";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const host = process.env.CLINIC_WEB_HOST;
const target = process.env.CLINIC_API_URL || "http://127.0.0.1:8081";

export default defineConfig({
  plugins: [react()],
  server: {
    allowedHosts: host ? [host] : [],
    hmr: host ? { host, protocol: "wss", clientPort: 443 } : undefined,
    proxy: {
      "/api": target,
      "/v3/api-docs": target,
      "/swagger-ui": target,
    },
  },
});
