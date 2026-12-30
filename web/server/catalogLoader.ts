import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));

export type ContentSourceType =
  | "LIVE_TV"
  | "YOUTUBE"
  | "VOD"
  | "TIKTOK"
  | "RADIO_FM"
  | "PODCAST";

export interface CatalogItem {
  id: string;
  name: string;
  countryCode: string;
  countryName: string;
  flagEmoji: string;
  category: string;
  streamUrl: string;
  backupStreamUrl?: string;
  lyngsatPageUrl?: string;
  logoUrl: string;
  language: string;
  audioLanguages: string;
  maturityRating: "G" | "PG" | "PG-13" | "TV-14";
  isFeatured: boolean;
  sourceOrigin: string;
  sourceType: ContentSourceType;
  durationLabel: string;
  creatorHandle: string;
  description: string;
  qualityLabel: string;
  ratingScore: number;
  releaseYear: number;
  genresCsv: string;
  hasCaptions: boolean;
  probeSummary: string;
  seriesId?: string;
  seriesTitle?: string;
  seasonNumber?: number;
  episodeNumber?: number;
  reviewCount: number;
  curatedRank: number;
  acclaimBadge: string;
  xmltvChannelId?: string;
  verificationStatus: "VERIFIED" | "UNVERIFIED";
  criticPositivePct?: number;
  mediaAspectClass?: "POSTER_2_3" | "WIDESCREEN_16_9" | "SQUARE_1_1" | "VERTICAL_9_16";
  availabilityMode?: "PLAYABLE_FREE" | "RADAR_EXTERNAL" | "TRAILER_ONLY";
  watchProvidersCsv?: string;
  editorialSlot?: "NONE" | "HERO" | "RECENT_POSITIVE" | "RELEASE_RADAR" | "STUDY_FEATURED";
  healthStatus?: "PASS" | "UNCHECKED" | "QUARANTINED";
  releaseDateIso?: string;
}

export interface CuratedMovieRanking {
  id: string;
  title: string;
  year: number;
  genres: string[];
  primaryGenre: string;
  languageBucket: string;
  bestRank: number;
  imdbRating: number;
  hindiDubAvailable: boolean;
  ottPlatforms: string[];
  synopsis: string;
  similarTitles: string[];
  posterUrl?: string;
}

export interface EpgProgram {
  id: string;
  channelId: string;
  title: string;
  category: string;
  description: string;
  startTimeMillis: number;
  endTimeMillis: number;
}

