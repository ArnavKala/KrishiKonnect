import React, { useState, useRef, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bot, Send, X, Sprout, MessageCircle, ExternalLink, CheckCircle2 } from 'lucide-react';
import './AgriChatbot.css';

const API = import.meta.env.VITE_API_BASE_URL || '';

const QUICK_QUESTIONS = [
  'What government schemes are available?',
  'Tell me about PM-KISAN scheme',
  'How can I check crop prices?',
  'How does soil advisory work?'
];

function findMatchingCrops(crops, questionLower) {
  const queryWords = new Set(questionLower.split(/[^a-z0-9]+/).filter(Boolean));
  return crops.filter((crop) => {
    const fullName = (crop.nameEn || '').toLowerCase();
    if (fullName && questionLower.includes(fullName)) {
      return true;
    }
    const tokens = [
      ...fullName.split(/[^a-z0-9]+/),
      ...(crop.id || '').toLowerCase().split(/[^a-z0-9]+/)
    ].filter((token) => token.length >= 3);
    return tokens.some((token) => queryWords.has(token));
  });
}

function formatDocumentLabel(doc) {
  return doc
    .replace(/_/g, ' ')
    .replace(/([a-z])([A-Z])/g, '$1 $2')
    .trim();
}

function parseSteps(stepsText) {
  if (!stepsText) return [];
  const parts = stepsText
    .split(/(?:^|\s+)\d+\.\s+/)
    .map((step) => step.trim())
    .filter(Boolean);
  return parts.length > 0 ? parts : [stepsText];
}

function parseDocuments(rawDocs) {
  if (!rawDocs) return [];
  return rawDocs
    .split(',')
    .map((doc) => formatDocumentLabel(doc))
    .filter(Boolean);
}

