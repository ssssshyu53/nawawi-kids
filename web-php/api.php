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
    ['id' => 1, 'icon' => '✍️', 'accent' => '#0099FF', 'title' => 'اكتبه له أو يكتبه هو بنفسه (وهو أفضل)', 'desc' => 'الكتابة باليد تُثبّت الكلمات في ذهن البطل بسرعة وجمال.'],
    ['id' => 2, 'icon' => '👂', 'accent' => '#00BFA5', 'title' => 'اسمعه منه وتأكد من قراءته قراءة صحيحة', 'desc' => 'شغّل التلاوة الصوتية في التطبيق وتأكد من التشكيل والنطق السليم.'],
    ['id' => 3, 'icon' => '🔁', 'accent' => '#FF9800', 'title' => 'كرّره عليه واجعله يكرره حتى يحفظه', 'desc' => 'استخدم زر تكرار المقطع وطور التسميع الصوتي في المحطة.'],
    ['id' => 4, 'icon' => '☀️', 'accent' => '#FF476F', 'title' => 'أعده عليه أو اسمعه منه طوال اليوم كلما جاءت مناسبة', 'desc' => 'اربط الحديث بالمواقف اليومية كالوضوء أو الطعام أو بر الوالدين.'],
    ['id' => 5, 'icon' => '🧠', 'accent' => '#8B5CF6', 'title' => 'اعمل مراجعة يومياً على ما فات غيباً', 'desc' => 'خصّص ٣ دقائق لمراجعة الأحاديث السابقة حتى لا تُنسى.'],
    ['id' => 6, 'icon' => '👨‍👩‍👧‍👦', 'accent' => '#10B981', 'title' => 'احفظ معه وشاركه الرحلة', 'desc' => 'أجمل حافز للطفل أن يرى والديه يحفظان الحديث معه بحماس!'],
    ['id' => 7, 'icon' => '🎁', 'accent' => '#F59E0B', 'title' => 'شجّعه بهدية وكلمة جميلة', 'desc' => 'كافئه بعناق أو نجمة أو هدية صغيرة تُحبّب إليه سنة النبي ﷺ.'],
];

$dailyDeeds = [
    ['id' => 1, 'accent' => '#FF476F', 'title' => 'قبّل رأس والديك وساعدهما اليوم', 'hadithRef' => 'من حديث: الوالد أوسط أبواب الجنة', 'points' => 500],
    ['id' => 2, 'accent' => '#00BFA5', 'title' => 'اقرأ سورة الإخلاص ٣ مرات بخشوع', 'hadithRef' => 'من حديث: قل هو الله أحد تعدل ثلث القرآن', 'points' => 500],
    ['id' => 3, 'accent' => '#0099FF', 'title' => 'ألقِ السلام وابتسم لجارك أو صديقك', 'hadithRef' => 'من حديث: ما زال يوصيني جبريل بالجار', 'points' => 500],
    ['id' => 4, 'accent' => '#FF9800', 'title' => 'ضع ماءً أو طعاماً لطائر أو قطة برفق', 'hadithRef' => 'من حديث: في كل ذات كبد رطبة أجر', 'points' => 500],
    ['id' => 5, 'accent' => '#8B5CF6', 'title' => 'شارك طعامك مع إخوتك وسَمِّ الله', 'hadithRef' => 'من حديث: طعام الاثنين كافي الثلاثة', 'points' => 500],
    ['id' => 6, 'accent' => '#10B981', 'title' => 'توضأ بإتقان وصلِّ في وقتها بنشاط', 'hadithRef' => 'من حديث: تبلغ الحلية حيث يبلغ الوضوء', 'points' => 500],
];