const CORE_LIVE_TV_CHANNELS: CatalogItem[] = [
  {
    id: "np_capital_tv",
    name: "Capital TV HD",
    countryCode: "np",
    countryName: "Nepal",
    flagEmoji: "🇳🇵",
    category: "News",
    streamUrl: "https://streaming.tvnepal.com:19360/capitaltv/capitaltv.m3u8",
    backupStreamUrl: "https://streaming.tvnepal.com:19360/capitaltv/720p.m3u8",
    logoUrl: "https://i.imgur.com/hb4bq1t.png",
    language: "Nepali",
    audioLanguages: "Nepali",
    maturityRating: "PG",
    isFeatured: true,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "Capital TV Nepal",
    description: "24/7 Nepali national news, current affairs, and talk programming.",
    qualityLabel: "1080p",
    ratingScore: 4.8,
    releaseYear: 2025,
    genresCsv: "News,Nepali,Live TV,Entertainment",
    hasCaptions: true,
    probeSummary: "HLS 1080p • Nepali Live",
    reviewCount: 680,
    curatedRank: 1,
    acclaimBadge: "Verified Live",
    verificationStatus: "VERIFIED",
  },
  {
    id: "np_tv_today_janakpur",
    name: "TV Today Janakpur",
    countryCode: "np",
    countryName: "Nepal",
    flagEmoji: "🇳🇵",
    category: "Entertainment",
    streamUrl: "https://tvtoday.rpmc.com.np/hls/bipashatech/1_2/index.m3u8",
    logoUrl: "",
    language: "Nepali",
    audioLanguages: "Nepali",
    maturityRating: "PG",
    isFeatured: true,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "TV Today Nepal",
    description: "Regional entertainment, cultural shows, and Nepali live news.",
    qualityLabel: "HD",
    ratingScore: 4.7,
    releaseYear: 2025,
    genresCsv: "Entertainment,News,Nepali,Live TV",
    hasCaptions: true,
    probeSummary: "HLS HD • Nepali Regional Live",
    reviewCount: 430,
    curatedRank: 2,
    acclaimBadge: "Verified Live",
    verificationStatus: "VERIFIED",
  },
  {
    id: "np_divya_darshan",
    name: "Divya Darshan TV HD",
    countryCode: "np",
    countryName: "Nepal",
    flagEmoji: "🇳🇵",
    category: "Devotional",
    streamUrl: "https://live.divyadarshantv.com/hls/0/stream.m3u8",
    logoUrl: "https://i.ibb.co/WWn5gFnp/Divya-Darshan-TV-HD.png",
    language: "Nepali",
    audioLanguages: "Nepali",
    maturityRating: "G",
    isFeatured: true,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "Divya Darshan",
    description: "Peaceful Nepali spiritual broadcasts, bhajans, and cultural heritage.",
    qualityLabel: "1080p",
    ratingScore: 4.7,
    releaseYear: 2025,
    genresCsv: "Devotional,Nepali,Family,Live TV",
    hasCaptions: true,
    probeSummary: "HLS 1080p • Nepali Devotional",
    reviewCount: 390,
    curatedRank: 3,
    acclaimBadge: "Verified Live",
    verificationStatus: "VERIFIED",
  },
  {
    id: "in_aaj_tak",
    name: "Aaj Tak HD",
    countryCode: "in",
    countryName: "India",
    flagEmoji: "🇮🇳",
    category: "News",
    streamUrl: "https://feeds.intoday.in/aajtak/api/aajtakhd/master.m3u8",
    logoUrl:
      "https://xstreamcp-assets-msp.streamready.in/assets/LIVETV/LIVECHANNEL/LIVETV_LIVETVCHANNEL_AAJ_TAK/images/LOGO_HD/image.png",
    language: "Hindi",
    audioLanguages: "Hindi",
    maturityRating: "PG",
    isFeatured: true,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "Aaj Tak",
    description: "India's premier 24-hour Hindi breaking news and headlines channel.",
    qualityLabel: "1080p",
    ratingScore: 4.8,
    releaseYear: 2025,
    genresCsv: "News,Hindi,Live TV",
    hasCaptions: true,
    probeSummary: "HLS 1080p • Hindi Live",
    reviewCount: 1420,
    curatedRank: 4,
    acclaimBadge: "Verified Live",
    xmltvChannelId: "Aaj Tak",
    verificationStatus: "VERIFIED",
  },
  {
    id: "in_abp_news",
    name: "ABP News",
    countryCode: "in",
    countryName: "India",
    flagEmoji: "🇮🇳",
    category: "News",
    streamUrl: "https://abpmitv.akamaized.net/hls/live/2042842/abpnews/master.m3u8",
    logoUrl: "https://dtil.tmsimg.com/assets/s158138_ld_h15_aa.png?lock=720x540",
    language: "Hindi",
    audioLanguages: "Hindi",
    maturityRating: "PG",
    isFeatured: true,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "ABP Network",
    description: "Live national Hindi journalism, debates, and special reports.",
    qualityLabel: "1080p",
    ratingScore: 4.7,
    releaseYear: 2025,
    genresCsv: "News,Hindi,Live TV",
    hasCaptions: true,
    probeSummary: "HLS 1080p • Hindi Live",
    reviewCount: 980,
    curatedRank: 5,
    acclaimBadge: "Verified Live",
    xmltvChannelId: "ABP News",
    verificationStatus: "VERIFIED",
  },
  {
    id: "in_ndtv_india",
    name: "NDTV India",
    countryCode: "in",
    countryName: "India",
    flagEmoji: "🇮🇳",
    category: "News",
    streamUrl:
      "https://ndtvindiaelemarchana.akamaized.net/hls/live/2003679/ndtvindia/master.m3u8",
    logoUrl: "",
    language: "Hindi",
    audioLanguages: "Hindi",
    maturityRating: "PG",
    isFeatured: false,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "NDTV",
    description: "In-depth Hindi news analysis, documentaries, and special features.",
    qualityLabel: "1080p",
    ratingScore: 4.7,
    releaseYear: 2025,
    genresCsv: "News,Hindi,Documentary",
    hasCaptions: true,
    probeSummary: "HLS 1080p • Hindi",
    reviewCount: 860,
    curatedRank: 6,
    acclaimBadge: "Verified Live",
    xmltvChannelId: "NDTV India",
    verificationStatus: "VERIFIED",
  },
  {
    id: "in_ndtv_24x7",
    name: "NDTV 24x7",
    countryCode: "in",
    countryName: "India",
    flagEmoji: "🇮🇳",
    category: "News",
    streamUrl:
      "https://ndtv24x7elemarchana.akamaized.net/hls/live/2003678/ndtv24x7/master.m3u8",
    logoUrl: "https://www.lyngsat.com/logo/tv/nn/ndtv_24x7.png",
    language: "English",
    audioLanguages: "English,Hindi",
    maturityRating: "PG",
    isFeatured: false,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "NDTV",
    description: "24x7 English news broadcast covering India and global affairs.",
    qualityLabel: "1080p",
    ratingScore: 4.7,
    releaseYear: 2025,
    genresCsv: "News,Hindi,Documentary",
    hasCaptions: true,
    probeSummary: "HLS 1080p • English & Hindi",
    reviewCount: 740,
    curatedRank: 7,
    acclaimBadge: "Verified Live",
    xmltvChannelId: "NDTV 24x7",
    verificationStatus: "VERIFIED",
  },
  {
    id: "in_and_tv",
    name: "&TV International",
    countryCode: "in",
    countryName: "India",
    flagEmoji: "🇮🇳",
    category: "Entertainment",
    streamUrl:
      "https://3f56f997.wurl.com/master/f36d25e7e52f1ba8d7e56eb859c636563214f541/U2Ftc3VuZy1nYl9BbmRUVl9ITFM/playlist.m3u8",
    logoUrl: "https://www.lyngsat.com/logo/tv/aa/and_tv_in.png",
    language: "Hindi",
    audioLanguages: "Hindi",
    maturityRating: "PG",
    isFeatured: true,
    sourceOrigin: "SauraTV Broadcast",
    sourceType: "LIVE_TV",
    durationLabel: "LIVE",
    creatorHandle: "Zee Entertainment",
    description: "Popular Hindi family dramas, comedy serials, and weekend entertainment.",
    qualityLabel: "1080p",
    ratingScore: 4.7,
    releaseYear: 2025,
    genresCsv: "Entertainment,Drama,Hindi,Live TV",
    hasCaptions: true,
    probeSummary: "HLS 1080p • Hindi",
    reviewCount: 890,
    curatedRank: 8,
    acclaimBadge: "Verified Live",
    verificationStatus: "VERIFIED",
  },
  {
    id: "sports_portal_icc",
    name: "ICC.tv Official Cricket Portal",
    countryCode: "gl",
    countryName: "Global",
    flagEmoji: "🏏",
    category: "Sports",
    streamUrl: "https://www.icc.tv/",
    logoUrl: "",
    language: "English",
    audioLanguages: "English,Hindi",
    maturityRating: "G",
    isFeatured: true,
    sourceOrigin: "Partner Sports Portal",
    sourceType: "LIVE_TV",
    durationLabel: "PORTAL",
    creatorHandle: "ICC Official",
    description: "Official ICC live cricket streaming and tournament highlights portal.",
    qualityLabel: "4K",
    ratingScore: 4.9,
    releaseYear: 2025,
    genresCsv: "Sports,Cricket,Live TV",
    hasCaptions: true,
    probeSummary: "Official Partner Portal • icc.tv",
    reviewCount: 2100,
    curatedRank: 9,
    acclaimBadge: "Official Partner",
    verificationStatus: "VERIFIED",
  },
  {
    id: "sports_portal_fifa",
    name: "FIFA+ Global Football",
    countryCode: "gl",
    countryName: "Global",
    flagEmoji: "⚽",
    category: "Sports",
    streamUrl: "https://www.plus.fifa.com/",
    logoUrl: "",
    language: "English",
    audioLanguages: "English",
    maturityRating: "G",
    isFeatured: true,
    sourceOrigin: "Partner Sports Portal",
    sourceType: "LIVE_TV",
    durationLabel: "PORTAL",
    creatorHandle: "FIFA+",
    description: "Official FIFA+ live football matches, archives, and original docs.",
    qualityLabel: "1080p",
    ratingScore: 4.8,
    releaseYear: 2025,
    genresCsv: "Sports,Football,Live TV",
    hasCaptions: true,
    probeSummary: "Official Partner Portal • plus.fifa.com",
    reviewCount: 1850,
    curatedRank: 10,
    acclaimBadge: "Official Partner",
    verificationStatus: "VERIFIED",
  },
  {
    id: "radio_seed_ujyaalo",
    name: "Ujyaalo 90 Network (Kathmandu)",
    countryCode: "np",
    countryName: "Nepal",
    flagEmoji: "🇳🇵",
    category: "Radio & News",
    streamUrl: "https://stream.zeno.fm/h527zwd11uquv",
    logoUrl: "",
    language: "Nepali",
    audioLanguages: "Nepali",
    maturityRating: "G",
    isFeatured: true,
    sourceOrigin: "Radio Seed",
    sourceType: "RADIO_FM",
    durationLabel: "LIVE FM",
    creatorHandle: "Ujyaalo FM 90 MHz",
    description: "Nepal's leading live radio network for news, analysis, and Nepali music.",
    qualityLabel: "AAC",
    ratingScore: 4.9,
    releaseYear: 2025,
    genresCsv: "Radio,News,Nepali",
    hasCaptions: false,
    probeSummary: "Live Radio • 90.0 FM",
    reviewCount: 540,
    curatedRank: 11,
    acclaimBadge: "Live FM",
    verificationStatus: "VERIFIED",
  },
  {
    id: "radio_seed_bbc_ws",
    name: "BBC World Service Radio",
    countryCode: "gb",
    countryName: "United Kingdom",
    flagEmoji: "🇬🇧",
    category: "Radio & News",
    streamUrl: "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service",
    logoUrl: "",
    language: "English",
    audioLanguages: "English",
    maturityRating: "G",
    isFeatured: true,
    sourceOrigin: "Radio Seed",
    sourceType: "RADIO_FM",
    durationLabel: "LIVE FM",
    creatorHandle: "BBC World Service",
    description: "Global breaking news, investigative features, and science round-the-clock.",
    qualityLabel: "MP3",
    ratingScore: 4.9,
    releaseYear: 2025,
    genresCsv: "Radio,News,English",
    hasCaptions: false,
    probeSummary: "Live Radio • Global Stream",
    reviewCount: 920,
    curatedRank: 12,
    acclaimBadge: "Live FM",
    verificationStatus: "VERIFIED",
  },
];

