import cors from "cors";
import express, { type Request, type Response } from "express";
import path from "node:path";
import { Readable } from "node:stream";
import { fileURLToPath } from "node:url";
import {
  CURATED_NEPALI_RECENT_TOP,
  generateRollingEpg,
  loadCuratedCinemaRankings,
  loadVerifiedCatalog,
} from "./catalogLoader.js";
import {
  curatedRecentAcclaimedMoviesAndSeries,
  fetchNasaOpenVault,
  fetchTvMazePremiereRadar,
  starterOpenEducationAndVaults,
  type ReleaseRadarItem,
} from "./globalRadarAndVaults.js";
import { rewriteDashManifest, rewriteHlsManifest } from "./manifestRewriter.js";
import { validateSafeExternalUrl } from "./security.js";
import { crawlSportsAndBreakingNews } from "./sportsNewsFeed.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const app = express();
const PORT = Number.parseInt(process.env.PORT || "3000", 10);

app.use(cors());
app.use(express.json({ limit: "1mb" }));

const BROWSER_USER_AGENT =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

interface CacheEntry<T> {
  value: T;
  expiresAt: number;
}

const radioCache: { data: CacheEntry<unknown[]> | null } = { data: null };
const podcastCache = new Map<string, CacheEntry<unknown[]>>();
const radarCache: { data: CacheEntry<ReleaseRadarItem[]> | null } = { data: null };
const freeVaultsCache: { data: CacheEntry<unknown[]> | null } = { data: null };
const sportsNewsCache: {
  data: CacheEntry<{ generatedAt: string; matches: unknown[]; headlines: unknown[] }> | null;
} = { data: null };

app.get("/api/health", (_req: Request, res: Response) => {
  res.json({
    ok: true,
    service: "SauraTV Web Backend",
    timestamp: new Date().toISOString(),
  });
});

app.get("/api/catalog", (_req: Request, res: Response) => {
  const base = loadVerifiedCatalog();
  const vaults = starterOpenEducationAndVaults();
  const mergedMap = new Map<string, (typeof base)[number]>();
  for (const item of base) mergedMap.set(item.id, item);
  for (const v of vaults) if (!mergedMap.has(v.id)) mergedMap.set(v.id, v);
  const items = Array.from(mergedMap.values());
  const rankings = loadCuratedCinemaRankings();
  res.json({
    totalItems: items.length,
    items,
    rankings,
    nepaliRecentTop: CURATED_NEPALI_RECENT_TOP,
  });
});

app.get("/api/releases/radar", async (_req: Request, res: Response) => {
  const now = Date.now();
  if (radarCache.data && radarCache.data.expiresAt > now) {
    res.json({ items: radarCache.data.value });
    return;
  }
  const curated = curatedRecentAcclaimedMoviesAndSeries();
  const liveTvMaze = await fetchTvMazePremiereRadar();
  const seen = new Set<string>();
  const combined: ReleaseRadarItem[] = [];
  for (const item of [...curated, ...liveTvMaze]) {
    const key = item.title.toLowerCase();
    if (!seen.has(key)) {
      seen.add(key);
      combined.push(item);
    }
  }
  radarCache.data = { value: combined, expiresAt: now + 15 * 60 * 1000 };
  res.json({ items: combined });
});

app.get("/api/free-vaults", async (_req: Request, res: Response) => {
  const now = Date.now();
  if (freeVaultsCache.data && freeVaultsCache.data.expiresAt > now) {
    res.json({ items: freeVaultsCache.data.value });
    return;
  }
  const starter = starterOpenEducationAndVaults();
  const nasa = await fetchNasaOpenVault();
  const combined = [...starter, ...nasa];
  freeVaultsCache.data = { value: combined, expiresAt: now + 20 * 60 * 1000 };
  res.json({ items: combined });
});

app.get("/api/epg", (_req: Request, res: Response) => {
  const items = loadVerifiedCatalog();
  const programs = generateRollingEpg(items);
  res.json({ programs });
});

