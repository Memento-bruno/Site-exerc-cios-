// Gera os ícones do app Android (mipmap-*/ic_launcher_foreground.png) a partir de splash.html.
// Uso: node scripts/highlands-logo/gen_android_icon.js android/app/src/main/assets/splash.html android/app/src/main/res
const { chromium } = require('playwright');
const fs = require('fs');
const html = fs.readFileSync(process.argv[2], 'utf8');
const svg = html.slice(html.indexOf('<svg'), html.indexOf('</svg>') + 6)
  .replace('class="hl-logo hl-logo--animated"', '')
  .replace(/<g class="hl-rg-rays"[\s\S]*?<\/g>/, '')
  .replace(/<circle class="hl-rg-shock"[^>]*><\/circle>/, '');
const sizes = { mdpi: 108, hdpi: 162, xhdpi: 216, xxhdpi: 324, xxxhdpi: 432 };
(async () => {
  const b = await chromium.launch();
  for (const [d, px] of Object.entries(sizes)) {
    const p = await b.newPage({ viewport: { width: px, height: px }, deviceScaleFactor: 1 });
    const logo = Math.round(px * 0.54);
    await p.setContent(`<html><body style="margin:0;background:transparent;display:flex;align-items:center;justify-content:center;width:${px}px;height:${px}px">
      <div style="width:${logo}px">${svg.replace('<svg', '<svg width="100%"')}</div></body></html>`);
    const dir = `${process.argv[3]}/mipmap-${d}`;
    fs.mkdirSync(dir, { recursive: true });
    await p.screenshot({ path: `${dir}/ic_launcher_foreground.png`, omitBackground: true });
    await p.close();
  }
  await b.close();
})();
