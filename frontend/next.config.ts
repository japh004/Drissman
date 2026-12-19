import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Requis par frontend/Dockerfile (copie de .next/standalone).
  output: "standalone",
  images: {
    remotePatterns: [
      {
        protocol: 'https',
        hostname: '**',
      },
      {
        protocol: 'http',
        hostname: 'localhost',
        port: '8080',
        pathname: '/api/images/**',
      },
    ],
  },
};

export default nextConfig;