app.get("/api/radio", async (req: Request, res: Response) => {
  const now = Date.now();
  const country = String(req.query.country || "").trim();
  if (!country && radioCache.data && radioCache.data.expiresAt > now) {
    res.json({ stations: radioCache.data.value });
    return;
  }

  try {
    const endpoint = country
      ? `https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/${encodeURIComponent(country)}?limit=40&order=votes&reverse=true&hidebroken=true`
      : "https://de1.api.radio-browser.info/json/stations/topvote/80?hidebroken=true";
    const upstream = await fetch(endpoint, {
      headers: { "User-Agent": "SauraTV-Web/1.0" },
      signal: AbortSignal.timeout(9000),
    });
    if (!upstream.ok) {
      throw new Error(`Radio Browser HTTP ${upstream.status}`);
    }
    const raw = (await upstream.json()) as Array<Record<string, unknown>>;
    const stations = raw
      .filter((s) => typeof s.url_resolved === "string" && String(s.url_resolved).startsWith("http"))
      .slice(0, 80)
      .map((s) => ({
        id: `rb_${String(s.stationuuid || Math.random()).replace(/[^a-zA-Z0-9_-]/g, "")}`,
        name: String(s.name || "FM Radio").trim().slice(0, 100),
        countryCode: String(s.countrycode || "gl").toLowerCase(),
        countryName: String(s.country || "Global"),
        flagEmoji: "📻",
        category: "Radio",
        streamUrl: String(s.url_resolved || s.url),
        logoUrl: String(s.favicon || ""),
        language: String(s.language || "Multi").split(",")[0] || "Multi",
        audioLanguages: String(s.language || "Multi"),
        maturityRating: "G",
        isFeatured: Number(s.votes || 0) > 50,
        sourceOrigin: "Radio Browser",
        sourceType: "RADIO_FM",
        durationLabel: "LIVE FM",
        creatorHandle: String(s.tags || "FM Broadcast").slice(0, 60),
        description: `${String(s.country || "Global")} Live Radio • ${String(s.codec || "Audio")} ${String(s.bitrate || "")}kbps`,
        qualityLabel: String(s.codec || "MP3").toUpperCase().slice(0, 8),
        ratingScore: 4.6,
        releaseYear: 2025,
        genresCsv: `Radio,${String(s.tags || "Music").slice(0, 80)}`,
        hasCaptions: false,
        probeSummary: `Live FM • ${String(s.bitrate || 128)}kbps`,
        reviewCount: Number(s.votes || 50),
        curatedRank: 150,
        acclaimBadge: "Live FM",
        verificationStatus: "VERIFIED",
      }));

    if (!country) {
      radioCache.data = { value: stations, expiresAt: now + 10 * 60 * 1000 };
    }
    res.json({ stations });
  } catch (err) {
    res.status(200).json({
      stations: [],
      warning: err instanceof Error ? err.message : "Radio lookup unavailable",
    });
  }
});

app.get("/api/podcasts", async (req: Request, res: Response) => {
  const term = String(req.query.q || "hindi nepali story technology").trim().slice(0, 80);
  const country = String(req.query.country || "US").trim().toUpperCase().slice(0, 4);
  const cacheKey = `${country}:${term}`;
  const now = Date.now();
  const hit = podcastCache.get(cacheKey);
  if (hit && hit.expiresAt > now) {
    res.json({ podcasts: hit.value });
    return;
  }

  try {
    const apiUrl = `https://itunes.apple.com/search?term=${encodeURIComponent(term)}&entity=podcast&country=${encodeURIComponent(country)}&limit=24`;
    const upstream = await fetch(apiUrl, { signal: AbortSignal.timeout(9000) });
    if (!upstream.ok) {
      throw new Error(`Podcast Directory HTTP ${upstream.status}`);
    }
    const json = (await upstream.json()) as { results?: Array<Record<string, unknown>> };
    const podcasts = (json.results || [])
      .filter((r) => typeof r.feedUrl === "string" && String(r.feedUrl).startsWith("http"))
      .slice(0, 20)
      .map((r) => ({
        id: `pod_${String(r.collectionId || Math.random()).replace(/[^a-zA-Z0-9_-]/g, "")}`,
        name: String(r.collectionName || r.trackName || "Podcast").slice(0, 100),
        countryCode: country.toLowerCase(),
        countryName: country,
        flagEmoji: "🎙️",
        category: String(r.primaryGenreName || "Podcasts"),
        streamUrl: String(r.feedUrl),
        logoUrl: String(r.artworkUrl600 || r.artworkUrl100 || ""),
        language: "English",
        audioLanguages: "English",
        maturityRating: "PG",
        isFeatured: false,
        sourceOrigin: "Podcast Directory",
        sourceType: "PODCAST",
        durationLabel: "PODCAST",
        creatorHandle: String(r.artistName || "Creator").slice(0, 70),
        description: `${String(r.artistName || "Host")} • ${String(r.primaryGenreName || "Podcast Series")}`,
        qualityLabel: "AUDIO",
        ratingScore: 4.7,
        releaseYear: 2025,
        genresCsv: `Podcast,${String(r.primaryGenreName || "Talk")}`,
        hasCaptions: false,
        probeSummary: "RSS Podcast Feed",
        reviewCount: 180,
        curatedRank: 200,
        acclaimBadge: "Podcast",
        verificationStatus: "VERIFIED",
      }));

    podcastCache.set(cacheKey, { value: podcasts, expiresAt: now + 15 * 60 * 1000 });
    res.json({ podcasts });
  } catch (err) {
    res.status(200).json({
      podcasts: [],
      warning: err instanceof Error ? err.message : "Podcast lookup unavailable",
    });
  }
});

