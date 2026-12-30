import dns from "node:dns/promises";
import net from "node:net";

const BLOCKED_STREAM_HOSTS = [
  "jmp2.uk",
  "ustvgo",
  "123tv",
  "cricfree",
  "vipleague",
  "metadata.google.internal",
  "metadata.goog",
];

export function isPrivateIpAddress(rawIp: string): boolean {
  const ip = rawIp.trim().toLowerCase().replace(/^\[|\]$/g, "");
  if (!ip) return true;

  if (ip.startsWith("::ffff:")) {
    return isPrivateIpAddress(ip.slice(7));
  }

  const version = net.isIP(ip);
  if (version === 4) {
    const parts = ip.split(".").map((n) => Number.parseInt(n, 10));
    if (parts.length !== 4 || parts.some((n) => Number.isNaN(n) || n < 0 || n > 255)) {
      return true;
    }
    const [a, b] = parts;
    if (a === 0 || a === 10 || a === 127) return true;
    if (a === 169 && b === 254) return true;
    if (a === 172 && b >= 16 && b <= 31) return true;
    if (a === 192 && b === 168) return true;
    if (a === 100 && b >= 64 && b <= 127) return true;
    if (a >= 224) return true;
    return false;
  }

  if (version === 6) {
    if (ip === "::" || ip === "::1") return true;
    if (ip.startsWith("fc") || ip.startsWith("fd")) return true; // ULA
    if (ip.startsWith("fe80:") || ip.startsWith("fe8") || ip.startsWith("fe9") || ip.startsWith("fea") || ip.startsWith("feb")) {
      return true; // Link-local
    }
    if (ip.startsWith("ff")) return true; // Multicast
    return false;
  }

  return true;
}

export interface ValidatedUrlResult {
  url: URL;
  resolvedHost: string;
}

export function validateUrlSyntax(rawUrl: string): URL {
  const trimmed = rawUrl.trim();
  if (!trimmed || trimmed.length > 2048) {
    throw new Error("Invalid or oversized stream URL");
  }
  const parsed = new URL(trimmed);
  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    throw new Error("Only HTTP and HTTPS streams are supported");
  }
  const hostLower = parsed.hostname.toLowerCase();
  if (
    hostLower === "localhost" ||
    hostLower.endsWith(".local") ||
    hostLower.endsWith(".internal") ||
    BLOCKED_STREAM_HOSTS.some((blocked) => hostLower.includes(blocked))
  ) {
    throw new Error("Blocked or restricted stream host");
  }
  return parsed;
}

export async function validateSafeExternalUrl(rawUrl: string): Promise<ValidatedUrlResult> {
  const parsed = validateUrlSyntax(rawUrl);
  const host = parsed.hostname;

  if (net.isIP(host) !== 0) {
    if (isPrivateIpAddress(host)) {
      throw new Error("Private or loopback IP streams are blocked");
    }
    return { url: parsed, resolvedHost: host };
  }

  const records = await dns.lookup(host, { all: true, verbatim: true });
  if (!records || records.length === 0) {
    throw new Error("Could not resolve stream hostname");
  }
  for (const record of records) {
    if (isPrivateIpAddress(record.address)) {
      throw new Error("Resolved IP belongs to a restricted network range");
    }
  }
  return { url: parsed, resolvedHost: records[0].address };
}
