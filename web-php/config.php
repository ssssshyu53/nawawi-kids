<?php
declare(strict_types=1);

/**
 * Sunnah Kids PHP Edition — Configuration for algohari.com
 * Drop this folder anywhere on PHP 7.4+ / PHP 8.x hosting (e.g. https://algohari.com/sunnah-kids/).
 */

const APP_TITLE = 'السنة النبوية للأطفال';
const APP_SUBTITLE = 'منصة تفاعلية لحفظ وفهم السنة النبوية — موقع الشيخ أحمد الجوهري';
const PARENT_SITE_NAME = 'موقع الشيخ أحمد الجوهري';
const PARENT_SITE_URL = 'https://algohari.com';
const APP_VERSION = '1.0.0';

/**
 * Resolve an asset path safely:
 * 1) Standalone deployed assets inside ./assets/
 * 2) Monorepo fallback inside ../app/src/main/assets/
 */
function sunnah_resolve_asset(string $relativePath): ?string
{
    $clean = ltrim(str_replace(['\\', "\0"], ['/', ''], $relativePath), '/');
    if ($clean === '' || strpos($clean, '..') !== false) {
        return null;
    }

    // Normalize Android JSON prefixes like "assets/audio/h01.mp3"
    if (strpos($clean, 'assets/') === 0) {
        $clean = substr($clean, 7);
    }

    // Book cover aliases -> bundled covers/ or Android res/drawable/
    $coverMap = [
        'covers/mojam.jpg'  => 'img_book_mojam_1796881614846.jpg',
        'covers/nawawi.jpg' => 'img_book_nawawi_1796881613011.jpg',
        'covers/umdah.jpg'  => 'img_book_umdah_1796881616259.jpg',
        'covers/riyad.jpg'  => 'img_book_riyad_1796881616736.jpg',
        'covers/jawami.jpg' => 'img_book_jawami_1796881618233.jpg',
        'covers/icon.png'   => 'ic_baraem_app_icon.png',
    ];

    $candidates = [
        __DIR__ . '/assets/' . $clean,
        __DIR__ . '/../app/src/main/assets/' . $clean,
    ];

    if (isset($coverMap[$clean])) {
        $candidates[] = __DIR__ . '/../app/src/main/res/drawable/' . $coverMap[$clean];
    }

    foreach ($candidates as $path) {
        if (is_file($path) && is_readable($path)) {
            $real = realpath($path);
            if ($real !== false) {
                return $real;
            }
        }
    }

    return null;
}

/**
 * Return directory containing coloring book .webp files (deployed or monorepo fallback).
 */
function sunnah_coloring_dir(): ?string
{
    $dirs = [
        __DIR__ . '/assets/coloring',
        __DIR__ . '/../app/src/main/assets/coloring',
    ];
    foreach ($dirs as $d) {
        if (is_dir($d)) {
            return realpath($d) ?: $d;
        }
    }
    return null;
}