app.post("/api/probe", async (req: Request, res: Response) => {
  const rawUrl = String((req.body as { url?: string } | undefined)?.url || "").trim();
  const startedAt = Date.now();
  try {
    const { url } = await validateSafeExternalUrl(rawUrl);
    const upstream = await fetch(url.toString(), {
      method: "GET",
      headers: {
        "User-Agent": BROWSER_USER_AGENT,
        Range: "bytes=0-2047",
      },
      redirect: "follow",
      signal: AbortSignal.timeout(8000),
    });

    const latencyMs = Date.now() - startedAt;
    const contentType = (upstream.headers.get("content-type") || "").toLowerCase();
    const ok = upstream.ok || upstream.status === 206;
    const headSample = ok ? await upstream.text().then((t) => t.slice(0, 600)).catch(() => "") : "";
    const isHls =
      url.toString().toLowerCase().includes(".m3u8") ||
      headSample.includes("#EXTM3U") ||
      contentType.includes("mpegurl");
    const isDash =
      url.toString().toLowerCase().includes(".mpd") ||
      headSample.includes("<MPD") ||
      contentType.includes("dash+xml");

    const format = isHls ? "HLS" : isDash ? "MPEG-DASH" : contentType.includes("audio") ? "Audio Stream" : "Media Stream";

    res.json({
      verified: ok,
      httpStatus: upstream.status,
      latencyMs,
      contentType,
      detectedFormat: format,
      detectedQuality: headSample.includes("1080") ? "1080p" : headSample.includes("720") ? "720p" : "HD",
      probeSummary: ok ? `${format} • HTTP ${upstream.status} (${latencyMs}ms)` : `HTTP ${upstream.status} failed`,
    });
  } catch (err) {
    res.status(400).json({
      verified: false,
      latencyMs: Date.now() - startedAt,
      probeSummary: err instanceof Error ? err.message : "Verification failed",
    });
  }
});

app.post("/api/ai/discover", async (req: Request, res: Response) => {
  const promptText = String((req.body as { query?: string } | undefined)?.query || "").trim().slice(0, 240);
  if (!promptText) {
    res.status(400).json({ error: "Search prompt is required" });
    return;
  }

  const catalog = loadVerifiedCatalog();
  const terms = promptText.toLowerCase().split(/\s+/).filter((t) => t.length >= 2);
  const scoredLocal = catalog
    .map((item) => {
      const hay = `${item.name} ${item.category} ${item.language} ${item.genresCsv} ${item.description}`.toLowerCase();
      let score = item.isFeatured ? 2 : 0;
      for (const term of terms) {
        if (hay.includes(term)) score += 5;
      }
      score += item.ratingScore;
      return { item, score };
    })
    .sort((a, b) => b.score - a.score)
    .slice(0, 24);

  const geminiApiKey = (process.env.GEMINI_API_KEY || "").trim();
  if (!geminiApiKey) {
    res.json({
      mode: "catalog-ranker",
      rationale:
        "Matched across verified Live TV, Cinema, Sports, and Radio metadata. Add GEMINI_API_KEY on the server to unlock generative natural-language curation.",
      recommendedIds: scoredLocal.slice(0, 12).map((s) => s.item.id),
    });
    return;
  }

  try {
    const candidatesSummary = scoredLocal
      .map((s) => `${s.item.id} | ${s.item.name} | ${s.item.sourceType} | ${s.item.language} | ${s.item.genresCsv}`)
      .join("\n");

    const geminiRes = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        signal: AbortSignal.timeout(12000),
        body: JSON.stringify({
          contents: [
            {
              role: "user",
              parts: [
                {
                  text: `You are SauraTV's catalog curator. User request: "${promptText}". Choose up to 10 best matching IDs strictly from the candidate list below and write a 1-sentence friendly summary. Return valid JSON only: {"rationale": "...", "recommendedIds": ["id1", ...]}.\n\nCandidates:\n${candidatesSummary}`,
                },
              ],
            },
          ],
          generationConfig: {
            responseMimeType: "application/json",
            temperature: 0.3,
          },
        }),
      }
    );

    if (!geminiRes.ok) {
      throw new Error(`Gemini HTTP ${geminiRes.status}`);
    }
    const payload = (await geminiRes.json()) as {
      candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
    };
    const rawJson = payload.candidates?.[0]?.content?.parts?.[0]?.text || "{}";
    const parsed = JSON.parse(rawJson) as { rationale?: string; recommendedIds?: string[] };
    const validIdSet = new Set(catalog.map((c) => c.id));
    const filteredIds = (parsed.recommendedIds || []).filter((id) => validIdSet.has(id)).slice(0, 12);

    res.json({
      mode: "gemini",
      rationale: parsed.rationale || "Curated matches for your viewing mood.",
      recommendedIds:
        filteredIds.length > 0 ? filteredIds : scoredLocal.slice(0, 10).map((s) => s.item.id),
    });
  } catch {
    res.json({
      mode: "catalog-ranker",
      rationale: "Matched top-rated SauraTV streams for your request.",
      recommendedIds: scoredLocal.slice(0, 12).map((s) => s.item.id),
    });
  }
});

