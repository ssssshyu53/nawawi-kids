<?php
declare(strict_types=1);
require_once __DIR__ . '/config.php';

$isEmbed = isset($_GET['embed']) && ($_GET['embed'] === '1' || $_GET['embed'] === 'true');
$initialTab = isset($_GET['tab']) ? preg_replace('/[^a-z]/', '', strtolower((string)$_GET['tab'])) : 'study';
if (!in_array($initialTab, ['study', 'quiz', 'practice', 'coloring', 'stories'], true)) {
    $initialTab = 'study';
}
$initialBook = isset($_GET['book']) ? preg_replace('/[^a-z0-9_]/', '', strtolower((string)$_GET['book'])) : '';
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
    <title><?= htmlspecialchars(APP_TITLE . ' — ' . PARENT_SITE_NAME, ENT_QUOTES, 'UTF-8') ?></title>
    <meta name="description" content="<?= htmlspecialchars(APP_SUBTITLE, ENT_QUOTES, 'UTF-8') ?>">
    <link rel="icon" type="image/png" href="asset.php?f=covers/icon.png">
    <link rel="stylesheet" href="assets/css/style.css?v=<?= urlencode(APP_VERSION) ?>">
</head>
<body class="<?= $isEmbed ? 'is-embed' : '' ?>" data-initial-tab="<?= htmlspecialchars($initialTab, ENT_QUOTES, 'UTF-8') ?>" data-initial-book="<?= htmlspecialchars($initialBook, ENT_QUOTES, 'UTF-8') ?>">

    <!-- Top Header (compact in embed mode) -->
    <header class="topbar" id="topbar">
        <div class="topbar-inner">
            <div class="brand">
                <img src="asset.php?f=covers/icon.png" alt="شعار التطبيق" class="brand-icon">
                <div>
                    <h1 class="brand-title"><?= htmlspecialchars(APP_TITLE, ENT_QUOTES, 'UTF-8') ?></h1>
                    <?php if (!$isEmbed): ?>
                        <a class="brand-parent" href="<?= htmlspecialchars(PARENT_SITE_URL, ENT_QUOTES, 'UTF-8') ?>" target="_blank" rel="noopener">
                            <?= htmlspecialchars(PARENT_SITE_NAME, ENT_QUOTES, 'UTF-8') ?> ↗
                        </a>
                    <?php endif; ?>
                </div>
            </div>

            <nav class="desktop-nav" aria-label="التنقل الرئيسي">
                <button class="nav-pill active" data-tab="study">📖 ادرس</button>
                <button class="nav-pill" data-tab="quiz">🏆 المسابقات</button>
                <button class="nav-pill" data-tab="practice">✨ طبّق</button>
                <button class="nav-pill" data-tab="coloring">🎨 التلوين</button>
                <button class="nav-pill" data-tab="stories">🎧 الاستماع</button>
            </nav>

            <div class="topbar-actions">
                <button class="chip-btn" id="btnProfile" title="ملف البطل">
                    <img id="hdrAvatar" src="asset.php?f=img/boy_guide.png" alt="" class="mini-avatar">
                    <span id="hdrName">بطل</span>
                    <span class="points-badge" id="hdrPoints">٠ نقطة</span>
                </button>
                <button class="icon-btn" id="btnTeacherMode" title="وضع المعلم / ولي الأمر (فتح الكتب للمراجعة)">🔓</button>
                <button class="icon-btn" id="btnTheme" title="الوضع الليلي / النهاري">🌙</button>
            </div>
        </div>
    </header>

    <!-- Main Content -->
    <main class="container" id="appRoot">
        <div class="loading-box" id="loadingBox">
            <div class="spinner"></div>
            <p>جارٍ تحميل مكتبة السنة النبوية للأطفال...</p>
        </div>

        <!-- TAB 1: STUDY -->
        <section class="tab-panel" id="tab-study" hidden>
            <div class="hero-card" id="studyHero"></div>

            <div class="section-head">
                <h2>📚 مكتبة السنة النبوية</h2>
                <span class="section-sub">تُفتح الكتب تباعاً بعد إتمام كل كتاب</span>
            </div>
            <div class="books-shelf" id="booksShelf"></div>

            <div class="study-toolbar">
                <div class="stage-pills" id="stagePills"></div>
                <div class="search-wrap">
                    <input type="search" id="hadithSearch" placeholder="ابحث في الأحاديث..." aria-label="بحث في الأحاديث">
                </div>
            </div>

            <div class="hadith-grid" id="hadithGrid"></div>
        </section>

        <!-- TAB 2: QUIZ ARENA (Intro Quiz + Millionaire) -->
        <section class="tab-panel" id="tab-quiz" hidden>
            <div id="quizArenaRoot"></div>
        </section>

        <!-- TAB 3: DAILY PRACTICE -->
        <section class="tab-panel" id="tab-practice" hidden>
            <div id="practiceRoot"></div>
        </section>

        <!-- TAB 4: COLORING STUDIO -->
        <section class="tab-panel" id="tab-coloring" hidden>
            <div id="coloringRoot"></div>
        </section>

        <!-- TAB 5: AUDIO STORIES PLAYLIST -->
        <section class="tab-panel" id="tab-stories" hidden>
            <div id="storiesRoot"></div>
        </section>
    </main>

    <!-- Mobile Bottom Navigation -->
    <nav class="mobile-nav" aria-label="التنقل السفلي">
        <button class="mnav-btn active" data-tab="study"><span>📖</span><small>ادرس</small></button>
        <button class="mnav-btn" data-tab="quiz"><span>🏆</span><small>المسابقات</small></button>
        <button class="mnav-btn" data-tab="practice"><span>✨</span><small>طبّق</small></button>
        <button class="mnav-btn" data-tab="coloring"><span>🎨</span><small>التلوين</small></button>
        <button class="mnav-btn" data-tab="stories"><span>🎧</span><small>الاستماع</small></button>
    </nav>

    <!-- Hadith Interactive Station Modal -->
    <div class="modal-backdrop" id="stationModal" hidden>
        <div class="modal-card station-card" role="dialog" aria-modal="true" aria-labelledby="stationTitle">
            <div class="station-header">
                <div>
                    <span class="station-badge" id="stationBadge">الحديث</span>
                    <h2 id="stationTitle">عنوان الحديث</h2>
                </div>
                <button class="close-btn" id="closeStation" aria-label="إغلاق">✕</button>
            </div>

            <div class="station-tabs">
                <button class="stab active" data-stab="listen">🎧 استمع</button>
                <button class="stab" data-stab="learn">📖 تعلّم</button>
                <button class="stab" data-stab="memorize">🎙️ سمّع</button>
                <button class="stab" data-stab="quiz">✅ اختبر</button>
            </div>

            <div class="station-body" id="stationBody"></div>
        </div>
    </div>

    <!-- Student Profile Modal -->
    <div class="modal-backdrop" id="profileModal" hidden>
        <div class="modal-card profile-card" role="dialog" aria-modal="true">
            <div class="station-header">
                <h2>👤 بطاقة البطل</h2>
                <button class="close-btn" id="closeProfile" aria-label="إغلاق">✕</button>
            </div>
            <div class="profile-body">
                <label class="field-label" for="inputStudentName">اسم الطفل (يُطبع على الشهادة)</label>
                <input type="text" id="inputStudentName" class="text-input" placeholder="اكتب اسمك الجميل هنا...">

                <label class="field-label">اختر رفيق الرحلة</label>
                <div class="avatar-picker">
                    <button type="button" class="avatar-option" data-avatar="boy">
                        <img src="asset.php?f=img/boy_guide.png" alt="عمر">
                        <span>عمر</span>
                    </button>
                    <button type="button" class="avatar-option" data-avatar="girl">
                        <img src="asset.php?f=img/girl_guide.png" alt="مريم">
                        <span>مريم</span>
                    </button>
                </div>

                <div class="profile-stats" id="profileStats"></div>

                <div class="profile-actions">
                    <button type="button" class="btn btn-primary" id="saveProfileBtn">حفظ البيانات</button>
                    <button type="button" class="btn btn-outline" id="openCertBtn">🏅 عرض شهادة الإتمام</button>
                </div>
            </div>
        </div>
    </div>

    <!-- Certificate Modal -->
    <div class="modal-backdrop" id="certModal" hidden>
        <div class="modal-card cert-card" role="dialog" aria-modal="true">
            <div class="station-header">
                <h2 id="certModalTitle">🏅 شهادة إتمام الكتاب</h2>
                <button class="close-btn" id="closeCert" aria-label="إغلاق">✕</button>
            </div>
            <div class="cert-body">
                <div class="cert-book-switch">
                    <button class="btn btn-sm btn-primary" id="certBookMojam">شهادة معجم الصغار</button>
                    <button class="btn btn-sm btn-outline" id="certBookNawawi">شهادة الأربعين النووية</button>
                </div>
                <canvas id="certCanvas" width="1200" height="850"></canvas>
                <div class="cert-actions">
                    <button class="btn btn-primary" id="downloadCertBtn">⬇️ تحميل الشهادة (PNG)</button>
                    <button class="btn btn-outline" id="printCertBtn">🖨️ طباعة</button>
                </div>
            </div>
        </div>
    </div>

    <div class="toast" id="toast" hidden></div>

    <script src="assets/js/coloring.js?v=<?= urlencode(APP_VERSION) ?>"></script>
    <script src="assets/js/millionaire.js?v=<?= urlencode(APP_VERSION) ?>"></script>
    <script src="assets/js/app.js?v=<?= urlencode(APP_VERSION) ?>"></script>
</body>
</html>
