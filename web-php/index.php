<?php
declare(strict_types=1);
require_once __DIR__ . '/config.php';

$isEmbed = isset($_GET['embed']) && ($_GET['embed'] === '1' || $_GET['embed'] === 'true');
$initialTab = isset($_GET['tab']) ? preg_replace('/[^a-z]/', '', strtolower((string)$_GET['tab'])) : 'study';
if (!in_array($initialTab, ['study', 'quiz', 'practice', 'coloring', 'stories'], true)) {
    $initialTab = 'study';
}
$initialBook = isset($_GET['book']) ? preg_replace('/[^a-z0-9_]/', '', strtolower((string)$_GET['book'])) : '';
$initialHadith = isset($_GET['hadith']) ? max(0, (int)$_GET['hadith']) : 0;
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
    <title><?= htmlspecialchars(APP_TITLE . ' — ' . PARENT_SITE_NAME, ENT_QUOTES, 'UTF-8') ?></title>
    <meta name="description" content="<?= htmlspecialchars(APP_SUBTITLE, ENT_QUOTES, 'UTF-8') ?>">
    <link rel="icon" type="image/png" href="asset.php?f=covers/icon.png">
    <link rel="stylesheet" href="assets/css/style.css?v=<?= urlencode(APP_VERSION) ?>.4">
</head>
<body class="<?= $isEmbed ? 'is-embed' : '' ?>"
      data-initial-tab="<?= htmlspecialchars($initialTab, ENT_QUOTES, 'UTF-8') ?>"
      data-initial-book="<?= htmlspecialchars($initialBook, ENT_QUOTES, 'UTF-8') ?>"
      data-initial-hadith="<?= $initialHadith ?>">

<!-- Floating Ambient Clouds & Twinkling Stars Layer -->
<div class="sky-ambient" aria-hidden="true">
    <span class="cloud c1"></span>
    <span class="cloud c2"></span>
    <span class="cloud c3"></span>
    <span class="twinkle t1">✦</span>
    <span class="twinkle t2">★</span>
    <span class="twinkle t3">✦</span>
</div>

