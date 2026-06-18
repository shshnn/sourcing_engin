const express = require('express');
const fs = require('fs/promises');
const path = require('path');
const { chromium } = require('playwright');

const app = express();
const port = Number(process.env.PORT || 4000);

app.use(express.json());

app.post('/extract', async (req, res) => {
  const { url } = req.body || {};

  if (!url || typeof url !== 'string') {
    return res.json({ title: 'TITLE_NOT_FOUND' });
  }

  let browser;

  try {
    const normalizedUrl = normalizeCoupangUrl(url);

    browser = await chromium.launch({
      headless: false,
      channel: 'chrome',
      args: ['--start-maximized'],
    });
    const page = await browser.newPage({
      viewport: null,
      locale: 'ko-KR',
      timezoneId: 'Asia/Seoul',
      userAgent:
        'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36',
    });

    await page.goto(normalizedUrl, {
      waitUntil: 'networkidle',
      timeout: 45000,
    });

    const debugDir = path.resolve(process.cwd(), 'debug');
    await fs.mkdir(debugDir, { recursive: true });
    await page.screenshot({ path: path.join(debugDir, 'coupang.png'), fullPage: true });

    const title = await page.title();
    const finalUrl = page.url();

    console.log(`page.title(): ${title}`);
    console.log(`normalized URL: ${normalizedUrl}`);
    console.log(`final URL: ${finalUrl}`);

    return res.json({
      title: title || 'TITLE_NOT_FOUND',
      normalizedUrl,
      finalUrl,
    });
  } catch (error) {
    return res.json({ title: 'TITLE_NOT_FOUND' });
  } finally {
    if (browser) {
      await browser.close();
    }
  }
});

function normalizeCoupangUrl(rawUrl) {
  const url = new URL(rawUrl);

  if (!isCoupangHost(url.hostname)) {
    return rawUrl;
  }

  const productId = extractProductId(url.pathname);
  if (!productId) {
    return rawUrl;
  }

  const normalized = new URL(`${url.protocol}//${url.hostname}/vp/products/${productId}`);
  const itemId = url.searchParams.get('itemId');
  if (itemId) {
    normalized.searchParams.set('itemId', itemId);
  }

  return normalized.toString();
}

function isCoupangHost(hostname) {
  return hostname === 'coupang.com' || hostname.endsWith('.coupang.com');
}

function extractProductId(pathname) {
  const match = pathname.match(/\/vp\/products\/([^/?#]+)/);
  return match?.[1] || '';
}

app.listen(port, () => {
  console.log(`crawler service listening on http://localhost:${port}`);
});
