import React, { useState } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

function App() {
  const [url, setUrl] = useState('');
  const [title, setTitle] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function handleAnalyze(event) {
    event.preventDefault();
    setLoading(true);
    setError('');
    setTitle('');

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
      setTitle(data.title);
    } catch (err) {
      setError('Unable to analyze product.');
    } finally {
      setLoading(false);
    }
  }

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
          {title && (
            <>
              <span>Result</span>
              <strong>{title}</strong>
            </>
          )}
        </div>
      </section>
    </main>
  );
}

createRoot(document.getElementById('root')).render(<App />);