export const CURATED_NEPALI_RECENT_TOP: CuratedMovieRanking[] = [
  {
    id: "curated_np_purna_bahadur_2024",
    title: "Purna Bahadur Ko Sarangi",
    year: 2024,
    genres: ["Drama", "Family", "Nepali"],
    primaryGenre: "Drama",
    languageBucket: "Nepali",
    bestRank: 1,
    imdbRating: 8.9,
    hindiDubAvailable: false,
    ottPlatforms: ["Official Release Guide", "YouTube Trailer"],
    synopsis:
      "Record-breaking Nepali emotional drama celebrating a Gandharva father's sacrifice and music.",
    similarTitles: ["Jaari", "Mahapurush", "Prakash"],
  },
  {
    id: "curated_np_12_gaun_2024",
    title: "12 Gaun",
    year: 2024,
    genres: ["Action", "Thriller", "Nepali"],
    primaryGenre: "Action",
    languageBucket: "Nepali",
    bestRank: 2,
    imdbRating: 8.1,
    hindiDubAvailable: false,
    ottPlatforms: ["Official Release Guide", "YouTube Trailer"],
    synopsis: "High-voltage Nepali action thriller starring Biraj Bhatta and Samir Bhatta.",
    similarTitles: ["Dimag Kharab", "Kabaddi 4"],
  },
  {
    id: "curated_np_shambhala_2024",
    title: "Shambhala",
    year: 2024,
    genres: ["Drama", "Mystery", "Nepali"],
    primaryGenre: "Mystery",
    languageBucket: "Nepali",
    bestRank: 3,
    imdbRating: 7.9,
    hindiDubAvailable: false,
    ottPlatforms: ["Berlinale Selection", "Official Guide"],
    synopsis:
      "Critically acclaimed Himalayan mystery drama following a pregnant woman searching for her missing husband.",
    similarTitles: ["Purna Bahadur Ko Sarangi", "Jaari"],
  },
  {
    id: "curated_np_chhakka_panja_5_2024",
    title: "Chhakka Panja 5",
    year: 2024,
    genres: ["Comedy", "Drama", "Nepali"],
    primaryGenre: "Comedy",
    languageBucket: "Nepali",
    bestRank: 4,
    imdbRating: 7.6,
    hindiDubAvailable: false,
    ottPlatforms: ["Official Release Guide", "YouTube Trailer"],
    synopsis: "Fifth installment of Nepal's blockbuster social satire and comedy franchise.",
    similarTitles: ["Mahapurush", "Kabaddi 4"],
  },
  {
    id: "curated_np_dimag_kharab_2023",
    title: "Dimag Kharab",
    year: 2023,
    genres: ["Thriller", "Drama", "Comedy", "Nepali"],
    primaryGenre: "Thriller",
    languageBucket: "Nepali",
    bestRank: 5,
    imdbRating: 8.0,
    hindiDubAvailable: false,
    ottPlatforms: ["Official Release Guide", "YouTube Trailer"],
    synopsis: "Sharp political-thriller drama starring Dayahang Rai and Khagendra Lamichhane.",
    similarTitles: ["Jaari", "12 Gaun"],
  },
  {
    id: "curated_np_jaari_2023",
    title: "Jaari",
    year: 2023,
    genres: ["Drama", "Romance", "Nepali"],
    primaryGenre: "Drama",
    languageBucket: "Nepali",
    bestRank: 6,
    imdbRating: 8.1,
    hindiDubAvailable: false,
    ottPlatforms: ["Official Release Guide", "YouTube Trailer"],
    synopsis:
      "Celebrated Limbu-culture romantic drama rooted in love, pride, and reconciliation.",
    similarTitles: ["Purna Bahadur Ko Sarangi", "Prakash"],
  },
  {
    id: "curated_np_mahapurush_2022",
    title: "Mahapurush",
    year: 2022,
    genres: ["Comedy", "Drama", "Family", "Nepali"],
    primaryGenre: "Comedy",
    languageBucket: "Nepali",
    bestRank: 7,
    imdbRating: 8.2,
    hindiDubAvailable: false,
    ottPlatforms: ["Official Release Guide", "YouTube Trailer"],
    synopsis:
      "Heartwarming Nepali comedy-drama about late-life companionship and family bonds.",
    similarTitles: ["Chhakka Panja 5", "Purna Bahadur Ko Sarangi"],
  },
  {
    id: "curated_np_prakash_2022",
    title: "Prakash",
    year: 2022,
    genres: ["Drama", "Nepali"],
    primaryGenre: "Drama",
    languageBucket: "Nepali",
    bestRank: 8,
    imdbRating: 8.3,
    hindiDubAvailable: false,
    ottPlatforms: ["Official Release Guide", "YouTube Trailer"],
    synopsis:
      "Powerful social drama following a young man from Jumla striving to become a teacher.",
    similarTitles: ["Purna Bahadur Ko Sarangi", "Jaari"],
  },
];

