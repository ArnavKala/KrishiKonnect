import React, { useState, useEffect, useRef } from 'react';
import { Bot, Send, ExternalLink, Sparkles, MessageSquare, X } from 'lucide-react';
import { GOVERNMENT_SCHEMES } from '../data/schemesData';
import { useLanguage } from '../context/LanguageContext';

const PROMPT_KEYS = ['ragPrompt1', 'ragPrompt2', 'ragPrompt3', 'ragPrompt4'];

const ENGLISH_PROMPTS = {
  ragPrompt1: 'What documents do I need for Krishi Bhagya Yojana?',
  ragPrompt2: 'Which schemes offer solar water pump subsidy?',
  ragPrompt3: 'How much premium for PMFBY crop insurance?',
  ragPrompt4: 'Schemes for women farmers or SHG groups'
};

function localRagSearch(question, profile) {
  const tokens = question
    .toLowerCase()
    .replace(/[^a-z0-9\s]/g, ' ')
    .split(/\s+/)
    .filter((w) => w.length > 2);

  const scored = GOVERNMENT_SCHEMES.map((s) => {
    const haystack = [
      s.title,
      s.category,
      s.level,
      s.allowedStates,
      s.shortSummary,
      s.benefitAmount,
      s.requiredDocuments,
      s.applicationSteps,
      s.fullEligibilityText
    ]
      .filter(Boolean)
      .join(' ')
      .toLowerCase();

    let hits = 0;
    for (const tok of tokens) {
      if (haystack.includes(tok)) hits += 1;
    }
    if (profile?.state && (s.allowedStates || '').toLowerCase().includes(profile.state.toLowerCase())) {
      hits += 0.5;
    }
    if ((s.title || '').toLowerCase().includes(question.toLowerCase())) {
      hits += 3;
    }
    return { scheme: s, score: hits };
  })
    .filter((item) => item.score > 0)
    .sort((a, b) => b.score - a.score)
    .slice(0, 3);

  if (scored.length === 0) {
    return {
      answer:
        'No exact scheme match was found for that phrasing. Try keywords like "PM-KISAN", "solar pump", "drip irrigation", "crop insurance", "loan", or your state name.',
      sources: []
    };
  }

  const top = scored[0].scheme;
  const answer =
    `Top match: ${top.title} (${top.level}, ${top.benefitAmount || 'See portal'}). ` +
    `${top.fullEligibilityText || top.shortSummary} ` +
    (top.requiredDocuments ? `Required documents: ${top.requiredDocuments}. ` : '') +
    (top.applicationSteps ? `How to apply: ${top.applicationSteps}` : '');

  return {
    answer,
    sources: scored.map((item) => ({
      schemeCode: item.scheme.schemeCode,
      title: item.scheme.title,
      applyUrl: item.scheme.applyUrl,
      benefitAmount: item.scheme.benefitAmount
    }))
  };
}