<div class="app-shell">
    <?php if (!$isEmbed): ?>
    <div class="parent-site-bar">
        <span>🛡️ بيئة آمنة ١٠٠٪ للأطفال بدون إعلانات • تابعة لموقع</span>
        <a href="<?= htmlspecialchars(PARENT_SITE_URL, ENT_QUOTES, 'UTF-8') ?>" target="_blank" rel="noopener"><?= htmlspecialchars(PARENT_SITE_NAME, ENT_QUOTES, 'UTF-8') ?> (algohari.com) ↗</a>
    </div>
    <?php endif; ?>

    <!-- MODERN PLAYFUL KIDS WEB PORTAL HEADER (Desktop Full Nav + Mobile Compact Bar) -->
    <header class="hub-topbar" id="hubTopBar">
        <div class="portal-nav-inner">
            <!-- Brand & Mascot Identity -->
            <button type="button" class="portal-brand" id="btnBrandHome" title="العودة للرئيسية">
                <img src="asset.php?f=covers/icon.png" alt="شعار السنة النبوية للأطفال" class="portal-logo">
                <div class="portal-brand-text">
                    <div class="portal-brand-title">عمر ومريم <span class="brand-accent">للسنة</span></div>
                    <div class="portal-brand-sub" id="hdrRankSub">معجم الصغار • مُستكشف النور</div>
                </div>
            </button>

            <!-- Desktop Center Pill Navigation -->
            <nav class="desktop-nav" aria-label="التنقل الرئيسي">
                <button type="button" class="dnav-pill active" data-tab="study" style="--nav-c:#0099FF;--nav-soft:#E3F4FF;">📖 الكتب والرحلة</button>
                <button type="button" class="dnav-pill" data-tab="quiz" style="--nav-c:#8B5CF6;--nav-soft:#F3EDFF;">🎮 المسابقات</button>
                <button type="button" class="dnav-pill" data-tab="coloring" style="--nav-c:#FF476F;--nav-soft:#FFEBF0;">🎨 المرسم ومعرضي</button>
                <button type="button" class="dnav-pill" data-tab="stories" style="--nav-c:#FF9800;--nav-soft:#FFF4DC;">🎧 واحة الاستماع</button>
                <button type="button" class="dnav-pill" data-tab="practice" style="--nav-c:#10B981;--nav-soft:#E6FAF3;">✨ خطة اليوم</button>
            </nav>

            <!-- Right Interactive Cluster: Child Profile, Stars, Screen Time, Parents Corner, Theme -->
            <div class="portal-actions">
                <button type="button" class="hero-pill compact" id="btnProfile" title="بطاقة البطل">
                    <img id="hdrAvatar" src="asset.php?f=img/boy_guide.png" alt="ملف البطل" class="hero-avatar">
                    <span class="hero-pill-name" id="hdrName">بطل السنة</span>
                </button>

                <span class="pill-stat pill-streak" id="hdrStreak" title="أيام المتابعة المتتالية">🔥 ١</span>

                <button type="button" class="pill-stat pill-stars" id="btnDashboard" title="لوحة التقدّم والنجوم">
                    ⭐ <span id="hdrStars">٠/٢٨</span>
                </button>

                <button type="button" class="parents-pill-btn" id="btnParentsCorner" title="ركن الأهل — إعدادات وقت الشاشة ووضع المعلم">
                    🛡️ <span class="hide-xs">ركن الأهل</span>
                </button>

                <button type="button" class="circle-hdr-btn circle-cert hide-sm" id="btnCertTop" title="شهادات البطل">🏆</button>
                <button type="button" class="circle-hdr-btn circle-teacher" id="btnTeacherMode" title="وضع المعلم / ولي الأمر (فتح كل الكتب والأحاديث)" hidden>🔓</button>
                <button type="button" class="circle-hdr-btn circle-night" id="btnTheme" title="الوضع الليلي للقراءة">🌙</button>
            </div>
        </div>
        <div class="rainbow-track"><div class="rainbow-fill" id="rainbowFill" style="width:0%"></div></div>
    </header>

    <!-- HADITH STATION TOP BAR (visible when reading/listening to a Hadith) -->
    <header class="station-topbar" id="stationTopBar" hidden>
        <div class="station-topbar-inner">
            <button type="button" class="candy-btn candy-sky sm" id="btnBackToMap">🗺️ العودة للرحلة</button>

            <button type="button" class="station-chapter-pill" id="btnOpenHadithBrowser" title="تصفح جميع أحاديث الكتاب">
                <span id="stTopChapterLabel">حروف النور • ١/٢٨</span> ▾
            </button>

            <div style="display:flex;align-items:center;gap:6px;">
                <button type="button" class="circle-hdr-btn circle-night" id="btnStationTheme" title="الوضع الليلي">🌙</button>
                <button type="button" class="candy-btn candy-gold sm" id="btnPrevHadith" title="الحديث السابق">→ السابق</button>
                <button type="button" class="candy-btn sm" id="btnNextHadith" title="الحديث التالي">التالي ←</button>
            </div>
        </div>
    </header>

    <!-- MAIN FULL-WIDTH PLAYFUL PORTAL STAGE (Up to 1200px Desktop, Crisp Mobile) -->
    <main class="main-stage" id="appRoot">
        <div class="loading-box" id="loadingBox">
            <div class="spinner"></div>
            <p>جارٍ تجهيز عالم عمر ومريم للسنة النبوية...</p>
        </div>

        <!-- PORTAL SECTIONS -->
        <section class="tab-panel" id="tab-study" hidden></section>
        <section class="tab-panel" id="tab-quiz" hidden></section>
        <section class="tab-panel" id="tab-practice" hidden></section>
        <section class="tab-panel" id="tab-coloring" hidden></section>
        <section class="tab-panel" id="tab-stories" hidden></section>

        <!-- FULL-SCREEN HADITH STATION (Listen / Learn / Memorize / Quiz) -->
        <section id="stationView" hidden></section>
    </main>

    <?php if (!$isEmbed): ?>
    <!-- PLAYFUL PORTAL FOOTER (Desktop + Mobile) -->
    <footer class="portal-footer" id="portalFooter">
        <div class="portal-footer-inner">
            <div class="footer-brand-col">
                <div style="display:flex;align-items:center;gap:10px;margin-bottom:6px;">
                    <img src="asset.php?f=covers/icon.png" alt="" style="width:42px;height:42px;border-radius:14px;border:2px solid var(--gold-main);">
                    <div>
                        <strong style="color:var(--story-navy);font-size:1rem;">عالم عمر ومريم للسنة النبوية</strong>
                        <div style="font-size:.78rem;color:var(--story-muted);font-weight:700;">منصة تعليمية وتربوية مجانية وآمنة للأطفال والعائلة</div>
                    </div>
                </div>
                <div class="footer-badges">
                    <span>🛡️ خالٍ تماماً من الإعلانات</span>
                    <span>🎙️ تلاوة متزامنة للأطفال</span>
                    <span>🏆 شهادات معتمدة باسم طفلك</span>
                </div>
            </div>
            <div class="footer-links-col">
                <button type="button" class="footer-link" data-ftab="study">📖 مسار الكتب</button>
                <button type="button" class="footer-link" data-ftab="quiz">🎮 مليون حسنة</button>
                <button type="button" class="footer-link" data-ftab="coloring">🎨 المرسم ومعرضي</button>
                <button type="button" class="footer-link" data-ftab="stories">🎧 واحة الاستماع</button>
                <button type="button" class="footer-link" data-ftab="practice">✨ خطة الوالدين</button>
                <button type="button" class="footer-link" id="btnFooterParents">🛡️ ركن الأهل</button>
            </div>
        </div>
        <div class="portal-footer-bottom">
            بإشراف <a href="<?= htmlspecialchars(PARENT_SITE_URL, ENT_QUOTES, 'UTF-8') ?>" target="_blank" rel="noopener"><?= htmlspecialchars(PARENT_SITE_NAME, ENT_QUOTES, 'UTF-8') ?></a> • معجم الصغار والأربعون النووية للأطفال
        </div>
    </footer>
    <?php endif; ?>

    <!-- STICKY FLOATING RECITATION CAPSULE -->
    <div class="sticky-audio-wrap" id="stickyAudioWrap" hidden>
        <div class="sticky-audio-capsule" id="stickyAudioCapsule"></div>
    </div>

    <!-- MOBILE 5-TAB ROUNDED BOTTOM DOCK (Auto-hides on wide Desktop since Top Nav is visible) -->
    <div class="bottom-dock-wrap" id="bottomDockWrap">
        <nav class="bottom-dock" aria-label="أقسام التطبيق">
            <button type="button" class="dock-tab active" data-tab="study" style="--tab-accent:#0099FF;--tab-dark:#0066B8;--tab-soft:#E3F4FF;">
                <span class="dock-icon">📖</span>
                <span class="dock-label">ادرس</span>
            </button>
            <button type="button" class="dock-tab" data-tab="quiz" style="--tab-accent:#8B5CF6;--tab-dark:#6D28D9;--tab-soft:#F3EDFF;">
                <span class="dock-icon">🎮</span>
                <span class="dock-label">المسابقات</span>
            </button>
            <button type="button" class="dock-tab" data-tab="practice" style="--tab-accent:#10B981;--tab-dark:#047857;--tab-soft:#E6FAF3;">
                <span class="dock-icon">✨</span>
                <span class="dock-label">طبّق</span>
            </button>
            <button type="button" class="dock-tab" data-tab="coloring" style="--tab-accent:#FF476F;--tab-dark:#D81B4A;--tab-soft:#FFEBF0;">
                <span class="dock-icon">🎨</span>
                <span class="dock-label">المرسم</span>
            </button>
            <button type="button" class="dock-tab" data-tab="stories" style="--tab-accent:#FF9800;--tab-dark:#D96B00;--tab-soft:#FFF4DC;">
                <span class="dock-icon">🎧</span>
                <span class="dock-label">الاستماع</span>
            </button>
        </nav>
    </div>