function findAssetPath(fileName: string): string | null {
  const candidates = [
    path.resolve(process.cwd(), "../app/src/main/assets", fileName),
    path.resolve(process.cwd(), "app/src/main/assets", fileName),
    path.resolve(__dirname, "../../app/src/main/assets", fileName),
    path.resolve(__dirname, "../data", fileName),
  ];
  for (const candidate of candidates) {
    if (fs.existsSync(candidate)) {
      return candidate;
    }
  }
  return null;
}

function parseCsvRow(line: string): string[] {
  const cells: string[] = [];
  let current = "";
  let inQuotes = false;
  for (let i = 0; i < line.length; i += 1) {
    const ch = line[i];
    if (ch === '"') {
      if (inQuotes && line[i + 1] === '"') {
        current += '"';
        i += 1;
      } else {
        inQuotes = !inQuotes;
      }
    } else if (ch === "," && !inQuotes) {
      cells.push(current.trim());
      current = "";
    } else {
      current += ch;
    }
  }
  cells.push(current.trim());
  return cells;
}

let cachedCatalog: CatalogItem[] | null = null;
let cachedRankings: CuratedMovieRanking[] | null = null;

export function loadCuratedCinemaRankings(): CuratedMovieRanking[] {
  if (cachedRankings) return cachedRankings;

  const csvPath = findAssetPath("ott_all_movies_combined.csv");
  const byTitle = new Map<string, CuratedMovieRanking>();

  for (const nep of CURATED_NEPALI_RECENT_TOP) {
    byTitle.set(nep.title.toLowerCase(), nep);
  }

  if (csvPath) {
    const raw = fs.readFileSync(csvPath, "utf8");
    const lines = raw.split(/\r?\n/).filter((l) => l.trim().length > 0);
    for (let i = 1; i < lines.length; i += 1) {
      const cols = parseCsvRow(lines[i]);
      if (cols.length < 5) continue;
      const [genre, language, rankStr, title, yearStr, imdbStr = "", hindiDub = "", ott = ""] = cols;
      if (!title) continue;

      const rank = Number.parseInt(rankStr, 10) || 99;
      const year = Number.parseInt(yearStr, 10) || 2020;
      const imdbRating = Number.parseFloat(imdbStr) || 7.6;
      const key = `${title.toLowerCase()}__${year}`;

      const existing = byTitle.get(key);
      if (existing) {
        if (!existing.genres.includes(genre)) existing.genres.push(genre);
        existing.bestRank = Math.min(existing.bestRank, rank);
      } else {
        byTitle.set(key, {
          id: `rank_${key.replace(/[^a-z0-9]+/g, "_")}`,
          title,
          year,
          genres: [genre],
          primaryGenre: genre || "Drama",
          languageBucket: language || "English (Hollywood)",
          bestRank: rank,
          imdbRating,
          hindiDubAvailable: hindiDub.toLowerCase() === "yes" || hindiDub.toLowerCase() === "true",
          ottPlatforms: ott ? ott.split(/[|/;]/).map((s) => s.trim()).filter(Boolean) : [],
          synopsis: `${genre} showcase (${year}) • Curated Rank #${rank} in ${language}.`,
          similarTitles: [],
        });
      }
    }
  }

  cachedRankings = Array.from(byTitle.values());
  return cachedRankings;
}