export default function AgriChatbot() {
  const navigate = useNavigate();

  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);

  const [messages, setMessages] = useState([
    {
      role: 'bot',
      text: 'Namaste! Welcome to AgriAssist. 🌱 I can help you with crop prices, soil advisory, and government schemes.',
      card: {
        type: 'guide',
        title: 'How I can help',
        items: [
          { label: 'Government Schemes', detail: 'Ask about PM-KISAN, PMFBY, KCC loans, or subsidies.' },
          { label: 'Crop Prices', detail: 'Ask for live Karnataka APMC rates like Tomato or Paddy.' },
          { label: 'Soil Advisory', detail: 'Learn how to scan cards or enter NPK values.' }
        ]
      }
    }
  ]);

  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, loading]);

  const addBotMessage = (text, action = null, card = null) => {
    setMessages((prev) => [
      ...prev,
      { role: 'bot', text, action, card }
    ]);
  };

  const getReply = async (question) => {
    const q = question.toLowerCase();

    // Government scheme questions: reuse existing RAG API
    if (
      q.includes('scheme') ||
      q.includes('subsidy') ||
      q.includes('pm-kisan') ||
      q.includes('pm kisan') ||
      q.includes('pmfby') ||
      q.includes('yojana') ||
      q.includes('insurance') ||
      q.includes('krishi') ||
      q.includes('loan') ||
      q.includes('kcc')
    ) {
      try {
        const response = await fetch(`${API}/api/schemes/rag`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            query: question,
            state: '',
            language: 'en'
          })
        });

        if (!response.ok) throw new Error('Scheme API error');

        const data = await response.json();
        const sources = Array.isArray(data.sources) ? data.sources : [];

        if (data.mode === 'overview' && sources.length > 0) {
          return {
            text: 'Here are the flagship schemes available for farmers. Tap any scheme below for full eligibility and application steps:',
            card: {
              type: 'scheme-list',
              schemes: sources
            },
            action: {
              label: 'Open Eligible Government Schemes',
              path: '/scheme-advisor'
            }
          };
        }

        if (sources.length > 0 && sources[0].title) {
          const top = sources[0];
          return {
            text: '',
            card: {
              type: 'scheme',
              scheme: top,
              docs: parseDocuments(top.requiredDocuments),
              steps: parseSteps(top.applicationSteps),
              related: sources.slice(1)
            },
            action: {
              label: 'Open Eligible Government Schemes',
              path: '/scheme-advisor'
            }
          };
        }

        return {
          text: data.answer || 'No scheme information found.',
          action: {
            label: 'Open Eligible Government Schemes',
            path: '/scheme-advisor'
          }
        };
      } catch {
        return {
          text: 'I could not connect to the scheme database. Please try again or open Eligible Government Schemes.',
          action: {
            label: 'Open Eligible Government Schemes',
            path: '/scheme-advisor'
          }
        };
      }
    }

    // Live crop price questions: reuse existing prices API
    if (
      q.includes('price') ||
      q.includes('rate') ||
      q.includes('market') ||
      q.includes('mandi')
    ) {
      try {
        const response = await fetch(`${API}/api/prices/crops`);
        if (!response.ok) throw new Error('Price API error');

        const crops = await response.json();
        const matched = Array.isArray(crops) ? findMatchingCrops(crops, q) : [];

        if (matched.length > 0) {
          const crop = matched[0];
          const cleanUnit = crop.unit ? crop.unit.replace(/^₹\s*/, '').trim() : 'Quintal';

          return {
            text: '',
            card: {
              type: 'price',
              crop: {
                ...crop,
                cleanUnit
              }
            },
            action: {
              label: 'View all crop prices',
              path: '/market-price'
            }
          };
        }

        const availableItems = Array.isArray(crops)
          ? crops.slice(0, 5).map((c) => ({
              label: (c.nameEn || '').split('(')[0].trim(),
              detail: `₹${Number(c.todayPrice).toLocaleString('en-IN', { maximumFractionDigits: 2 })} • ${c.marketEn || 'APMC'}`
            }))
          : [];

        return {
          text: 'Mention any tracked crop name (e.g. "Tomato price" or "Paddy price"). Today’s highlights:',
          card: availableItems.length > 0
            ? { type: 'guide', title: 'Live APMC Crops', items: availableItems }
            : null,
          action: {
            label: 'Open Market Prices',
            path: '/market-price'
          }
        };
      } catch {
        return {
          text: 'The market price service is currently unavailable. Please check your backend connection.',
          action: {
            label: 'Open Market Prices',
            path: '/market-price'
          }
        };
      }
    }

    // Soil advisory
    if (
      q.includes('soil') ||
      q.includes('fertilizer') ||
      q.includes('fertiliser') ||
      q.includes('ocr') ||
      q.includes('nutrient')
    ) {
      return {
        text: 'Soil Advisory evaluates Karnataka soil health parameters and recommends suitable crops.',
        card: {
          type: 'guide',
          title: 'Two Ways to Analyze Soil',
          items: [
            { label: 'Upload Soil Health Card', detail: 'Supports PDF, image, or text cards for automatic extraction.' },
            { label: 'Manual Nutrient Entry', detail: 'Click any nutrient card to type pH, N, P, K, OC, or micronutrients.' },
            { label: 'Karnataka Validation', detail: 'Out-of-dataset values are flagged with range warnings before prediction.' }
          ]
        },
        action: {
          label: 'Open Soil Advisory',
          path: '/soil-advisory'
        }
      };
    }

    // Website help
    if (
      q.includes('start') ||
      q.includes('help') ||
      q.includes('website') ||
      q.includes('feature') ||
      q.includes('how to')
    ) {
      return {
        text: 'Here is what you can explore on AgriAssist:',
        card: {
          type: 'guide',
          title: 'Platform Features',
          items: [
            { label: 'Market Price', detail: 'Live APMC prices, 7-day trends, and forecast signals.' },
            { label: 'Soil Advisory', detail: 'OCR card scan or manual NPK entry for crop recommendations.' },
            { label: 'Eligible Government Schemes', detail: 'Personalized scheme eligibility and document checklist.' }
          ]
        },
        action: {
          label: 'Go to Home',
          path: '/'
        }
      };
    }

    return {
      text: 'I can help with crop market prices, government schemes, soil advisory, and platform navigation.',
      card: {
        type: 'guide',
        title: 'Try asking',
        items: [
          { label: 'Schemes', detail: '"Tell me about PM-KISAN scheme"' },
          { label: 'Prices', detail: '"What is the tomato price?"' },
          { label: 'Soil', detail: '"How does soil advisory work?"' }
        ]
      }
    };
  };

  const sendMessage = async (text = input) => {
    const question = text.trim();
    if (!question || loading) return;

    setMessages((prev) => [
      ...prev,
      { role: 'user', text: question }
    ]);

    setInput('');
    setLoading(true);

    try {
      const result = await getReply(question);
      addBotMessage(result.text, result.action, result.card);
    } catch {
      addBotMessage('Sorry, something went wrong. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const renderCard = (card) => {
    if (!card) return null;

    if (card.type === 'scheme') {
      const { scheme, docs, steps, related } = card;
      return (
        <div className="agri-card-structured">
          <div className="agri-card-top">
            <h4 className="agri-card-title">{scheme.title}</h4>
            {scheme.level && <span className="agri-badge">{scheme.level}</span>}
          </div>

          {scheme.benefitAmount && (
            <div className="agri-benefit-box">
              <span className="agri-section-label">Benefit</span>
              <strong>{scheme.benefitAmount}</strong>
            </div>
          )}

          {scheme.eligibility && (
            <div className="agri-section">
              <span className="agri-section-label">Eligibility</span>
              <p className="agri-section-text">{scheme.eligibility}</p>
            </div>
          )}

          {docs.length > 0 && (
            <div className="agri-section">
              <span className="agri-section-label">Required Documents</span>
              <div className="agri-doc-chips">
                {docs.map((doc, idx) => (
                  <span key={idx} className="agri-doc-chip">
                    <CheckCircle2 size={11} />
                    {doc}
                  </span>
                ))}
              </div>
            </div>
          )}

          {steps.length > 0 && (
            <div className="agri-section">
              <span className="agri-section-label">How to Apply</span>
              <ol className="agri-steps-list">
                {steps.map((step, idx) => (
                  <li key={idx}>{step}</li>
                ))}
              </ol>
            </div>
          )}

          {scheme.applyUrl && (
            <a
              className="agri-portal-link"
              href={scheme.applyUrl}
              target="_blank"
              rel="noopener noreferrer"
            >
              <span>Official Application Portal</span>
              <ExternalLink size={12} />
            </a>
          )}

          {related && related.length > 0 && (
            <div className="agri-related">
              <span className="agri-section-label">Also related</span>
              <div className="agri-related-chips">
                {related.map((item) => (
                  <button
                    key={item.schemeCode || item.title}
                    type="button"
                    className="agri-related-chip"
                    onClick={() => sendMessage(`Tell me about ${item.title} scheme`)}
                  >
                    {item.title}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      );
    }

    if (card.type === 'scheme-list') {
      return (
        <div className="agri-scheme-list">
          {card.schemes.map((item) => (
            <button
              key={item.schemeCode || item.title}
              type="button"
              className="agri-scheme-item"
              onClick={() => sendMessage(`Tell me about ${item.title} scheme`)}
            >
              <div className="agri-scheme-item-title">{item.title}</div>
              {item.benefitAmount && (
                <div className="agri-scheme-item-benefit">{item.benefitAmount}</div>
              )}
              {item.shortSummary && (
                <div className="agri-scheme-item-summary">{item.shortSummary}</div>
              )}
            </button>
          ))}
        </div>
      );
    }

    if (card.type === 'price') {
      const { crop } = card;
      const changeVal = Number(crop.change || 0);
      const changePrefix = changeVal > 0 ? '+' : '';
      return (
        <div className="agri-card-structured">
          <div className="agri-card-top">
            <h4 className="agri-card-title">{crop.nameEn}</h4>
            {crop.marketEn && <span className="agri-badge">{crop.marketEn}</span>}
          </div>

          <div className="agri-price-hero">
            <div>
              <span className="agri-section-label">Today&apos;s Price</span>
              <div className="agri-price-value">
                ₹{Number(crop.todayPrice).toLocaleString('en-IN', { maximumFractionDigits: 2 })}
                <span className="agri-price-unit"> / {crop.cleanUnit}</span>
              </div>
            </div>
            {crop.change !== undefined && (
              <span className={`agri-price-change ${changeVal >= 0 ? 'up' : 'down'}`}>
                {changePrefix}{changeVal.toFixed(2)}%
              </span>
            )}
          </div>

          {crop.minPrice !== undefined && crop.maxPrice !== undefined && (
            <div className="agri-price-meta">
              7-day range: ₹{Number(crop.minPrice).toLocaleString('en-IN', { maximumFractionDigits: 2 })} – ₹{Number(crop.maxPrice).toLocaleString('en-IN', { maximumFractionDigits: 2 })}
            </div>
          )}
        </div>
      );
    }

    if (card.type === 'guide') {
      return (
        <div className="agri-guide-box">
          {card.title && <div className="agri-section-label">{card.title}</div>}
          <ul className="agri-guide-list">
            {card.items.map((item, idx) => (
              <li key={idx}>
                <strong>{item.label}:</strong> {item.detail}
              </li>
            ))}
          </ul>
        </div>
      );
    }

    return null;
  };

  return (
    <div className="agri-chatbot">
      {open && (
        <section className="agri-chat-window" aria-label="AgriAssist AI Chatbot">
          <header className="agri-chat-header">
            <div className="agri-chat-avatar">
              <Sprout size={23} />
            </div>

            <div className="agri-chat-heading">
              <h3>AgriAssist AI</h3>
              <span>Farmer Support Assistant</span>
              <small>● Online</small>
            </div>

            <button
              type="button"
              className="agri-close"
              onClick={() => setOpen(false)}
              aria-label="Close AgriAssist chatbot"
            >
              <X size={20} />
            </button>
          </header>

          <div className="agri-chat-messages">
            <div className="agri-date-label">
              YOUR AGRICULTURE ASSISTANT
            </div>

            {messages.map((message, index) => (
              <div
                key={index}
                className={`agri-message ${message.role}`}
              >
                {message.role === 'bot' && (
                  <span className="agri-bot-icon">
                    <Bot size={17} />
                  </span>
                )}

                <div className="agri-message-content">
                  {message.text && <p>{message.text}</p>}
                  {message.role === 'bot' && renderCard(message.card)}

                  {message.action && (
                    <button
                      type="button"
                      className="agri-action"
                      onClick={() => {
                        navigate(message.action.path);
                        setOpen(false);
                      }}
                    >
                      {message.action.label} →
                    </button>
                  )}
                </div>
              </div>
            ))}

            {loading && (
              <div className="agri-typing">
                AgriAssist is thinking...
              </div>
            )}

            {messages.length === 1 && (
              <div className="agri-quick-questions">
                <span>Suggested questions</span>

                {QUICK_QUESTIONS.map((question, index) => (
                  <button
                    key={index}
                    type="button"
                    onClick={() => sendMessage(question)}
                  >
                    {question}
                  </button>
                ))}
              </div>
            )}

            <div ref={bottomRef} />
          </div>

          <form
            className="agri-chat-input"
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage();
            }}
          >
            <input
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask about farming..."
            />

            <button
              type="submit"
              disabled={!input.trim() || loading}
              aria-label="Send message"
            >
              <Send size={19} />
            </button>
          </form>

          <div className="agri-chat-footer">
            Powered by AgriAssist
          </div>
        </section>
      )}

      <button
        type="button"
        className="agri-chat-fab"
        onClick={() => setOpen((prev) => !prev)}
        aria-label="Open AgriAssist chatbot"
      >
        {open ? <X size={26} /> : <MessageCircle size={27} />}
      </button>
    </div>
  );
}
