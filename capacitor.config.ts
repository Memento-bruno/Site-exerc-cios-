import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'br.com.fullsterkur.app',
  appName: 'Fullsterkur',
  webDir: 'dist',
  server: { androidScheme: 'https' },
};

export default config;
