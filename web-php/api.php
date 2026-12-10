<?php
declare(strict_types=1);

require_once __DIR__ . '/config.php';

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');
header('Cache-Control: public, max-age=300');

function load_json_asset(string $path): array
{
    $resolved = sunnah_resolve_asset($path);
    if ($resolved === null) {
        return [];
    }
    $raw = file_get_contents($resolved);
    if ($raw === false) {
        return [];
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : [];
}

function scan_coloring_pages(): array
{
    $dir = sunnah_coloring_dir();
    $result = [
        'mojam_sighar' => [],
        'nawawi_40'    => [],
    ];
    if ($dir === null) {
        return $result;
    }

    $files = scandir($dir);
    if (!is_array($files)) {
        return $result;
    }

    foreach ($files as $f) {
        if (preg_match('/^m(\d+)\.webp$/i', $f, $m)) {
            $result['mojam_sighar'][] = (int)$m[1];
        } elseif (preg_match('/^n(\d+)\.webp$/i', $f, $m)) {
            $result['nawawi_40'][] = (int)$m[1];
        }
    }
    sort($result['mojam_sighar']);
    sort($result['nawawi_40']);
    return $result;
}

$action = isset($_GET['action']) ? (string)$_GET['action'] : 'bootstrap';

if ($action !== 'bootstrap') {
    http_response_code(400);
    echo json_encode(['error' => 'Unsupported action'], JSON_UNESCAPED_UNICODE);
    exit;
}

$books = [
    [
        'id'           => 'mojam_sighar',
        'title'        => 'معجم الصغار',
        'author'       => 'الشيخ أحمد الجوهري عبد الجواد',
        'subtitle'     => '٢٨ حديثاً نبوياً قصيراً مرتباً على حروف الهجاء',
        'hadithCount'  => 28,
        'isAvailable'  => true,
        'badgeLabel'   => 'المستوى ١',
        'accent'       => '#00BFA5',
        'accentDark'   => '#008374',
        'cover'        => 'asset.php?f=covers/mojam.jpg',
        'certificate'  => 'asset.php?f=certificate_mojam.jpg',
    ],
    [
        'id'           => 'nawawi_40',
        'title'        => 'الأربعون النووية',
        'author'       => 'الإمام يحيى بن شرف النووي',
        'subtitle'     => '٤٢ حديثاً جامعاً لأصول الإسلام ومكارم الأخلاق',
        'hadithCount'  => 42,
        'isAvailable'  => true,
        'badgeLabel'   => 'المستوى ٢',
        'accent'       => '#FF476F',
        'accentDark'   => '#D81B4A',
        'cover'        => 'asset.php?f=covers/nawawi.jpg',
        'certificate'  => 'asset.php?f=certificate_template.png',
    ],
    [
        'id'           => 'umdah_ahkam',
        'title'        => 'عمدة الأحكام',
        'author'       => 'الحافظ عبد الغني المقدسي',
        'subtitle'     => 'مختارات ميسّرة من أحاديث الأحكام والعبادات',
        'hadithCount'  => 40,
        'isAvailable'  => false,
        'badgeLabel'   => 'قريباً',
        'accent'       => '#FF9800',
        'accentDark'   => '#D96B00',
        'cover'        => 'asset.php?f=covers/umdah.jpg',
        'certificate'  => '',
    ],
    [
        'id'           => 'riyad_salihin',
        'title'        => 'رياض الصالحين',
        'author'       => 'الإمام النووي رحمه الله',
        'subtitle'     => 'حدائق الآداب والأذكار والرقائق التربوية للصغار',
        'hadithCount'  => 50,
        'isAvailable'  => false,
        'badgeLabel'   => 'قريباً',
        'accent'       => '#0099FF',
        'accentDark'   => '#0066B8',
        'cover'        => 'asset.php?f=covers/riyad.jpg',
        'certificate'  => '',
    ],
    [
        'id'           => 'jawami_akhbar',
        'title'        => 'جوامع الأخبار',
        'author'       => 'العلامة عبد الرحمن السعدي',
        'subtitle'     => 'جوامع الكلم النبوية في العلم والأخلاق والآداب',
        'hadithCount'  => 35,
        'isAvailable'  => false,
        'badgeLabel'   => 'قريباً',
        'accent'       => '#7C4DFF',
        'accentDark'   => '#5627D8',
        'cover'        => 'asset.php?f=covers/jawami.jpg',
        'certificate'  => '',
    ],
];

$dailyMethodSteps = [
    ['id' => 1, 'title' => 'اكتب الحديث بيدك', 'desc' => 'اكتبه له أو يكتبه هو بنفسه في دفتره وهو أفضل لترسيخ الحفظ.'],
    ['id' => 2, 'title' => 'استمع وتأكد من القراءة', 'desc' => 'اسمعه منه وتأكد من قراءته له قراءة صحيحة بالتشكيل السليم.'],
    ['id' => 3, 'title' => 'كرّر الحديث حتى يثبت', 'desc' => 'كرّره عليه واجعله يكرّره بصوت واضح حتى يحفظه عن ظهر قلب.'],
    ['id' => 4, 'title' => 'أعده في مناسبات اليوم', 'desc' => 'أعده عليه أو اسمعه منه طوال اليوم كلما جاءت مناسبة مرتبطة بمعناه.'],
    ['id' => 5, 'title' => 'مراجعة يومية غيباً', 'desc' => 'اعمل مراجعة يومية سريعة على الأحاديث السابقة غيباً لئلا تُنسى.'],
    ['id' => 6, 'title' => 'احفظ معه قدوةً له', 'desc' => 'احفظ الحديث معه وتنافسا في التسميع؛ فمشاركة الوالدين تصنع حماساً عظيماً.'],
    ['id' => 7, 'title' => 'شجّعه بهدية وكلمة طيبة', 'desc' => 'كافئه بهدية رمزية أو نجمة أو شهادة تقدير عند إتمام كل مرحلة.'],
];

$dailyDeeds = [
    ['id' => 1, 'title' => 'حافظت على صلواتي في وقتها', 'points' => 20],
    ['id' => 2, 'title' => 'بررت والديّ وأطعتهما بابتسامة', 'points' => 20],
    ['id' => 3, 'title' => 'صدقت في حديثي ولم أكذب', 'points' => 15],
    ['id' => 4, 'title' => 'أكرمت جاري أو ساعدت محتاجاً', 'points' => 15],
    ['id' => 5, 'title' => 'قرأت أذكار الصباح والمساء وقرآني', 'points' => 20],
    ['id' => 6, 'title' => 'طبّقت فائدة من حديث اليوم', 'points' => 25],
];

$payload = [
    'app' => [
        'title'           => APP_TITLE,
        'subtitle'        => APP_SUBTITLE,
        'parentSiteName'  => PARENT_SITE_NAME,
        'parentSiteUrl'   => PARENT_SITE_URL,
        'version'         => APP_VERSION,
    ],
    'books'             => $books,
    'datasets'          => [
        'mojam_sighar' => load_json_asset('data/mojam_hadiths.json'),
        'nawawi_40'    => load_json_asset('data/hadiths.json'),
    ],
    'mojamIntroQuiz'    => load_json_asset('data/mojam_intro_quiz.json'),
    'coloringAvailable' => scan_coloring_pages(),
    'dailyMethodSteps'  => $dailyMethodSteps,
    'dailyDeeds'        => $dailyDeeds,
];

echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
