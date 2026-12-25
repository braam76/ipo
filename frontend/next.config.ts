import type { NextConfig } from 'next';

const config: NextConfig = {
  output: 'standalone',
  async rewrites() {
    const origin = process.env.API_ORIGIN ?? 'http://127.0.0.1:8084';
    return [{ source: '/api/:path*', destination: `${origin}/api/:path*` }];
  },
};

export default config;