app.get("/api/sports-news", async (_req: Request, res: Response) => {
  const now = Date.now();
  if (sportsNewsCache.data && sportsNewsCache.data.expiresAt > now) {
    res.json(sportsNewsCache.data.value);
    return;
  }
  try {
    const result = await crawlSportsAndBreakingNews();
    const payload = {
      generatedAt: new Date().toISOString(),
      matches: result.matches,
      headlines: result.headlines,
    };
    sportsNewsCache.data = { value: payload, expiresAt: now + 60_000 };
    res.json(payload);
  } catch (err) {
    res.status(200).json({
      generatedAt: new Date().toISOString(),
      matches: [],
      headlines: [],
      warning: err instanceof Error ? err.message : "Live sports/news refresh unavailable",
    });
  }
});

app.post("/api/ai/mood-recap", async (req: Request, res: Response) => {
  const body = (req.body || {}) as {
    mode?: "MOOD" | "RECAP" | "NEWS_DIGEST";
    prompt?: string;
    itemId?: string;
    title?: string;
    description?: string;
    progressPct?: number;
    headlines?: Array<{ title: string; sourceName: string; regionPillar: string }>;
  };
  const mode = body.mode || "MOOD";
  const geminiApiKey = (process.env.GEMINI_API_KEY || "").trim();

  if (mode === "RECAP") {
    const title = String(body.title || "Selected Title").trim().slice(0, 120);
    const desc = String(body.description || "").trim().slice(0, 1200);
    const progressPct = Math.min(100, Math.max(0, Number(body.progressPct || 0)));

    if (geminiApiKey && title) {
      try {
        const geminiRes = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
          {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            signal: AbortSignal.timeout(12000),
            body: JSON.stringify({
              contents: [
                {
                  role: "user",
                  parts: [
                    {
                      text: `Create a calm, strictly spoiler-safe "Previously On / Catch Me Up" recap for "${title}". Listener/viewer progress is ${progressPct}%. Ground ONLY in the provided context without revealing late twists. Context:\n${desc}\n\nReturn JSON only: {"spoilerSafeSummary": "2 crisp sentences", "keyHighlights": ["bullet 1", "bullet 2", "bullet 3"], "resumeContextNote": "short orientation cue"}.`,
                    },
                  ],
                },
              ],
              generationConfig: { responseMimeType: "application/json", temperature: 0.25 },
            }),
          }
        );
        if (geminiRes.ok) {
          const payload = (await geminiRes.json()) as {
            candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
          };
          const parsed = JSON.parse(payload.candidates?.[0]?.content?.parts?.[0]?.text || "{}") as {
            spoilerSafeSummary?: string;
            keyHighlights?: string[];
            resumeContextNote?: string;
          };
          if (parsed.spoilerSafeSummary) {
            res.json({
              sourceMode: "gemini",
              spoilerSafeSummary: parsed.spoilerSafeSummary,
              keyHighlights: (parsed.keyHighlights || []).slice(0, 3),
              resumeContextNote:
                parsed.resumeContextNote ||
                (progressPct > 0 ? `Safe catch-up up to ${progressPct}%` : "Premise overview without ending spoilers"),
            });
            return;
          }
        }
      } catch {
        // Fall through to metadata recap
      }
    }

    const sentences = desc
      .split(/(?<=[.!?।])\s+/)
      .map((s) => s.trim())
      .filter((s) => s.length > 16);
    res.json({
      sourceMode: "catalog-recap",
      spoilerSafeSummary:
        sentences.slice(0, 2).join(" ") ||
        `${title} follows its central premise cleanly without revealing later plot turns.`,
      keyHighlights: sentences.slice(0, 3),
      resumeContextNote:
        progressPct > 0
          ? `Prepared for resuming around ${progressPct}% without later spoilers.`
          : "Premise-only overview with zero ending spoilers.",
    });
    return;
  }

  if (mode === "NEWS_DIGEST") {
    const headlines = Array.isArray(body.headlines) ? body.headlines.slice(0, 14) : [];
    if (geminiApiKey && headlines.length > 0) {
      try {
        const list = headlines.map((h) => `[${h.regionPillar}] ${h.sourceName}: ${h.title}`).join("\n");
        const geminiRes = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
          {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            signal: AbortSignal.timeout(12000),
            body: JSON.stringify({
              contents: [
                {
                  role: "user",
                  parts: [
                    {
                      text: `Summarize these verified live headlines into a calm, neutral 60-second briefing covering Nepal, India, and Global/West stories without sensationalism. Return JSON only: {"summary": "3 concise calm sentences", "bullets": ["point 1", "point 2", "point 3"]}.\n\nHeadlines:\n${list}`,
                    },
                  ],
                },
              ],
              generationConfig: { responseMimeType: "application/json", temperature: 0.2 },
            }),
          }
        );
        if (geminiRes.ok) {
          const payload = (await geminiRes.json()) as {
            candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
          };
          const parsed = JSON.parse(payload.candidates?.[0]?.content?.parts?.[0]?.text || "{}") as {
            summary?: string;
            bullets?: string[];
          };
          if (parsed.summary) {
            res.json({
              sourceMode: "gemini",
              summary: parsed.summary,
              bullets: (parsed.bullets || []).slice(0, 4),
            });
            return;
          }
        }
      } catch {
        // Fall back cleanly
      }
    }
    res.json({
      sourceMode: "catalog-recap",
      summary: headlines
        .slice(0, 3)
        .map((h) => `${h.sourceName}: ${h.title}`)
        .join(" • "),
      bullets: headlines.slice(0, 4).map((h) => `[${h.regionPillar}] ${h.title}`),
    });
    return;
  }

  // MOOD mode
  const moodPrompt = String(body.prompt || "calm cinema").trim().slice(0, 220);
  const catalog = loadVerifiedCatalog();
  const terms = moodPrompt.toLowerCase().split(/\s+/).filter((t) => t.length >= 2);
  const ranked = catalog
    .map((item) => {
      const hay = `${item.name} ${item.category} ${item.language} ${item.genresCsv} ${item.description} ${item.durationLabel}`.toLowerCase();
      let score = item.ratingScore;
      for (const term of terms) {
        if (hay.includes(term)) score += 6;
      }
      if (/under\s*45|short|quick/i.test(moodPrompt) && /\b([1-3]?\d)\s*m/i.test(item.durationLabel)) {
        score += 5;
      }
      return { item, score };
    })
    .sort((a, b) => b.score - a.score)
    .slice(0, 18);

  if (geminiApiKey && ranked.length > 0) {
    try {
      const summaryLines = ranked
        .map((r) => `${r.item.id} | ${r.item.name} | ${r.item.language} | ${r.item.category} | ${r.item.durationLabel} | ${r.item.genresCsv}`)
        .join("\n");
      const geminiRes = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          signal: AbortSignal.timeout(12000),
          body: JSON.stringify({
            contents: [
              {
                role: "user",
                parts: [
                  {
                    text: `Pick 5 diverse playable items from the list below matching mood "${moodPrompt}". For each give a concise 6-10 word "whyItFits" reason. Return JSON only: {"rationale": "...", "picks": [{"streamId": "id", "whyItFits": "..."}]}.\n\nCandidates:\n${summaryLines}`,
                  },
                ],
              },
            ],
            generationConfig: { responseMimeType: "application/json", temperature: 0.35 },
          }),
        }
      );
      if (geminiRes.ok) {
        const payload = (await geminiRes.json()) as {
          candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
        };
        const parsed = JSON.parse(payload.candidates?.[0]?.content?.parts?.[0]?.text || "{}") as {
          rationale?: string;
          picks?: Array<{ streamId?: string; whyItFits?: string }>;
        };
        const validSet = new Set(catalog.map((c) => c.id));
        const validPicks = (parsed.picks || [])
          .filter((p) => p.streamId && validSet.has(p.streamId))
          .map((p) => ({
            streamId: String(p.streamId),
            whyItFits: String(p.whyItFits || "Strong mood & language match"),
          }))
          .slice(0, 6);
        if (validPicks.length > 0) {
          res.json({
            sourceMode: "gemini",
            rationale: parsed.rationale || `Curated for "${moodPrompt}".`,
            picks: validPicks,
          });
          return;
        }
      }
    } catch {
      // Fall through cleanly
    }
  }

  res.json({
    sourceMode: "catalog-ranker",
    rationale: `Matched across ${ranked.length} top-rated catalog titles for "${moodPrompt}".`,
    picks: ranked.slice(0, 6).map((r) => ({
      streamId: r.item.id,
      whyItFits: `${r.item.language} ${r.item.category} • ${r.item.durationLabel || "HD"}`,
    })),
  });
});