</div>

<!-- PARENTS' CORNER MODAL (Behind Adult Math Gate "أسئلة الكبار") -->
<div class="modal-backdrop" id="parentsModal" hidden>
    <div class="modal-box wide" role="dialog" aria-modal="true">
        <div class="modal-head">
            <h2>🛡️ ركن الأهل وإعدادات العائلة</h2>
            <button type="button" class="close-x" data-close="parentsModal">✕</button>
        </div>
        <div class="modal-body" id="parentsModalBody"></div>
    </div>
</div>

<!-- SCREEN TIME REST OVERLAY -->
<div class="modal-backdrop" id="screenTimeOverlay" hidden style="z-index:160;">
    <div class="modal-box" role="dialog" aria-modal="true" style="text-align:center;padding:24px;">
        <div style="font-size:3.2rem;margin-bottom:6px;">🌙✨</div>
        <h2 style="margin:0 0 8px;color:var(--story-navy);">أحسنت يا بطل! انتهى وقت الشاشة لليوم</h2>
        <p style="margin:0 0 16px;color:var(--story-muted);font-weight:700;font-size:.94rem;">
            قضيت وقتاً جميلاً ومفيداً في تعلّم سنة النبي ﷺ. حان الآن وقت اللعب الحر أو الراحة، ونراك غداً بمغامرة جديدة!
        </p>
        <button type="button" class="candy-btn candy-violet full" id="btnUnlockScreenTime">🛡️ تمديد الوقت (لولي الأمر فقط)</button>
    </div>
