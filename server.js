import express from 'express';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const webDir = path.join(__dirname, 'web');
const PORT = Number(process.env.PORT) || 3000;
const HOST = '0.0.0.0';

const app = express();

app.disable('x-powered-by');

app.use(
  express.static(webDir, {
    extensions: ['html'],
    setHeaders: (res, filePath) => {
      if (filePath.endsWith('.webmanifest')) {
        res.setHeader('Content-Type', 'application/manifest+json; charset=utf-8');
      }
      res.setHeader('Cache-Control', 'no-cache');
    },
  }),
);

// SPA fallback for extensionless GET routes (Express 4 & 5 compatible)
app.use((req, res, next) => {
  if (req.method === 'GET' && !path.extname(req.path)) {
    res.sendFile(path.join(webDir, 'index.html'));
    return;
  }
  next();
});

app.listen(PORT, HOST, () => {
  console.log(`RitmaFit dev server listening on http://${HOST}:${PORT}`);
});
