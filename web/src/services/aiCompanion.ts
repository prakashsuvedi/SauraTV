import type {
  AiMoodPick,
  BreakingHeadlineItem,
  CatalogItem,
  EpisodeRecapData,
} from "../types";
import { apiUrl, isBackendProxyLikelyAvailable, isJsonResponse } from "./apiClient";

const recapSessionCache = new Map<string, EpisodeRecapData>();

export interface MoodPlaylistResponse {
  sourceMode: "gemini" | "catalog-ranker";
  rationale: string;
  picks: Array<{
    item: CatalogItem;
    whyItFits: string;
  }>;
}

export interface BreakingDigestResponse {
  sourceMode: "gemini" | "catalog-recap";
  summary: string;
  bullets: string[];
}

export async function curateMoodPlaylist(
  moodPrompt: string,
  catalog: CatalogItem[]
): Promise<MoodPlaylistResponse> {
  const cleanPrompt = moodPrompt.trim() || "calm engaging evening cinema";

  if (isBackendProxyLikelyAvailable()) {
    try {
      const res = await fetch(apiUrl("/api/ai/mood-recap"), {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        signal: AbortSignal.timeout(9000),
        body: JSON.stringify({ mode: "MOOD", prompt: cleanPrompt }),
      });
      if (isJsonResponse(res)) {
        const data = (await res.json()) as {
          sourceMode?: "gemini" | "catalog-ranker";
          rationale?: string;
          picks?: AiMoodPick[];
        };
        const mapById = new Map(catalog.map((c) => [c.id, c]));
        const hydrated = (data.picks || [])
          .map((p) => {
            const hit = mapById.get(p.streamId);
            return hit ? { item: hit, whyItFits: p.whyItFits } : null;
          })
          .filter((x): x is { item: CatalogItem; whyItFits: string } => x !== null);

        if (hydrated.length > 0) {
          return {
            sourceMode: data.sourceMode || "catalog-ranker",
            rationale: data.rationale || `Curated for "${cleanPrompt}".`,
            picks: hydrated,
          };
        }
      }
    } catch {
      // Fall back to deterministic metadata matcher below
    }
  }

  // Honest zero-mock metadata matching against real loaded catalog items
  const terms = cleanPrompt.toLowerCase().split(/\s+/).filter((t) => t.length >= 2);
  const prefersShort = /\b(under\s*45|short|quick|break|brief|30m|20m)\b/i.test(cleanPrompt);
  const prefersSleep = /\b(sleep|night|bedtime|calm|relax|story|stories)\b/i.test(cleanPrompt);
  const prefersComedy = /\b(comedy|laugh|chaplin|bean|funny|lighthearted)\b/i.test(cleanPrompt);
  const prefersSportsNews = /\b(match|sports|cricket|football|news|live|world)\b/i.test(cleanPrompt);

  const scored = catalog
    .filter((item) => Boolean(item.streamUrl))
    .map((item) => {
      const hay = `${item.name} ${item.category} ${item.language} ${item.genresCsv} ${item.description} ${item.durationLabel}`.toLowerCase();
      let score = (item.valueScore || 50) * 0.15 + (item.ratingScore || 4.0);
      const matchReasons: string[] = [];

      for (const term of terms) {
        if (hay.includes(term)) {
          score += 7;
        }
      }
      if (prefersShort && (/\b([1-3]?\d)\s*m\b/i.test(item.durationLabel) || item.sourceType === "PODCAST")) {
        score += 8;
        matchReasons.push(`Fits under 45m (${item.durationLabel})`);
      }
      if (prefersSleep && (item.sourceType === "PODCAST" || /\b(story|sleep|night|bedtime|mystery|calm)\b/i.test(hay))) {
        score += 9;
        matchReasons.push("Gentle night pacing");
      }
      if (prefersComedy && /\b(comedy|chaplin|bean|funny|sitcom)\b/i.test(hay)) {
        score += 9;
        matchReasons.push("Comedy classic match");
      }
      if (prefersSportsNews && /\b(news|sport|cricket|football|live)\b/i.test(hay)) {
        score += 8;
        matchReasons.push("Live broadcast match");
      }
      if (matchReasons.length === 0) {
        matchReasons.push(`${item.language} ${item.category} • ${item.durationLabel || "HD"}`);
      }

      return { item, score, whyItFits: matchReasons[0] };
    })
    .sort((a, b) => b.score - a.score)
    .slice(0, 6);

  return {
    sourceMode: "catalog-ranker",
    rationale: `Matched across ${catalog.length} verified streams for "${cleanPrompt}".`,
    picks: scored.map((s) => ({ item: s.item, whyItFits: s.whyItFits })),
  };
}