</div>

<!-- QUICK HADITH BROWSER MODAL -->
<div class="modal-backdrop" id="browserModal" hidden>
    <div class="modal-box wide" role="dialog" aria-modal="true">
        <div class="modal-head">
            <h2 id="browserModalTitle">📚 فهرس ومستعرض الأحاديث</h2>
            <button type="button" class="close-x" data-close="browserModal">✕</button>
        </div>
        <div class="modal-body" id="browserModalBody"></div>
    </div>
</div>

<!-- FULL LIBRARY MODAL -->
<div class="modal-backdrop" id="libraryModal" hidden>
    <div class="modal-box wide" role="dialog" aria-modal="true">
        <div class="modal-head">
            <h2>📚 مكتبة كتب السنة النبوية للأطفال</h2>
            <button type="button" class="close-x" data-close="libraryModal">✕</button>
        </div>
        <div class="modal-body" id="libraryModalBody"></div>
    </div>
</div>

<!-- PROGRESS DASHBOARD MODAL -->
<div class="modal-backdrop" id="dashboardModal" hidden>
    <div class="modal-box wide" role="dialog" aria-modal="true">
        <div class="modal-head">
            <h2>📊 لوحة تقدّم البطل والميداليات</h2>
            <button type="button" class="close-x" data-close="dashboardModal">✕</button>
        </div>
        <div class="modal-body" id="dashboardModalBody"></div>
    </div>
</div>

<!-- POSTER / ARTWORK ZOOM LIGHTBOX -->
<div class="modal-backdrop" id="posterModal" hidden>
    <div class="modal-box wide" role="dialog" aria-modal="true">
        <div class="modal-head">
            <h2 id="posterModalTitle">اللوحة المصورة للحديث</h2>
            <button type="button" class="close-x" data-close="posterModal">✕</button>
        </div>
        <div class="modal-body" style="text-align:center;">
            <img id="posterModalImg" src="" alt="" style="width:100%;max-height:76vh;object-fit:contain;border-radius:16px;">
        </div>
    </div>
</div>