app.get("/api/proxy/manifest", async (req: Request, res: Response) => {
  const rawUrl = String(req.query.url || "");
  try {
    const { url } = await validateSafeExternalUrl(rawUrl);
    const upstream = await fetch(url.toString(), {
      headers: {
        "User-Agent": BROWSER_USER_AGENT,
        Accept: "*/*",
      },
      redirect: "follow",
      signal: AbortSignal.timeout(12000),
    });

    if (!upstream.ok) {
      res.status(upstream.status).send(`Upstream manifest error (${upstream.status})`);
      return;
    }

    const finalUrl = upstream.url || url.toString();
    const contentType = (upstream.headers.get("content-type") || "").toLowerCase();
    const text = await upstream.text();
    if (text.length > 4 * 1024 * 1024) {
      res.status(413).send("Manifest exceeds safe size limit");
      return;
    }

    const isDash =
      finalUrl.toLowerCase().includes(".mpd") ||
      contentType.includes("dash+xml") ||
      text.trimStart().startsWith("<?xml") ||
      text.includes("<MPD");

    const rewritten = isDash
      ? rewriteDashManifest(text, finalUrl)
      : rewriteHlsManifest(text, finalUrl);

    res.setHeader(
      "Content-Type",
      isDash ? "application/dash+xml; charset=utf-8" : "application/vnd.apple.mpegurl; charset=utf-8"
    );
    res.setHeader("Cache-Control", "no-store");
    res.send(rewritten);
  } catch (err) {
    res.status(400).send(err instanceof Error ? err.message : "Invalid manifest target");
  }
});