export default function SchemeRagAssistant({ profile, isOpen, onToggle }) {
  const { language, t, translateText, translateTexts } = useLanguage();
  const [query, setQuery] = useState('');
  const [lastAskedText, setLastAskedText] = useState('');
  const [loading, setLoading] = useState(false);
  const [rawResponse, setRawResponse] = useState(null);
  const [displayResponse, setDisplayResponse] = useState(null);
  const chatBodyRef = useRef(null);

  useEffect(() => {
    let active = true;
    if (!rawResponse || language === 'en') {
      return;
    }
    (async () => {
      const titles = (rawResponse.sources || []).map((s) => s.title);
      const [translatedAnswer, translatedTitles] = await Promise.all([
        translateText(rawResponse.answer, language),
        translateTexts(titles, language)
      ]);
      if (!active) return;
      setDisplayResponse({
        lang: language,
        sourceAnswer: rawResponse.answer,
        answer: translatedAnswer,
        sources: (rawResponse.sources || []).map((src, idx) => ({
          ...src,
          title: translatedTitles[idx] || src.title
        }))
      });
    })();
    return () => {
      active = false;
    };
  }, [rawResponse, language, translateText, translateTexts]);

  const activeResponse =
    !rawResponse
      ? null
      : language === 'en'
      ? rawResponse
      : displayResponse &&
        displayResponse.lang === language &&
        displayResponse.sourceAnswer === rawResponse.answer
      ? displayResponse
      : rawResponse;

  useEffect(() => {
    if (isOpen && chatBodyRef.current) {
      chatBodyRef.current.scrollTop = chatBodyRef.current.scrollHeight;
    }
  }, [isOpen, activeResponse, loading]);

  const runQuery = async (questionForEngine, shownQuestion) => {
    const q = (questionForEngine ?? query).trim();
    if (!q) return;
    setLastAskedText((shownQuestion ?? q).trim());
    setLoading(true);
    try {
      const res = await fetch(`${import.meta.env.VITE_API_BASE_URL || ''}/api/schemes/rag`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ query: q, state: profile?.state || '', language: 'en' })
      });
      if (!res.ok) throw new Error('Backend RAG unavailable');
      const data = await res.json();
      setRawResponse(data);
    } catch {
      setRawResponse(localRagSearch(q, profile));
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    const typed = query.trim();
    if (!typed) return;
    setQuery('');
    runQuery(typed, typed);
  };

  return (
    <div className="sa-chatbot-dock">
      {isOpen && (
        <section
          id="scheme-rag-section"
          className="sa-chatbot-window"
          role="dialog"
          aria-label={t('ragTitle')}
        >
          <header className="sa-chatbot-header">
            <div className="sa-chatbot-head-left">
              <div className="sa-chatbot-avatar">
                <Bot size={20} />
              </div>
              <div>
                <h3>{t('ragTitle')}</h3>
                <p>{t('ragSubtitle')}</p>
              </div>
            </div>
            <button
              type="button"
              className="sa-chatbot-close"
              onClick={onToggle}
              aria-label={t('closeBtn')}
            >
              <X size={18} />
            </button>
          </header>

          <div className="sa-chatbot-body" ref={chatBodyRef}>
            <div className="sa-chatbot-prompts-label">Quick Questions</div>
            <div className="sa-chatbot-prompts">
              {PROMPT_KEYS.map((key) => {
                const localizedLabel = t(key);
                const queryForEngine = ENGLISH_PROMPTS[key];
                return (
                  <button
                    type="button"
                    key={key}
                    className="sa-chatbot-prompt-chip"
                    onClick={() => runQuery(queryForEngine, localizedLabel)}
                  >
                    <Sparkles size={13} className="sa-prompt-sparkle" />
                    <span>{localizedLabel}</span>
                  </button>
                );
              })}
            </div>

            {lastAskedText && (
              <div className="sa-chat-bubble-user">
                <span>{lastAskedText}</span>
              </div>
            )}

            {loading && (
              <div className="sa-chat-bubble-bot loading">
                <span>{t('ragSearchingBtn')}</span>
              </div>
            )}

            {!loading && activeResponse && (
              <div className="sa-chat-bubble-bot">
                <p className="sa-rag-answer-text">{activeResponse.answer}</p>
                {activeResponse.sources && activeResponse.sources.length > 0 && (
                  <div className="sa-rag-sources">
                    <span className="sa-rag-sources-label">{t('ragSourcesLabel')}</span>
                    <div className="sa-rag-source-links">
                      {activeResponse.sources.map((src) => (
                        <a
                          key={src.schemeCode}
                          href={src.applyUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="sa-rag-source-chip"
                        >
                          <span>{src.title}</span>
                          <ExternalLink size={11} />
                        </a>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>

          <form className="sa-chatbot-footer" onSubmit={handleSubmit}>
            <div className="sa-rag-input-wrap">
              <MessageSquare size={15} className="sa-input-icon" />
              <input
                type="text"
                placeholder={t('ragPlaceholder')}
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
            </div>
            <button type="submit" className="sa-btn-primary" disabled={loading || !query.trim()}>
              <Send size={15} />
              <span>{t('ragAskBtn')}</span>
            </button>
          </form>
        </section>
      )}

      <button
        type="button"
        className={`sa-chatbot-fab ${isOpen ? 'is-open' : ''}`}
        onClick={onToggle}
        aria-label={t('ragTitle')}
        title={t('ragTitle')}
      >
        {isOpen ? <X size={24} /> : <Bot size={25} />}
        <span className="sa-fab-label">{isOpen ? t('closeBtn') : t('schemeSidebarRag')}</span>
      </button>
    </div>
  );
}