export function loadVerifiedCatalog(): CatalogItem[] {
  if (cachedCatalog) return cachedCatalog;

  const byId = new Map<string, CatalogItem>();
  for (const ch of CORE_LIVE_TV_CHANNELS) {
    byId.set(ch.id, ch);
  }

  const catalogPath = findAssetPath("vyora_verified_catalog.json");
  if (catalogPath) {
    try {
      const raw = JSON.parse(fs.readFileSync(catalogPath, "utf8")) as Array<Partial<CatalogItem>>;
      for (const item of raw) {
        if (!item.id || !item.streamUrl) continue;
        // Fix any legacy 4K MP4 naming anomalies as verified in Android
        const streamUrl = item.streamUrl.replace(".ia.mp4", ".mp4");
        byId.set(item.id, {
          id: item.id,
          name: item.name || "SauraTV Stream",
          countryCode: (item.countryCode || "gl").toLowerCase(),
          countryName: item.countryName || "Global",
          flagEmoji: item.flagEmoji || "🌐",
          category: item.category || "Entertainment",
          streamUrl,
          backupStreamUrl: item.backupStreamUrl,
          lyngsatPageUrl: item.lyngsatPageUrl,
          logoUrl: item.logoUrl || "",
          language: item.language || "English",
          audioLanguages: item.audioLanguages || item.language || "English",
          maturityRating: (item.maturityRating as CatalogItem["maturityRating"]) || "PG",
          isFeatured: Boolean(item.isFeatured),
          sourceOrigin: item.sourceOrigin || "Verified Bundle",
          sourceType: (item.sourceType as ContentSourceType) || "VOD",
          durationLabel: item.durationLabel || "HD",
          creatorHandle: item.creatorHandle || "SauraTV",
          description: (item.description || "").replace(/Vyora\s*TV|VYORATV|Prism\s*TV|sauraTV/gi, "SauraTV"),
          qualityLabel: item.qualityLabel || "1080p",
          ratingScore: typeof item.ratingScore === "number" ? item.ratingScore : 4.5,
          releaseYear: typeof item.releaseYear === "number" ? item.releaseYear : 2020,
          genresCsv: item.genresCsv || item.category || "Entertainment",
          hasCaptions: Boolean(item.hasCaptions),
          probeSummary: item.probeSummary || "Verified Stream",
          seriesId: item.seriesId || undefined,
          seriesTitle: item.seriesTitle || undefined,
          seasonNumber: typeof item.seasonNumber === "number" ? item.seasonNumber : undefined,
          episodeNumber: typeof item.episodeNumber === "number" ? item.episodeNumber : undefined,
          reviewCount: typeof item.reviewCount === "number" ? item.reviewCount : 100,
          curatedRank: typeof item.curatedRank === "number" ? item.curatedRank : 999,
          acclaimBadge: item.acclaimBadge || "",
          xmltvChannelId: item.xmltvChannelId,
          verificationStatus: "VERIFIED",
        });
      }
    } catch (err) {
      console.error("Failed parsing vyora_verified_catalog.json:", err);
    }
  }

  cachedCatalog = Array.from(byId.values());
  return cachedCatalog;
}

