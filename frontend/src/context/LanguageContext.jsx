import React, { createContext, useState, useContext, useEffect, useCallback, useRef } from 'react';
import { translations } from '../utils/translations';

const LanguageContext = createContext();

const LANG_STORAGE_KEY = 'agri_language';
const CACHE_STORAGE_KEY = 'agri_dynamic_tx_v1';
const SUPPORTED_LANGS = new Set(['en', 'hi', 'kn', 'mr']);

function loadPersistedCache() {
  try {
    const raw = localStorage.getItem(CACHE_STORAGE_KEY);
    return raw ? JSON.parse(raw) : {};
  } catch {
    return {};
  }
}

function savePersistedCache(cacheObj) {
  try {
    // Keep cache bounded so localStorage stays lightweight
    const entries = Object.entries(cacheObj);
    const trimmed = entries.length > 800 ? Object.fromEntries(entries.slice(-600)) : cacheObj;
    localStorage.setItem(CACHE_STORAGE_KEY, JSON.stringify(trimmed));
  } catch {
    // Ignore storage quota issues
  }
}

async function fetchSingleFallback(text, targetLang) {
  try {
    const url =
      'https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=' +
      encodeURIComponent(targetLang) +
      '&dt=t&q=' +
      encodeURIComponent(text);
    const resp = await fetch(url);
    if (!resp.ok) return text;
    const data = await resp.json();
    if (Array.isArray(data?.[0])) {
      const joined = data[0].map((seg) => seg?.[0] || '').join('').trim();
      return joined || text;
    }
  } catch {
    // Offline fallback
  }
  return text;
}

export const LanguageProvider = ({ children }) => {
  const [language, setLanguage] = useState(() => {
    try {
      const saved = localStorage.getItem(LANG_STORAGE_KEY);
      return saved && SUPPORTED_LANGS.has(saved) ? saved : 'en';
    } catch {
      return 'en';
    }
  });

  const [cacheVersion, setCacheVersion] = useState(0);
  const cacheRef = useRef(loadPersistedCache());
  const inFlightRef = useRef(new Map());
  const queueRef = useRef(new Map());
  const timerRef = useRef(null);

  useEffect(() => {
    try {
      localStorage.setItem(LANG_STORAGE_KEY, language);
    } catch {
      // Ignore
    }
    document.documentElement.lang = language;
  }, [language]);

  const toggleLanguage = useCallback((lang) => {
    if (SUPPORTED_LANGS.has(lang)) {
      setLanguage(lang);
    }
  }, []);

  const translateTexts = useCallback(async (texts, targetLangOverride) => {
    const targetLang = targetLangOverride || language;
    if (!Array.isArray(texts) || texts.length === 0 || targetLang === 'en') {
      return texts || [];
    }

    const cache = cacheRef.current;
    const missing = [];
    const seenMissing = new Set();

    for (const txt of texts) {
      if (!txt || typeof txt !== 'string' || !txt.trim()) continue;
      const cacheKey = `${targetLang}::${txt}`;
      if (!cache[cacheKey] && !seenMissing.has(txt)) {
        seenMissing.add(txt);
        missing.push(txt);
      }
    }

    if (missing.length > 0) {
      const batchKey = `${targetLang}::${missing.join('||')}`;
      let promise = inFlightRef.current.get(batchKey);

      if (!promise) {
        promise = (async () => {
          let resolvedList = null;
          try {
            const resp = await fetch(`${import.meta.env.VITE_API_BASE_URL || ''}/api/translate`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ texts: missing, targetLang })
            });
            if (resp.ok) {
              const data = await resp.json();
              if (Array.isArray(data?.translations) && data.translations.length === missing.length) {
                resolvedList = data.translations;
              }
            }
          } catch {
            // Backend unreachable, try direct browser translate fallback in small chunks
          }

          if (!resolvedList) {
            resolvedList = await Promise.all(
              missing.map((item) => fetchSingleFallback(item, targetLang))
            );
          }

          let updated = false;
          missing.forEach((orig, idx) => {
            const translated = resolvedList[idx];
            if (translated && translated !== orig) {
              cacheRef.current[`${targetLang}::${orig}`] = translated;
              updated = true;
            }
          });
          if (updated) {
            savePersistedCache(cacheRef.current);
            setCacheVersion((v) => v + 1);
          }
        })().finally(() => {
          inFlightRef.current.delete(batchKey);
        });

        inFlightRef.current.set(batchKey, promise);
      }

      await promise;
    }

    return texts.map((txt) => {
      if (!txt || typeof txt !== 'string') return txt;
      return cacheRef.current[`${targetLang}::${txt}`] || txt;
    });
  }, [language]);

  const translateText = useCallback(async (text, targetLangOverride) => {
    const [res] = await translateTexts([text], targetLangOverride);
    return res;
  }, [translateTexts]);

  const enqueueDynamicUiText = useCallback((sourceText, targetLang) => {
    if (!sourceText || targetLang === 'en') return;
    const cacheKey = `${targetLang}::${sourceText}`;
    if (cacheRef.current[cacheKey]) return;

    let setForLang = queueRef.current.get(targetLang);
    if (!setForLang) {
      setForLang = new Set();
      queueRef.current.set(targetLang, setForLang);
    }
    if (setForLang.has(sourceText)) return;
    setForLang.add(sourceText);

    if (timerRef.current) clearTimeout(timerRef.current);
    timerRef.current = setTimeout(() => {
      const entries = Array.from(queueRef.current.entries());
      queueRef.current.clear();
      entries.forEach(([langCode, textSet]) => {
        const batch = Array.from(textSet);
        if (batch.length > 0) {
          translateTexts(batch, langCode);
        }
      });
    }, 40);
  }, [translateTexts]);

  const getCachedText = useCallback((sourceText, targetLangOverride) => {
    const targetLang = targetLangOverride || language;
    if (!sourceText || targetLang === 'en') return sourceText;
    const cached = cacheRef.current[`${targetLang}::${sourceText}`];
    if (cached) return cached;
    enqueueDynamicUiText(sourceText, targetLang);
    return sourceText;
  }, [language, enqueueDynamicUiText]);

  const t = useCallback((key, vars) => {
    let text = translations[language]?.[key];
    if (!text) {
      const enText = translations.en?.[key];
      if (enText && language !== 'en') {
        const cached = cacheRef.current[`${language}::${enText}`];
        if (cached) {
          text = cached;
        } else {
          enqueueDynamicUiText(enText, language);
          text = enText;
        }
      } else {
        text = enText || key;
      }
    }

    if (vars && typeof vars === 'object' && typeof text === 'string') {
      Object.entries(vars).forEach(([k, v]) => {
        text = text.replace(new RegExp(`\\{${k}\\}`, 'g'), String(v));
      });
    }
    return text;
  }, [language, enqueueDynamicUiText]);

  return (
    <LanguageContext.Provider
      value={{
        language,
        toggleLanguage,
        t,
        translateText,
        translateTexts,
        getCachedText,
        cacheVersion
      }}
    >
      {children}
    </LanguageContext.Provider>
  );
};

export const useLanguage = () => useContext(LanguageContext);
