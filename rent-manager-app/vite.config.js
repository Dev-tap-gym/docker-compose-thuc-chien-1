import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
    plugins: [react()],
    envPrefix: 'REACT_APP_',
    // sockjs-client expects the Node global object.
    define: { global: 'globalThis' },
    // semantic-ui-css ships a selector that browsers ignore but the minifier rejects.
    css: { lightningcss: { errorRecovery: true } },
    server: { port: 3000 },
    // public/assets already uses /assets, and nginx caches /static.
    build: { outDir: 'build', assetsDir: 'static' },
});