const EPG_TEMPLATES: Record<string, string[]> = {
  News: [
    "Morning Headlines & Brief",
    "World Desk Live",
    "Ground Report Special",
    "Prime Time Debate",
    "Business & Markets Update",
    "Late Night Edition",
  ],
  Sports: [
    "Live Match Coverage",
    "Post-Match Tactical Analysis",
    "Classic Finals Replay",
    "World Sports Tonight",
    "Champions Highlights",
    "Inside the Locker Room",
  ],
  Movies: [
    "Afternoon Feature Film",
    "Directors Cut Showcase",
    "Weekend Blockbuster Hour",
    "Critics Choice Cinema",
    "Late Night Classic Vault",
    "World Cinema Spotlight",
  ],
  Music: [
    "Top Charts Non-Stop",
    "Acoustic Sessions",
    "Retro Golden Hits",
    "Indie & Fusion Lounge",
    "Global Beats Live",
    "Midnight Chill Playlist",
  ],
  Devotional: [
    "Morning Aarti & Chants",
    "Spiritual Reflections",
    "Sacred Music Hour",
    "Evening Sandhya Live",
    "Wisdom & Discourses",
    "Peaceful Bhajan Retreat",
  ],
  Kids: [
    "Morning Cartoon Express",
    "Adventure Club",
    "Storytime & Crafts",
    "Animated Laughs",
    "Junior Science Quest",
    "Gentle Bedtime Toons",
  ],
  Entertainment: [
    "Midday Talk & Culture",
    "Drama Series Hour",
    "Comedy Night Special",
    "Celebrity Spotlight",
    "Prime Variety Show",
    "Encore Replay",
  ],
};

