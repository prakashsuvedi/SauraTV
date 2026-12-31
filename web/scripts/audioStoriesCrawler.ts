export interface AudioStoryEpisodeSeed {
  id: string;
  title: string;
  audioUrl: string;
  durationLabel: string;
  publishedAtIso: string;
  description: string;
}

export type AudioStoryLanguage =
  | "NEPALI"
  | "HINDI"
  | "ENGLISH"
  | "BENGALI"
  | "MALAYALAM"
  | "TAMIL"
  | "TELUGU";

export interface AudioStoryShowSeed {
  id: string;
  title: string;
  author: string;
  language: AudioStoryLanguage;
  countryCode: string;
  genre: string;
  artworkUrl: string;
  feedUrl: string;
  description: string;
  episodeCount: number;
  episodes: AudioStoryEpisodeSeed[];
}

interface FeedSpec {
  id: string;
  title: string;
  author: string;
  language: AudioStoryLanguage;
  countryCode: string;
  genre: string;
  feedUrl: string;
  maxEpisodes?: number;
}

export const AUDIO_STORY_FEEDS: FeedSpec[] = [
  // Nepali
  {
    id: "as_ne_katha",
    title: "Nepali Stories (Nepali Katha)",
    author: "Nepali Katha",
    language: "NEPALI",
    countryCode: "np",
    genre: "Classic & Novels",
    feedUrl: "https://anchor.fm/s/f7556d54/podcast/rss",
    maxEpisodes: 12,
  },
  {
    id: "as_ne_muna",
    title: "Katha Cafe & ON Air With Muna",
    author: "Katha Cafe",
    language: "NEPALI",
    countryCode: "np",
    genre: "Classic & Novels",
    feedUrl: "https://media.rss.com/katha-with-muna-by-kathaa-cafe/feed.xml",
    maxEpisodes: 12,
  },
  {
    id: "as_ne_murder_kura",
    title: "Murder Kura — Nepali Mystery & Crime",
    author: "B Khatiwada",
    language: "NEPALI",
    countryCode: "np",
    genre: "Mystery & Thriller",
    feedUrl: "https://anchor.fm/s/fddec454/podcast/rss",
    maxEpisodes: 12,
  },
  {
    id: "as_ne_kabijyu",
    title: "Kabijyu Ka Kathaharu",
    author: "Kabijyu Namaskaar",
    language: "NEPALI",
    countryCode: "np",
    genre: "Folklore & Drama",
    feedUrl: "https://anchor.fm/s/ff4f20b8/podcast/rss",
    maxEpisodes: 10,
  },

  // Hindi
  {
    id: "as_hi_kahani_suno",
    title: "Kahani Suno (कहानियाँ व उपन्यास)",
    author: "Sameer Goswami",
    language: "HINDI",
    countryCode: "in",
    genre: "Classic & Novels",
    feedUrl: "https://anchor.fm/s/2ce54f80/podcast/rss",
    maxEpisodes: 14,
  },
  {
    id: "as_hi_horror_nights",
    title: "Horror Nights With Amit Deondi",
    author: "Audio Pitara",
    language: "HINDI",
    countryCode: "in",
    genre: "Horror & Suspense",
    feedUrl: "https://feeds.megaphone.fm/CPP4164107581",
    maxEpisodes: 12,
  },
  {
    id: "as_hi_thriller_india",
    title: "Thriller Stories of India",
    author: "Audio Pitara",
    language: "HINDI",
    countryCode: "in",
    genre: "Mystery & Thriller",
    feedUrl: "https://feeds.megaphone.fm/CPP5504904408",
    maxEpisodes: 12,
  },
  {
    id: "as_hi_manto",
    title: "25 Sarvshreshth Kahaniyan — Manto",
    author: "Audio Pitara",
    language: "HINDI",
    countryCode: "in",
    genre: "Classic & Novels",
    feedUrl: "https://feeds.megaphone.fm/CPP1410196518",
    maxEpisodes: 12,
  },
  {
    id: "as_hi_premchand_karbala",
    title: "Karbala — Munshi Premchand",
    author: "Audio Pitara",
    language: "HINDI",
    countryCode: "in",
    genre: "Classic & Novels",
    feedUrl: "https://feeds.megaphone.fm/CPP6106164080",
    maxEpisodes: 10,
  },
  {
    id: "as_hi_mahabharat",
    title: "Mahabharat Ke Paatra",
    author: "Audio Pitara",
    language: "HINDI",
    countryCode: "in",
    genre: "Folklore & Drama",
    feedUrl: "https://feeds.megaphone.fm/CPP2159378344",
    maxEpisodes: 10,
  },
  {
    id: "as_hi_room_17",
    title: "Room No 17 — Hindi Horror",
    author: "Hubhopper Originals",
    language: "HINDI",
    countryCode: "in",
    genre: "Horror & Suspense",
    feedUrl: "https://feeds.hubhopper.com/1617f5c8a973e0df654c91e7b3e87ebb.rss",
    maxEpisodes: 10,
  },
  {
    id: "as_hi_kids_bedtime",
    title: "Bedtime Stories for Kids (Hindi)",
    author: "Audio Pitara",
    language: "HINDI",
    countryCode: "in",
    genre: "Kids Bedtime",
    feedUrl: "https://feeds.megaphone.fm/CPP5061475365",
    maxEpisodes: 10,
  },
  {
    id: "as_hi_kids_fairy",
    title: "Stories for Kids in Hindi — Fairy Tales & Panchatantra",
    author: "Kids Hindi Tales",
    language: "HINDI",
    countryCode: "in",
    genre: "Kids Bedtime",
    feedUrl: "https://anchor.fm/s/10dae3b8/podcast/rss",
    maxEpisodes: 12,
  },

  // Bengali
  {
    id: "as_bn_babon",
    title: "STORY NIGHTS with Babon",
    author: "Babon",
    language: "BENGALI",
    countryCode: "in",
    genre: "Horror & Suspense",
    feedUrl: "https://feeds.hubhopper.com/43079507fcc303ce794153fc694f3d8d.rss",
    maxEpisodes: 12,
  },
  {
    id: "as_bn_vinno_swader",
    title: "Vinno Swader Galpo — Bengali Mystery & Drama",
    author: "Vinno Swader Galpo",
    language: "BENGALI",
    countryCode: "in",
    genre: "Mystery & Thriller",
    feedUrl: "https://anchor.fm/s/45c52cf0/podcast/rss",
    maxEpisodes: 12,
  },
  {
    id: "as_bn_roll_sound",
    title: "Roll Sound: Goppo — Bengali Audio Stories",
    author: "Roll Sound",
    language: "BENGALI",
    countryCode: "in",
    genre: "Folklore & Drama",
    feedUrl: "https://anchor.fm/s/101ce3cd4/podcast/rss",
    maxEpisodes: 12,
  },

  // Malayalam
  {
    id: "as_ml_mystery",
    title: "Mystery Malayalam Podcast",
    author: "Mystery Malayalam",
    language: "MALAYALAM",
    countryCode: "in",
    genre: "Mystery & Thriller",
    feedUrl: "https://anchor.fm/s/54a7d1f0/podcast/rss",
    maxEpisodes: 12,
  },

  // Tamil
  {
    id: "as_ta_ghost",
    title: "Ghost Stories Tamil — Waran Mahadev",
    author: "Waran Mahadev",
    language: "TAMIL",
    countryCode: "in",
    genre: "Horror & Suspense",
    feedUrl: "https://anchor.fm/s/65ed06d8/podcast/rss",
    maxEpisodes: 12,
  },
  {
    id: "as_ta_kadhai_ketkum",
    title: "Kadhai Ketkum Neram — Tamil Audio Stories",
    author: "Kadhai Ketkum Neram",
    language: "TAMIL",
    countryCode: "in",
    genre: "Folklore & Drama",
    feedUrl: "https://anchor.fm/s/f84e6be8/podcast/rss",
    maxEpisodes: 12,
  },
  {
    id: "as_ta_pesum_kadhai",
    title: "Pesum Kadhai — Tamil Kids Audio Stories",
    author: "Pesum Kadhai",
    language: "TAMIL",
    countryCode: "in",
    genre: "Kids Bedtime",
    feedUrl: "https://anchor.fm/s/289076a8/podcast/rss",
    maxEpisodes: 10,
  },

  // Telugu Kids
  {
    id: "as_te_chitti_potti",
    title: "Chitti Potti Kathalu — Telugu Kids Stories",
    author: "Chitti Potti Kathalu",
    language: "TELUGU",
    countryCode: "in",
    genre: "Kids Bedtime",
    feedUrl: "https://anchor.fm/s/c9c3255c/podcast/rss",
    maxEpisodes: 10,
  },

  // English — Sleep, Classics, Mystery, Horror & Public-Domain LibriVox
  {
    id: "as_en_get_sleepy",
    title: "Get Sleepy: Sleep Meditation & Stories",
    author: "Slumber Studios",
    language: "ENGLISH",
    countryCode: "gb",
    genre: "Deep Sleep",
    feedUrl: "https://feeds.megaphone.fm/SGP8517078272",
    maxEpisodes: 12,
  },
  {
    id: "as_en_nothing_much",
    title: "Nothing Much Happens — Bedtime Stories",
    author: "Kathryn Nicolai",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Deep Sleep",
    feedUrl: "https://feeds.megaphone.fm/SSM2868305742",
    maxEpisodes: 12,
  },
  {
    id: "as_en_sherlock",
    title: "Sherlock Holmes Complete Stories",
    author: "Arthur Conan Doyle (Audio)",
    language: "ENGLISH",
    countryCode: "gb",
    genre: "Mystery & Thriller",
    feedUrl: "https://anchor.fm/s/7a30bf18/podcast/rss",
    maxEpisodes: 14,
  },
  {
    id: "as_en_suspense_otr",
    title: "Suspense — Classic Radio Thrillers",
    author: "Old Time Radio Classics",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Mystery & Thriller",
    feedUrl: "https://www.spreaker.com/show/6935728/episodes/feed",
    maxEpisodes: 12,
  },
  {
    id: "as_en_doorway_nightmare",
    title: "Doorway To Nightmare",
    author: "Nightmare Audio",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Horror & Suspense",
    feedUrl: "https://www.spreaker.com/show/7383286/episodes/feed",
    maxEpisodes: 10,
  },
  {
    id: "as_en_murder_weekly",
    title: "Murder Weekly — Detective Audio",
    author: "Murder Weekly",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Mystery & Thriller",
    feedUrl: "https://www.spreaker.com/show/5960144/episodes/feed",
    maxEpisodes: 10,
  },
  {
    id: "as_en_bad_alibi",
    title: "Bad Alibi — Mystery & Suspense",
    author: "Bad Alibi",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Mystery & Thriller",
    feedUrl: "https://anchor.fm/s/47ddbea8/podcast/rss",
    maxEpisodes: 10,
  },
  {
    id: "as_en_poe_rue_morgue",
    title: "Edgar Allan Poe — The Murders in the Rue Morgue (LibriVox)",
    author: "LibriVox Public Domain",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Classic & Novels",
    feedUrl: "https://www.spreaker.com/show/6961094/episodes/feed",
    maxEpisodes: 10,
  },
  {
    id: "as_en_poe_pym",
    title: "Edgar Allan Poe — Arthur Gordon Pym (LibriVox)",
    author: "LibriVox Public Domain",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Classic & Novels",
    feedUrl: "https://www.spreaker.com/show/6961096/episodes/feed",
    maxEpisodes: 12,
  },
  {
    id: "as_en_poe_poems",
    title: "Edgar Allan Poe — Classic Poems & Tales (LibriVox)",
    author: "LibriVox Public Domain",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Classic & Novels",
    feedUrl: "https://www.spreaker.com/show/6961008/episodes/feed",
    maxEpisodes: 10,
  },

  // Kids Fairy-Tale Audiobooks (English)
  {
    id: "as_en_koala_tots",
    title: "Koala Tots: Bedtime Stories for Kids",
    author: "Koala Kids",
    language: "ENGLISH",
    countryCode: "gb",
    genre: "Kids Bedtime",
    feedUrl: "https://feeds.megaphone.fm/NSR8246508553",
    maxEpisodes: 12,
  },
  {
    id: "as_en_audiorel_kids",
    title: "AudioRel — Fairy Tales & Bedtime Stories",
    author: "AudioRel Kids",
    language: "ENGLISH",
    countryCode: "us",
    genre: "Kids Bedtime",
    feedUrl: "https://www.audiorel.com/podcast/en/feed.xml",
    maxEpisodes: 12,
  },
];

