import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// base muss dem öffentlichen URL-Pfad entsprechen (quarkus.http.root-path),
// damit Browser-Assets unter /betriebskostenabrechnung/... ankommen.
// Quinoa leitet denselben Pfad an Vite weiter (direct-forwarding).
export default defineConfig({
  base: "/betriebskostenabrechnung/",
  plugins: [react()],
  server: {
    // Quinoa/WebClient spricht 127.0.0.1 an; ohne host hängt der Proxy (Vite nur auf [::1]).
    host: "127.0.0.1",
    port: 5173,
    strictPort: true,
    // Nur für standalone `npm run dev`. Unter Quinoa darf dieser Proxy nicht greifen:
    // Quinoa→Vite→Quarkus→Vite erzeugt sonst eine Request-Schleife auf /api.
    // Deshalb API-Pfade in Quinoa als ignored-path-prefixes ausschließen.
    proxy: {
      "/betriebskostenabrechnung/api": {
        target: "http://127.0.0.1:29215",
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: "dist",
    emptyOutDir: true
  }
});