$chapters = [
    'mojam_sighar' => [
        [
            'id' => 1, 'ord' => 'أ – خ', 'name' => 'حروف النور', 'range' => '١ – ٧',
            'story' => '٧ أحاديث قصيرة جميلة من حرف الألف حتى الخاء: المسجد، الوضوء، الحياء، والقرآن!',
            'scene' => 'img/scene_1.webp', 'guide' => 'img/boy_guide.png',
            'main' => '#00BFA5', 'dark' => '#008374', 'ink' => '#00695C', 'bg' => '#E2FBF7', 'border' => '#7BEFE0'
        ],
        [
            'id' => 2, 'ord' => 'د – ص', 'name' => 'حروف الإيمان', 'range' => '٨ – ١٤',
            'story' => 'نتذوق حلاوة الإيمان، وفضل الدعاء وركعتي الفجر، وحصن الصيام الجميل.',
            'scene' => 'img/scene_2.webp', 'guide' => 'img/girl_guide.png',
            'main' => '#FF476F', 'dark' => '#D81B4A', 'ink' => '#A60F37', 'bg' => '#FFE8EE', 'border' => '#FFADC2'
        ],
        [
            'id' => 3, 'ord' => 'ض – ق', 'name' => 'حروف الرحمة', 'range' => '١٥ – ٢١',
            'story' => 'نتعلم الأمانة ومشاركة الطعام والرحمة بالحيوان وفضل سورة الإخلاص!',
            'scene' => 'img/scene_3.webp', 'guide' => 'img/boy_guide.png',
            'main' => '#FF9800', 'dark' => '#D96B00', 'ink' => '#8C4200', 'bg' => '#FFF4DC', 'border' => '#FFD479'
        ],
        [
            'id' => 4, 'ord' => 'ك – ي', 'name' => 'حروف البشارة', 'range' => '٢٢ – ٢٨',
            'story' => 'نختم المعجم بالصدق وإكرام الجار وبرّ الوالدين والتيسير والتبشير!',
            'scene' => 'img/scene_4.webp', 'guide' => 'img/girl_guide.png',
            'main' => '#0099FF', 'dark' => '#0066B8', 'ink' => '#005194', 'bg' => '#E3F4FF', 'border' => '#8CD4FF'
        ],
    ],
    'nawawi_40' => [
        [
            'id' => 1, 'ord' => 'الباب ١', 'name' => 'عالم الإخلاص', 'range' => '١ – ١٠',
            'story' => 'تبدأ حكايتنا هنا: نتعلم أركان ديننا الجميل، وأن نجعل كل أعمالنا خالصةً لله.',
            'scene' => 'img/scene_1.webp', 'guide' => 'img/boy_guide.png',
            'main' => '#00BFA5', 'dark' => '#008374', 'ink' => '#00695C', 'bg' => '#E2FBF7', 'border' => '#7BEFE0'
        ],
        [
            'id' => 2, 'ord' => 'الباب ٢', 'name' => 'حديقة الأخلاق', 'range' => '١١ – ٢٠',
            'story' => 'ندخل الحديقة لنزرع الرحمة والصدق وحب الخير لكل الناس.',
            'scene' => 'img/scene_2.webp', 'guide' => 'img/girl_guide.png',
            'main' => '#FF476F', 'dark' => '#D81B4A', 'ink' => '#A60F37', 'bg' => '#FFE8EE', 'border' => '#FFADC2'
        ],
        [
            'id' => 3, 'ord' => 'الباب ٣', 'name' => 'واحة الطاعات', 'range' => '٢١ – ٣١',
            'story' => 'في الواحة نتعلم الاستقامة، ونكتشف أبواب الخير الكثيرة المفتوحة لنا.',
            'scene' => 'img/scene_3.webp', 'guide' => 'img/boy_guide.png',
            'main' => '#FF9800', 'dark' => '#D96B00', 'ink' => '#8C4200', 'bg' => '#FFF4DC', 'border' => '#FFD479'
        ],
        [
            'id' => 4, 'ord' => 'الباب ٤', 'name' => 'سماء الآداب', 'range' => '٣٢ – ٤٢',
            'story' => 'نطير إلى السماء الأخيرة لنتزيّن بآداب المسلم ونفرح بسعة رحمة الله.',
            'scene' => 'img/scene_4.webp', 'guide' => 'img/girl_guide.png',
            'main' => '#0099FF', 'dark' => '#0066B8', 'ink' => '#005194', 'bg' => '#E3F4FF', 'border' => '#8CD4FF'
        ],
    ],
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
    'chapters'          => $chapters,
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