<!-- STUDENT PROFILE MODAL -->
<div class="modal-backdrop" id="profileModal" hidden>
    <div class="modal-box" role="dialog" aria-modal="true">
        <div class="modal-head">
            <h2>👤 بطاقة البطل</h2>
            <button type="button" class="close-x" data-close="profileModal">✕</button>
        </div>
        <div class="modal-body">
            <label style="display:block;font-size:.86rem;font-weight:800;color:var(--story-muted);margin-bottom:6px;" for="inputStudentName">اسم الطفل (يُطبع على شهادات التقدير)</label>
            <input type="text" id="inputStudentName" class="search-input" style="width:100%;padding:11px 14px;font-size:.96rem;" placeholder="اكتب اسمك الجميل هنا..." maxlength="40">

            <label style="display:block;font-size:.86rem;font-weight:800;color:var(--story-muted);margin:10px 0 6px;" for="inputStudentAge">العمر بالسنوات (اختياري)</label>
            <input type="text" inputmode="numeric" id="inputStudentAge" class="search-input" style="width:100%;padding:11px 14px;font-size:.96rem;" placeholder="مثال: ٨" maxlength="3">

            <label style="display:block;font-size:.86rem;font-weight:800;color:var(--story-muted);margin:12px 0 6px;">اختر رفيق الرحلة</label>
            <div class="avatar-picker">
                <button type="button" class="avatar-choice" data-avatar="boy">
                    <img src="asset.php?f=img/boy_guide.png" alt="عمر">
                    <span>عمر</span>
                </button>
                <button type="button" class="avatar-choice" data-avatar="girl">
                    <img src="asset.php?f=img/girl_guide.png" alt="مريم">
                    <span>مريم</span>
                </button>
            </div>

            <div class="stats-grid" id="profileStats"></div>

            <div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:12px;">
                <button type="button" class="candy-btn full" id="saveProfileBtn" style="flex:1;">💾 حفظ بطاقة البطل</button>
                <button type="button" class="candy-btn candy-gold" id="openCertBtn">🏅 الشهادات</button>
            </div>
            <button type="button" class="candy-btn candy-soft sm full" id="btnReplayOnboarding" style="margin-top:6px;">✨ إعادة عرض جولة التعريف بالتطبيق</button>
        </div>
    </div>
</div>

<!-- CERTIFICATE MODAL -->
<div class="modal-backdrop" id="certModal" hidden>
    <div class="modal-box wide" role="dialog" aria-modal="true">
        <div class="modal-head">
            <h2>🏅 شهادات إتمام حفظ السنة النبوية</h2>
            <button type="button" class="close-x" data-close="certModal">✕</button>
        </div>
        <div class="modal-body">
            <div style="display:flex;gap:8px;justify-content:center;flex-wrap:wrap;">
                <button type="button" class="candy-btn sm" id="certBookMojam">شهادة معجم الصغار</button>
                <button type="button" class="candy-btn sm candy-soft" id="certBookNawawi">شهادة الأربعين النووية</button>
            </div>
            <canvas id="certCanvas" width="1200" height="850"></canvas>
            <div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">
                <button type="button" class="candy-btn" id="downloadCertBtn">⬇️ تحميل الشهادة (PNG)</button>
                <button type="button" class="candy-btn candy-gold" id="printCertBtn">🖨️ طباعة الشهادة</button>
            </div>
        </div>
    </div>
</div>

<!-- 4-SLIDE STORYBOOK ONBOARDING OVERLAY -->
<div class="onboarding-overlay" id="onboardingOverlay" hidden></div>

<div class="toast" id="toast" hidden></div>

<script src="assets/js/sfx.js?v=<?= urlencode(APP_VERSION) ?>.4"></script>
<script src="assets/js/onboarding.js?v=<?= urlencode(APP_VERSION) ?>.4"></script>
<script src="assets/js/coloring.js?v=<?= urlencode(APP_VERSION) ?>.4"></script>
<script src="assets/js/millionaire.js?v=<?= urlencode(APP_VERSION) ?>.4"></script>
<script src="assets/js/station.js?v=<?= urlencode(APP_VERSION) ?>.4"></script>
<script src="assets/js/app.js?v=<?= urlencode(APP_VERSION) ?>.4"></script>
</body>
</html>