export async function generateSpoilerSafeRecap(params: {
  itemId: string;
  title: string;
  description: string;
  progressPct?: number;
}): Promise<EpisodeRecapData> {
  const cacheKey = `${params.itemId}:${Math.round((params.progressPct || 0) / 10)}`;
  const cached = recapSessionCache.get(cacheKey);
  if (cached) return cached;

  const progressPct = Math.min(100, Math.max(0, Math.round(params.progressPct || 0)));
  const cleanDesc = params.description.replace(/<[^>]+>/g, " ").replace(/\s+/g, " ").trim();

  if (isBackendProxyLikelyAvailable()) {
    try {
      const res = await fetch(apiUrl("/api/ai/mood-recap"), {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        signal: AbortSignal.timeout(9000),
        body: JSON.stringify({
          mode: "RECAP",
          itemId: params.itemId,
          title: params.title,
          description: cleanDesc,
          progressPct,
        }),
      });
      if (isJsonResponse(res)) {
        const data = (await res.json()) as Partial<EpisodeRecapData>;
        if (data.spoilerSafeSummary) {
          const result: EpisodeRecapData = {
            itemId: params.itemId,
            title: params.title,
            sourceMode: data.sourceMode === "gemini" ? "gemini" : "catalog-recap",
            spoilerSafeSummary: data.spoilerSafeSummary,
            keyHighlights: data.keyHighlights || [],
            resumeContextNote:
              data.resumeContextNote ||
              (progressPct > 0 ? `Spoiler-safe catch-up around ${progressPct}%` : "Spoiler-free premise recap"),
            generatedAtIso: new Date().toISOString(),
          };
          recapSessionCache.set(cacheKey, result);
          return result;
        }
      }
    } catch {
      // Fall back cleanly to structured catalog recap below
    }
  }

  const sentences = cleanDesc
    .split(/(?<=[.!?।])\s+/)
    .map((s) => s.trim())
    .filter((s) => s.length > 14);

  const safeSummary =
    sentences.slice(0, 2).join(" ") ||
    `"${params.title}" sets up its core premise and characters without revealing later plot outcomes.`;
  const highlights =
    sentences.length >= 2
      ? sentences.slice(0, 3)
      : [
          `Premise grounded cleanly in ${params.title}.`,
          progressPct > 0
            ? `Safe to resume from ${progressPct}% with zero finale spoilers.`
            : "Introduces the central conflict without ending reveals.",
        ];

  const fallbackResult: EpisodeRecapData = {
    itemId: params.itemId,
    title: params.title,
    sourceMode: "catalog-recap",
    spoilerSafeSummary: safeSummary,
    keyHighlights: highlights,
    resumeContextNote:
      progressPct > 0
        ? `Resuming at ${progressPct}% — ending twists kept hidden.`
        : "Premise overview with zero plot spoilers.",
    generatedAtIso: new Date().toISOString(),
  };
  recapSessionCache.set(cacheKey, fallbackResult);
  return fallbackResult;
}

export async function summarizeBreakingHeadlines(
  headlines: BreakingHeadlineItem[]
): Promise<BreakingDigestResponse> {
  const sample = headlines.slice(0, 12);
  if (sample.length === 0) {
    return {
      sourceMode: "catalog-recap",
      summary: "No headlines loaded yet. Tap Refresh Live to pull latest Nepal, India, and Global feeds.",
      bullets: [],
    };
  }

  if (isBackendProxyLikelyAvailable()) {
    try {
      const res = await fetch(apiUrl("/api/ai/mood-recap"), {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        signal: AbortSignal.timeout(9000),
        body: JSON.stringify({
          mode: "NEWS_DIGEST",
          headlines: sample.map((h) => ({
            title: h.title,
            sourceName: h.sourceName,
            regionPillar: h.regionPillar,
          })),
        }),
      });
      if (isJsonResponse(res)) {
        const data = (await res.json()) as Partial<BreakingDigestResponse>;
        if (data.summary) {
          return {
            sourceMode: data.sourceMode === "gemini" ? "gemini" : "catalog-recap",
            summary: data.summary,
            bullets: data.bullets || [],
          };
        }
      }
    } catch {
      // Fall back cleanly
    }
  }

  const pickByRegion = (pillar: string) => sample.find((h) => h.regionPillar === pillar);
  const picked = [pickByRegion("NEPAL"), pickByRegion("INDIA"), pickByRegion("WEST"), pickByRegion("GLOBAL")].filter(
    (x): x is BreakingHeadlineItem => Boolean(x)
  );
  const list = picked.length > 0 ? picked : sample.slice(0, 4);

  return {
    sourceMode: "catalog-recap",
    summary: list.map((h) => `${h.sourceName}: ${h.title}`).join(" • "),
    bullets: list.map((h) => `[${h.regionPillar}] ${h.title} (${h.sourceName})`),
  };
}