app.get("/api/proxy/stream", async (req: Request, res: Response) => {
  const rawUrl = String(req.query.url || "");
  try {
    const { url } = await validateSafeExternalUrl(rawUrl);
    const headers: Record<string, string> = {
      "User-Agent": BROWSER_USER_AGENT,
      Accept: "*/*",
    };
    if (typeof req.headers.range === "string" && req.headers.range.startsWith("bytes=")) {
      headers.Range = req.headers.range;
    }

    const controller = new AbortController();
    req.on("close", () => controller.abort());

    const upstream = await fetch(url.toString(), {
      headers,
      redirect: "follow",
      signal: controller.signal,
    });

    res.status(upstream.status);
    const passHeaders = ["content-type", "content-length", "content-range", "accept-ranges"];
    for (const h of passHeaders) {
      const v = upstream.headers.get(h);
      if (v) res.setHeader(h, v);
    }
    res.setHeader("Cache-Control", "no-store");

    if (!upstream.body) {
      res.end();
      return;
    }
    Readable.fromWeb(upstream.body as unknown as import("node:stream/web").ReadableStream).pipe(res);
  } catch (err) {
    if (!res.headersSent) {
      res.status(400).send(err instanceof Error ? err.message : "Stream proxy failed");
    }
  }
});

if (process.env.NODE_ENV === "production") {
  const distDir = path.resolve(__dirname, "../dist");
  app.use(express.static(distDir));
  app.get("*", (_req: Request, res: Response) => {
    res.sendFile(path.join(distDir, "index.html"));
  });
}

app.listen(PORT, () => {
  console.log(`SauraTV Web server listening on http://localhost:${PORT}`);
});
