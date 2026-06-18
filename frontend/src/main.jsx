import React, { useState } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

function App() {
  const [url, setUrl] = useState('');
  const [result, setResult] = useState(null);
  const [manualTitle, setManualTitle] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function handleAnalyze(event) {
    event.preventDefault();
    setLoading(true);
    setError('');
    setResult(null);
    setManualTitle('');

    try {
      const response = await fetch('http://localhost:8080/api/product/analyze', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ url }),
      });

      if (!response.ok) {
        throw new Error('Analyze request failed');
      }

      const data = await response.json();
      setResult(data);
    } catch (err) {
      setError('Unable to analyze product.');
    } finally {
      setLoading(false);
    }
  }

  const manualRequired = result?.title === 'MANUAL_REQUIRED';

  return (
    <main className="page">
      <section className="panel">
        <h1>Sourcing Engine</h1>
        <form className="analyze-form" onSubmit={handleAnalyze}>
          <label htmlFor="product-url">Product URL</label>
          <div className="input-row">
            <input
              id="product-url"
              type="url"
              value={url}
              onChange={(event) => setUrl(event.target.value)}
              placeholder="https://www.coupang.com/..."
              required
            />
            <button type="submit" disabled={loading}>
              {loading ? 'Analyzing...' : 'Analyze'}
            </button>
          </div>
        </form>
        <div className="result-area" aria-live="polite">
          {error && <p className="error">{error}</p>}
          {result && (
            <>
              <span>Result</span>
              <strong>{result.title}</strong>
              <dl className="result-details">
                {result.productId && (
                  <>
                    <dt>Product ID</dt>
                    <dd>{result.productId}</dd>
                  </>
                )}
                {result.itemId && (
                  <>
                    <dt>Item ID</dt>
                    <dd>{result.itemId}</dd>
                  </>
                )}
                {result.normalizedUrl && (
                  <>
                    <dt>Normalized URL</dt>
                    <dd>{result.normalizedUrl}</dd>
                  </>
                )}
                {result.statusCode && (
                  <>
                    <dt>Status</dt>
                    <dd>{result.statusCode}</dd>
                  </>
                )}
                {result.source && (
                  <>
                    <dt>Source</dt>
                    <dd>{result.source}</dd>
                  </>
                )}
                {result.message && (
                  <>
                    <dt>Message</dt>
                    <dd>{result.message}</dd>
                  </>
                )}
              </dl>
              {manualRequired && (
                <div className="manual-title">
                  <label htmlFor="manual-title">Title</label>
                  <input
                    id="manual-title"
                    type="text"
                    value={manualTitle}
                    onChange={(event) => setManualTitle(event.target.value)}
                    placeholder="Enter product title manually"
                  />
                </div>
              )}
            </>
          )}
        </div>
      </section>
    </main>
  );
}

createRoot(document.getElementById('root')).render(<App />);