function hashSeed(input: string): number {
  let h = 0;
  for (let i = 0; i < input.length; i += 1) {
    h = (h * 31 + input.charCodeAt(i)) >>> 0;
  }
  return h;
}

export function generateRollingEpg(channels: CatalogItem[], nowMs = Date.now()): EpgProgram[] {
  const liveChannels = channels.filter((c) => c.sourceType === "LIVE_TV").slice(0, 140);
  const blockMs = 60 * 60 * 1000;
  const currentSlot = Math.floor(nowMs / blockMs) * blockMs;
  const programs: EpgProgram[] = [];

  for (const ch of liveChannels) {
    const pool = EPG_TEMPLATES[ch.category] || EPG_TEMPLATES.Entertainment;
    const seed = hashSeed(ch.id);
    for (let slot = 0; slot < 4; slot += 1) {
      const start = currentSlot + slot * blockMs;
      const end = start + blockMs;
      const template = pool[(seed + slot) % pool.length];
      const title = slot === 0 ? `${template} • ${ch.language}` : template;
      programs.push({
        id: `epg_${ch.id}_${start}`,
        channelId: ch.id,
        title,
        category: ch.category,
        description: ch.description || `Live ${ch.language} ${ch.category.toLowerCase()} on ${ch.name}.`,
        startTimeMillis: start,
        endTimeMillis: end,
      });
    }
  }

  return programs;
}
