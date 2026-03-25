import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/agent": "http://localhost:8080",
      "/tasks": "http://localhost:8080",
      "/sessions": "http://localhost:8080",
      "/memory": "http://localhost:8080"
    }
  }
});
