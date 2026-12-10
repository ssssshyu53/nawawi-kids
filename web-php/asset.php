<?php
declare(strict_types=1);

require_once __DIR__ . '/config.php';

/**
 * Streams media assets (MP3 with HTTP Range seeking, WebP, PNG, JPG, TTF)
 * safely from ./assets/ (standalone) or ../app/src/main/assets/ (monorepo).
 */

$file = isset($_GET['f']) ? (string)$_GET['f'] : '';
$resolved = sunnah_resolve_asset($file);

if ($resolved === null) {
    http_response_code(404);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'Asset not found';
    exit;
}

$ext = strtolower(pathinfo($resolved, PATHINFO_EXTENSION));
$mimeTypes = [
    'mp3'  => 'audio/mpeg',
    'webp' => 'image/webp',
    'png'  => 'image/png',
    'jpg'  => 'image/jpeg',
    'jpeg' => 'image/jpeg',
    'ttf'  => 'font/ttf',
    'json' => 'application/json; charset=utf-8',
    'svg'  => 'image/svg+xml',
];

if (!isset($mimeTypes[$ext])) {
    http_response_code(403);
    exit;
}

$size = filesize($resolved);
$mtime = filemtime($resolved) ?: time();
$etag = '"' . md5($resolved . '|' . $size . '|' . $mtime) . '"';

header('Content-Type: ' . $mimeTypes[$ext]);
header('Cache-Control: public, max-age=2592000');
header('ETag: ' . $etag);
header('Accept-Ranges: bytes');
header('X-Content-Type-Options: nosniff');

if (isset($_SERVER['HTTP_IF_NONE_MATCH']) && trim($_SERVER['HTTP_IF_NONE_MATCH']) === $etag) {
    http_response_code(304);
    exit;
}

// Support HTTP Range requests for smooth MP3 audio seeking in all browsers
$start = 0;
$end = $size - 1;

if (isset($_SERVER['HTTP_RANGE']) && preg_match('/bytes=(\d*)-(\d*)/i', $_SERVER['HTTP_RANGE'], $matches)) {
    if ($matches[1] !== '') {
        $start = (int)$matches[1];
    }
    if ($matches[2] !== '') {
        $end = (int)$matches[2];
    }
    if ($start > $end || $start >= $size) {
        http_response_code(416);
        header("Content-Range: bytes */{$size}");
        exit;
    }
    if ($end >= $size) {
        $end = $size - 1;
    }
    $length = $end - $start + 1;
    http_response_code(206);
    header("Content-Range: bytes {$start}-{$end}/{$size}");
    header("Content-Length: {$length}");
} else {
    $length = $size;
    header("Content-Length: {$length}");
}

$fp = fopen($resolved, 'rb');
if ($fp === false) {
    http_response_code(500);
    exit;
}

if ($start > 0) {
    fseek($fp, $start);
}

$remaining = $length;
$chunkSize = 65536;
while ($remaining > 0 && !feof($fp)) {
    $read = min($chunkSize, $remaining);
    $buf = fread($fp, $read);
    if ($buf === false) {
        break;
    }
    echo $buf;
    $remaining -= strlen($buf);
}
fclose($fp);
