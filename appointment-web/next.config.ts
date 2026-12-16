import type { NextConfig } from "next";

// Backend base URL (appointment-api). See ADR 0003: the browser only talks to this
// app's origin, and /api/* is forwarded to the backend, so no CORS setup is needed and
// the admin session cookie stays first-party.
const apiBaseUrl = process.env.API_BASE_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${apiBaseUrl}/api/:path*` }];
  },
  cacheComponents: true,
  partialPrefetching: true,
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