function decodeEntities(raw: string): string {
  let out = raw;
  for (let i = 0; i < 3; i += 1) {
    const next = out
      .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
      .replace(/&nbsp;/gi, " ")
      .replace(/&amp;/gi, "&")
      .replace(/&lt;/gi, "<")
      .replace(/&gt;/gi, ">")
      .replace(/&quot;/gi, '"')
      .replace(/&#39;|&apos;/gi, "'")
      .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(Number(n)))
      .replace(/&#x([0-9a-fA-F]+);/g, (_, h) => String.fromCharCode(parseInt(h, 16)));
    if (next === out) break;
    out = next;
  }
  return out;
}

function stripTags(raw: string): string {
  return decodeEntities(raw)
    .replace(/<br\s*\/?>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/&nbsp;/gi, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function extractTag(block: string, tag: string): string {
  const re = new RegExp(`<${tag}[^>]*>([\\s\\S]*?)<\\/${tag}>`, "i");
  const m = block.match(re);
  return m ? decodeEntities(m[1]).trim() : "";
}

function extractArtwork(xml: string): string {
  const itunes = xml.match(/<itunes:image[^>]+href=["']([^"']+)["']/i);
  if (itunes?.[1]?.startsWith("https://")) return itunes[1].trim();
  const imgTag = xml.match(/<image>[\s\S]*?<url>([\s\S]*?)<\/url>[\s\S]*?<\/image>/i);
  if (imgTag?.[1]) {
    const cleaned = decodeEntities(imgTag[1]).trim();
    if (cleaned.startsWith("https://")) return cleaned;
  }
  return "";
}

function normalizeDuration(raw: string): string {
  const t = raw.trim();
  if (!t) return "Audio";
  if (/^\d+$/.test(t)) {
    const sec = Number(t);
    const h = Math.floor(sec / 3600);
    const m = Math.floor((sec % 3600) / 60);
    if (h > 0) return `${h}h ${m}m`;
    if (m > 0) return `${m} min`;
    return `${sec}s`;
  }
  if (/^\d{1,2}:\d{2}:\d{2}$/.test(t)) return t;
  if (/^\d{1,2}:\d{2}$/.test(t)) return `00:${t.padStart(5, "0")}`;
  return t;
}

function parseRssFeed(spec: FeedSpec, xml: string): AudioStoryShowSeed | null {
  const channelMatch = xml.match(/<channel[^>]*>([\s\S]*)<\/channel>/i);
  const channelXml = channelMatch ? channelMatch[1] : xml;
  const headerXml = channelXml.split(/<item[\s>]/i)[0] || channelXml;

  const artworkUrl = extractArtwork(headerXml) || extractArtwork(channelXml);
  if (!artworkUrl.startsWith("https://")) return null;

  const rawDesc =
    stripTags(extractTag(headerXml, "description")) ||
    stripTags(extractTag(headerXml, "itunes:summary"));
  const description = rawDesc.slice(0, 260);
  const author = stripTags(extractTag(headerXml, "itunes:author")) || spec.author;

  const items = channelXml.match(/<item[\s>][\s\S]*?<\/item>/gi) || [];
  const limit = spec.maxEpisodes ?? 12;
  const episodes: AudioStoryEpisodeSeed[] = [];

  for (const itemXml of items) {
    if (episodes.length >= limit) break;
    const encMatch = itemXml.match(/<enclosure[^>]+url=["']([^"']+)["']/i);
    const audioUrl = encMatch ? decodeEntities(encMatch[1]).trim() : "";
    if (!audioUrl.startsWith("https://")) continue;

    const title = stripTags(extractTag(itemXml, "title")).slice(0, 180);
    if (!title) continue;

    const rawPub = extractTag(itemXml, "pubDate");
    const parsedMs = rawPub ? Date.parse(rawPub) : NaN;
    const publishedAtIso = Number.isFinite(parsedMs)
      ? new Date(parsedMs).toISOString()
      : new Date().toISOString();

    const durationLabel = normalizeDuration(extractTag(itemXml, "itunes:duration"));
    const epDesc = stripTags(
      extractTag(itemXml, "itunes:summary") || extractTag(itemXml, "description")
    ).slice(0, 240);

    episodes.push({
      id: `${spec.id}_ep_${episodes.length + 1}`,
      title,
      audioUrl,
      durationLabel,
      publishedAtIso,
      description: epDesc,
    });
  }

  if (episodes.length === 0) return null;

  return {
    id: spec.id,
    title: spec.title,
    author,
    language: spec.language,
    countryCode: spec.countryCode,
    genre: spec.genre,
    artworkUrl,
    feedUrl: spec.feedUrl,
    description,
    episodeCount: episodes.length,
    episodes,
  };
}

export async function crawlAudioStories(
  previousShows: AudioStoryShowSeed[] = []
): Promise<{
  shows: AudioStoryShowSeed[];
  healthyCount: number;
  failedFeeds: string[];
}> {
  const prevById = new Map(previousShows.map((s) => [s.id, s]));
  const results = new Array<AudioStoryShowSeed | null>(AUDIO_STORY_FEEDS.length).fill(null);
  const failedFeeds: string[] = [];
  let cursor = 0;

  async function worker() {
    while (cursor < AUDIO_STORY_FEEDS.length) {
      const idx = cursor++;
      const spec = AUDIO_STORY_FEEDS[idx];
      try {
        const res = await fetch(spec.feedUrl, {
          headers: { "User-Agent": "SauraTV-AudioCrawler/1.0" },
          signal: AbortSignal.timeout(9000),
        });
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const xml = await res.text();
        const parsed = parseRssFeed(spec, xml);
        if (parsed) {
          results[idx] = parsed;
        } else {
          throw new Error("No HTTPS episodes/artwork");
        }
      } catch (err) {
        failedFeeds.push(`${spec.id} (${err instanceof Error ? err.message : "error"})`);
        const cached = prevById.get(spec.id);
        if (cached && cached.artworkUrl.startsWith("https://") && cached.episodes.length > 0) {
          results[idx] = cached;
        }
      }
    }
  }

  await Promise.all(Array.from({ length: 8 }, worker));

  const shows = results.filter((s): s is AudioStoryShowSeed => s !== null);
  return {
    shows,
    healthyCount: AUDIO_STORY_FEEDS.length - failedFeeds.length,
    failedFeeds,
  };
}
