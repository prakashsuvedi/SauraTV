import assert from "node:assert/strict";
import test from "node:test";
import { rewriteDashManifest, rewriteHlsManifest } from "../dist-server/manifestRewriter.js";
import { isPrivateIpAddress, validateUrlSyntax } from "../dist-server/security.js";

test("SSRF guard rejects loopback, private IPv4/IPv6, metadata, and blocked restream domains", () => {
  assert.equal(isPrivateIpAddress("127.0.0.1"), true);
  assert.equal(isPrivateIpAddress("10.0.0.5"), true);
  assert.equal(isPrivateIpAddress("172.16.4.1"), true);
  assert.equal(isPrivateIpAddress("192.168.1.25"), true);
  assert.equal(isPrivateIpAddress("169.254.169.254"), true);
  assert.equal(isPrivateIpAddress("::1"), true);
  assert.equal(isPrivateIpAddress("fe80::1"), true);
  assert.equal(isPrivateIpAddress("::ffff:127.0.0.1"), true);
  assert.equal(isPrivateIpAddress("8.8.8.8"), false);

  assert.throws(() => validateUrlSyntax("http://localhost:8080/live.m3u8"));
  assert.throws(() => validateUrlSyntax("https://example.jmp2.uk/live.m3u8"));
  assert.throws(() => validateUrlSyntax("file:///etc/passwd"));
  assert.doesNotThrow(() =>
    validateUrlSyntax("https://feeds.intoday.in/aajtak/api/aajtakhd/master.m3u8")
  );
});

test("HLS manifest rewriter routes variant playlists to manifest proxy and segments/keys to stream proxy", () => {
  const sampleM3u8 = [
    "#EXTM3U",
    '#EXT-X-KEY:METHOD=AES-128,URI="keys/enc.key"',
    "#EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=1280x720",
    "720p/index.m3u8",
    "#EXTINF:6.0,",
    "seg001.ts",
  ].join("\n");

  const rewritten = rewriteHlsManifest(
    sampleM3u8,
    "https://cdn.example.com/live/master.m3u8"
  );

  assert.match(
    rewritten,
    /\/api\/proxy\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Flive%2Fkeys%2Fenc\.key/
  );
  assert.match(
    rewritten,
    /\/api\/proxy\/manifest\?url=https%3A%2F%2Fcdn\.example\.com%2Flive%2F720p%2Findex\.m3u8/
  );
  assert.match(
    rewritten,
    /\/api\/proxy\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Flive%2Fseg001\.ts/
  );
});

test("DASH manifest rewriter proxies BaseURL elements safely", () => {
  const sampleMpd = `<?xml version="1.0"?><MPD><BaseURL>media/hd/</BaseURL></MPD>`;
  const rewritten = rewriteDashManifest(sampleMpd, "https://cdn.example.com/dash/stream.mpd");
  assert.match(
    rewritten,
    /\/api\/proxy\/stream\?url=https%3A%2F%2Fcdn\.example\.com%2Fdash%2Fmedia%2Fhd%2F/
  );
});
