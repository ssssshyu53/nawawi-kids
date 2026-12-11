/**
 * Sunnah Kids PHP Edition — Playful Arabic Kids Web Portal Controller
 * Combines Mujtahid & Amira-inspired full-width kids portal experience with 100% 1:1 Android Sunnah Kids functionality
 */
(function () {
    const STORAGE_KEY = 'sunnah_kids_algohari_v2';

    let appData = null;
    let currentTab = document.body.dataset.initialTab || 'study';
    let selectedWorldId = 1;
    let mapFilter = 'all'; // all | open | done | recite
    let searchQuery = '';
    let lockedBookHint = '';
    let storiesLockedNotice = '';
    let playlistAudio = null;
    let playlistBookId = 'mojam_sighar';
    let playlistIndex = -1;
    let dashBookId = 'mojam_sighar';
    let dashStatusFilter = 'all';
    let dashWorldFilter = 0;
    let parentsUnlocked = false;
    let mathChallenge = null;
    let screenTimeTimer = null;

    function todayKey() {
        const d = new Date();
        return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
    }

    const defaultProgress = () => ({
        activeBookId: 'mojam_sighar',
        studentName: '',
        studentAge: null,
        avatar: 'boy',
        onboardingDone: false,
        teacherMode: false,
        darkMode: false,
        fontSize: 'md',
        streakDays: 1,
        points: 0,
        dailyQuestionDate: null,
        completedQuizLevels: [],
        myGallery: [],
        screenTimeLimitMin: 0, // 0 = unlimited, or 15 / 30 / 45 / 60
        screenTimeDate: todayKey(),
        screenTimeUsedSec: 0,
        books: {
            mojam_sighar: { completed: [], recited: [], puzzleSolved: [], vocabSolved: [], records: {}, unlockedUpTo: 1 },
            nawawi_40: { completed: [], recited: [], puzzleSolved: [], vocabSolved: [], records: {}, unlockedUpTo: 1 }
        },
        checkedSteps: [],
        checkedDeeds: []
    });

    let progress = loadProgress();

    function loadProgress() {
        try {
            const raw = localStorage.getItem(STORAGE_KEY);
            if (!raw) return defaultProgress();
            const parsed = JSON.parse(raw);
            const def = defaultProgress();
            const merged = {
                ...def,
                ...parsed,
                completedQuizLevels: Array.isArray(parsed.completedQuizLevels) ? parsed.completedQuizLevels : [],
                myGallery: Array.isArray(parsed.myGallery) ? parsed.myGallery : [],
                books: {
                    mojam_sighar: { ...def.books.mojam_sighar, ...(parsed.books && parsed.books.mojam_sighar || {}) },
                    nawawi_40: { ...def.books.nawawi_40, ...(parsed.books && parsed.books.nawawi_40 || {}) }
                }
            };
            if (merged.screenTimeDate !== todayKey()) {
                merged.screenTimeDate = todayKey();
                merged.screenTimeUsedSec = 0;
            }
            return merged;
        } catch {
            return defaultProgress();
        }
    }

    function saveProgress() {
        try { localStorage.setItem(STORAGE_KEY, JSON.stringify(progress)); } catch {}
        updateTopBar();
    }

    function toAr(val) {
        return String(val).replace(/\d/g, d => '٠١٢٣٤٥٦٧٨٩'[d]);
    }

    function formatSec(sec) {
        const s = Math.max(0, Math.floor(sec || 0));
        return `${toAr(Math.floor(s / 60))}:${toAr(String(s % 60).padStart(2, '0'))}`;
    }

    function normalizeArabic(text) {
        return (text || '')
            .replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED]/g, '')
            .replace(/[أإآٱ]/g, 'ا')
            .replace(/ى/g, 'ي')
            .replace(/ة/g, 'ه')
            .replace(/[^\u0621-\u064A\s]/g, ' ')
            .replace(/\s+/g, ' ')
            .trim();
    }

    function normalizeAge(raw) {
        const clean = String(raw || '')
            .replace(/[٠-٩]/g, d => String('٠١٢٣٤٥٦٧٨٩'.indexOf(d)))
            .replace(/[۰-۹]/g, d => String('۰۱۲۳۴۵۶۷۸۹'.indexOf(d)))
            .replace(/[^0-9]/g, '');
        const n = parseInt(clean, 10);
        return (n >= 1 && n <= 120) ? n : null;
    }

    function assetUrl(path) {
        if (!path) return '';
        if (path.indexOf('asset.php') === 0 || path.indexOf('data:') === 0) return path;
        return 'asset.php?f=' + encodeURIComponent(path.replace(/^assets\//, ''));
    }

    function showToast(msg) {
        const el = document.getElementById('toast');
        el.textContent = msg;
        el.hidden = false;
        clearTimeout(el._t);
        el._t = setTimeout(() => { el.hidden = true; }, 2900);
    }

    function isBookUnlocked(bookId) {
        if (bookId === 'mojam_sighar') return true;
        if (bookId === 'nawawi_40') {
            return progress.teacherMode || progress.books.mojam_sighar.completed.length >= 28;
        }
        return false;
    }

    function bookUnlockHint(bookId) {
        if (bookId === 'mojam_sighar') return 'الكتاب الأول • مفتوح للبدء الآن';
        if (bookId === 'nawawi_40') {
            if (isBookUnlocked(bookId)) return 'مفتوح الآن — انطلق لحفظ الأربعين النووية!';
            const rem = Math.max(1, 28 - progress.books.mojam_sighar.completed.length);
            return `يفتح تلقائياً بعد إتمام معجم الصغار (تبقّى ${toAr(rem)} حديثاً)`;
        }
        if (bookId === 'umdah_ahkam') return 'يفتح بعد إتمام الأربعين النووية • قريباً';
        if (bookId === 'riyad_salihin') return 'يفتح بعد إتمام عمدة الأحكام • قريباً';
        return 'يفتح بعد إتمام رياض الصالحين • قريباً';
    }

    function isHadithUnlocked(bookId, hid) {
        if (progress.teacherMode) return true;
        const bp = progress.books[bookId];
        if (!bp) return hid === 1;
        return hid <= (bp.unlockedUpTo || 1) || bp.completed.includes(hid);
    }

    function getHadithRecord(bookId, hid) {
        const bp = progress.books[bookId];
        const raw = (bp && bp.records && bp.records[hid]) || {};
        const listened = !!raw.listened;
        const learned = !!raw.learned;
        const memorized = !!raw.memorized || (bp && bp.recited.includes(hid));
        const quizCompleted = !!raw.quizCompleted || (bp && bp.completed.includes(hid));
        const stars = (listened && learned ? 1 : 0) + (memorized ? 1 : 0) + (quizCompleted ? 1 : 0);
        const stepsDone = (listened ? 1 : 0) + (learned ? 1 : 0) + (memorized ? 1 : 0) + (quizCompleted ? 1 : 0);
        const pct = Math.round((stepsDone / 4) * 100);
        return { listened, learned, memorized, quizCompleted, stars, stepsDone, pct };
    }

    function markStep(bookId, hid, stepKey) {
        const bp = progress.books[bookId];
        if (!bp) return;
        if (!bp.records) bp.records = {};
        const rec = bp.records[hid] || {};
        if (!rec[stepKey]) {
            rec[stepKey] = true;
            bp.records[hid] = rec;
            if (stepKey === 'memorized') {
                if (!bp.recited.includes(hid)) bp.recited.push(hid);
                progress.points += 40;
            }
            if (stepKey === 'quizCompleted' || stepKey === 'memorized') {
                if (!bp.completed.includes(hid)) {
                    bp.completed.push(hid);
                    progress.points += 35;
                }
                const total = appData.datasets[bookId].hadiths.length;
                if (hid + 1 > (bp.unlockedUpTo || 1) && hid < total) {
                    bp.unlockedUpTo = hid + 1;
                }
            }
            saveProgress();
        }
    }

    function markMiniGameSolved(bookId, hid, field, pts) {
        const bp = progress.books[bookId];
        if (!bp) return;
        if (!Array.isArray(bp[field])) bp[field] = [];
        if (!bp[field].includes(hid)) {
            bp[field].push(hid);
            progress.points += (pts || 25);
            saveProgress();
        }
    }

    function addPoints(pts) {
        progress.points += pts;
        saveProgress();
    }

    function getRank() {
        const tot = progress.books.mojam_sighar.completed.length + progress.books.nawawi_40.completed.length;
        if (tot >= 60) return 'حافظ السنة';
        if (tot >= 40) return 'فارس الأربعين';
        if (tot >= 28) return 'نجم المعجم';
        if (tot >= 12) return 'صاحب الهمة';
        if (tot >= 4) return 'برعم السنة';
        return 'مُستكشف النور';
    }

    function computeMedals() {
        const mDone = progress.books.mojam_sighar.completed.length;
        const nDone = progress.books.nawawi_40.completed.length;
        const totalRec = progress.books.mojam_sighar.recited.length + progress.books.nawawi_40.recited.length;
        const galleryLen = (progress.myGallery || []).length;
        const anyListened = Object.values(progress.books.mojam_sighar.records || {}).some(r => r.listened)
            || Object.values(progress.books.nawawi_40.records || {}).some(r => r.listened);

        return [
            { id: 'first', icon: '🌟', title: 'أول خطوة', desc: 'إتمام أول حديث', earned: (mDone + nDone) >= 1, color: '#FFB000' },
            { id: 'listener', icon: '🎧', title: 'مستمع متقن', desc: 'الاستماع لتلاوة حديث', earned: anyListened, color: '#0099FF' },
            { id: 'reciter', icon: '🎙️', title: 'حافظ مسمّع', desc: 'تسميع ٣ أحاديث', earned: totalRec >= 3, color: '#FF476F' },
            { id: 'artist', icon: '🎨', title: 'فنان السنة', desc: 'حفظ لوحة في معرضي', earned: galleryLen >= 1, color: '#EC4899' },
            { id: 'quizzer', icon: '🏆', title: 'بطل المليون', desc: 'جمع ٥٬٠٠٠ نقطة', earned: progress.points >= 5000, color: '#8B5CF6' },
            { id: 'daily', icon: '☀️', title: 'نجم خطة اليوم', desc: 'إتمام خطوات اليوم الـ ٧', earned: (progress.checkedSteps || []).length >= 7, color: '#10B981' },
            { id: 'mojam', icon: '📘', title: 'نجم المعجم', desc: 'حفظ معجم الصغار كاملاً', earned: mDone >= 28, color: '#00BFA5' },
            { id: 'nawawi', icon: '📕', title: 'فارس الأربعين', desc: 'حفظ الأربعين النووية', earned: nDone >= 42, color: '#D81B4A' }
        ];
    }

    function getChapter(bookId, stageId) {
        const list = (appData.chapters && appData.chapters[bookId]) || appData.chapters.mojam_sighar;
        return list.find(c => c.id === stageId) || list[0];
    }

    function frontierId(bookId) {
        const ds = appData.datasets[bookId];
        const bp = progress.books[bookId];
        for (const h of ds.hadiths) {
            if (!bp.completed.includes(h.id) && isHadithUnlocked(bookId, h.id)) return h.id;
        }
        return bp.completed.length >= ds.hadiths.length ? ds.hadiths.length : 1;
    }

    function updateTopBar() {
        document.body.classList.toggle('dark', !!progress.darkMode);
        const bookId = isBookUnlocked(progress.activeBookId) ? progress.activeBookId : 'mojam_sighar';
        const bookTitle = bookId === 'nawawi_40' ? 'الأربعون النووية' : 'معجم الصغار';
        const ds = appData && appData.datasets[bookId];
        const total = ds ? ds.hadiths.length : 28;
        const done = progress.books[bookId].completed.length;
        const pct = Math.min(100, Math.round((done / Math.max(1, total)) * 100));

        document.getElementById('hdrName').textContent = progress.studentName.trim() || 'بطل السنة';
        document.getElementById('hdrRankSub').textContent = `${bookTitle} • ${getRank()}`;
        document.getElementById('hdrAvatar').src = assetUrl(progress.avatar === 'girl' ? 'img/girl_guide.png' : 'img/boy_guide.png');
        document.getElementById('hdrStreak').textContent = `🔥 ${toAr(progress.streakDays || 1)}`;
        document.getElementById('hdrStars').textContent = `${toAr(done)}/${toAr(total)}`;
        document.getElementById('rainbowFill').style.width = `${done > 0 ? Math.max(3, pct) : 0}%`;

        const pBtn = document.getElementById('btnParentsCorner');
        if (pBtn) pBtn.classList.toggle('teacher-on', !!progress.teacherMode);

        const moonIcon = progress.darkMode ? '☀️' : '🌙';
        document.getElementById('btnTheme').textContent = moonIcon;
        document.getElementById('btnStationTheme').textContent = moonIcon;
    }

    function getCtxApp() {
        return {
            data: appData,
            progress,
            isBookUnlocked,
            bookUnlockHint,
            isHadithUnlocked,
            getHadithRecord,
            markStep,
            markMiniGameSolved,
            addPoints,
            getChapter,
            assetUrl,
            toAr,
            formatSec,
            normalizeArabic,
            saveProgress,
            showToast,
            openPoster,
            openCert: openCertModal,
            refreshCurrentView: () => switchTab(currentTab),
            openStation: (bookId, hadith) => window.SunnahStation.open(bookId, hadith, getCtxApp()),
            notifyEmbedHeight
        };
    }

    function switchTab(tab) {
        window.SunnahStation.close(true);
        currentTab = tab;
        document.querySelectorAll('.tab-panel').forEach(p => { p.hidden = p.id !== `tab-${tab}`; });
        document.querySelectorAll('.dock-tab').forEach(b => { b.classList.toggle('active', b.dataset.tab === tab); });
        document.querySelectorAll('.dnav-pill').forEach(b => { b.classList.toggle('active', b.dataset.tab === tab); });

        const ctx = getCtxApp();
        if (tab === 'study') renderStudy();
        else if (tab === 'quiz') window.SunnahMillionaire.render(document.getElementById('tab-quiz'), ctx);
        else if (tab === 'practice') renderPractice();
        else if (tab === 'coloring') window.SunnahColoring.render(document.getElementById('tab-coloring'), ctx);
        else if (tab === 'stories') renderStories();

        updateTopBar();
        window.scrollTo({ top: 0, behavior: 'smooth' });
        notifyEmbedHeight();
    }

    /* ================= SCREEN TIME GUARD (Mujtahid-style Parental Control) ================= */
    function startScreenTimeTicker() {
        if (screenTimeTimer) clearInterval(screenTimeTimer);
        screenTimeTimer = setInterval(() => {
            if (document.hidden) return;
            if (progress.screenTimeDate !== todayKey()) {
                progress.screenTimeDate = todayKey();
                progress.screenTimeUsedSec = 0;
            }
            progress.screenTimeUsedSec = (progress.screenTimeUsedSec || 0) + 5;
            try { localStorage.setItem(STORAGE_KEY, JSON.stringify(progress)); } catch {}
            checkScreenTimeLock();
        }, 5000);
        checkScreenTimeLock();
    }

    function checkScreenTimeLock() {
        const limitMin = Number(progress.screenTimeLimitMin || 0);
        const overlay = document.getElementById('screenTimeOverlay');
        if (!overlay) return;
        if (limitMin > 0 && (progress.screenTimeUsedSec || 0) >= limitMin * 60) {
            overlay.hidden = false;
        } else {
            overlay.hidden = true;
        }
    }

    /* ================= PARENTS' CORNER WITH ADULT MATH GATE ("أسئلة الكبار") ================= */
    function openParentsModal(forceGate) {
        if (forceGate) parentsUnlocked = false;
        const a = 4 + Math.floor(Math.random() * 6);
        const b = 3 + Math.floor(Math.random() * 7);
        mathChallenge = { a, b, ans: a * b };
        renderParentsModal();
        document.getElementById('parentsModal').hidden = false;
    }

    function renderParentsModal() {
        const body = document.getElementById('parentsModalBody');
        if (!parentsUnlocked) {
            const { a, b, ans } = mathChallenge;
            const choices = [ans, ans + a, Math.max(2, ans - b), ans + 3]
                .filter((v, i, arr) => arr.indexOf(v) === i)
                .sort(() => Math.random() - 0.5);

            body.innerHTML = `
                <div class="parents-gate-box">
                    <div style="font-size:2.8rem;margin-bottom:4px;">🛡️</div>
                    <h3 style="margin:0 0 6px;color:var(--story-navy);font-size:1.2rem;">بوابة الكبار — للتأكد أنك ولي الأمر</h3>
                    <p style="margin:0 0 16px;color:var(--story-muted);font-size:.88rem;font-weight:700;">
                        لحماية إعدادات العائلة ووقت الشاشة، اختر الإجابة الصحيحة لحاصل الضرب التالي:
                    </p>
                    <div class="gate-equation">${toAr(a)} × ${toAr(b)} = ؟</div>
                    <div class="gate-choices">
                        ${choices.map(c => `<button type="button" class="candy-btn candy-sky" data-gateans="${c}">${toAr(c)}</button>`).join('')}
                    </div>
                    <div id="gateErr" style="color:var(--coral-dark);font-weight:900;font-size:.84rem;margin-top:10px;min-height:20px;"></div>
                </div>
            `;
            body.querySelectorAll('[data-gateans]').forEach(btn => {
                btn.onclick = () => {
                    if (Number(btn.dataset.gateans) === ans) {
                        parentsUnlocked = true;
                        if (window.SunnahSFX) window.SunnahSFX.correct();
                        renderParentsModal();
                    } else {
                        if (window.SunnahSFX) window.SunnahSFX.wrong();
                        const err = document.getElementById('gateErr');
                        if (err) err.textContent = 'إجابة غير صحيحة — هذه المنطقة مخصصة لولي الأمر فقط 😊';
                    }
                };
            });
            return;
        }

        const usedMin = Math.floor((progress.screenTimeUsedSec || 0) / 60);
        const limitMin = Number(progress.screenTimeLimitMin || 0);
        const mDone = progress.books.mojam_sighar.completed.length;
        const nDone = progress.books.nawawi_40.completed.length;
        const galCount = (progress.myGallery || []).length;

        body.innerHTML = `
            <div class="parents-grid">
                <!-- 1. Teacher / Unlock All Mode -->
                <div class="toy-card" style="border-color:var(--teal-main);margin-bottom:0;">
                    <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;margin-bottom:8px;">
                        <strong style="color:var(--story-navy);font-size:.98rem;">🎓 وضع المعلم / ولي الأمر</strong>
                        <span class="pill-stat ${progress.teacherMode ? 'pill-stars' : ''}" style="${progress.teacherMode ? '' : 'background:var(--subtle-surface);color:var(--story-muted);border:1px solid var(--subtle-border);'}">
                            ${progress.teacherMode ? 'مُفعّل ✓' : 'تدرّج تلقائي'}
                        </span>
                    </div>
                    <p style="margin:0 0 12px;font-size:.82rem;color:var(--story-muted);font-weight:700;">
                        عند التفعيل، تُفتح جميع الكتب والأحاديث السبعين فوراً للمراجعة أو التحفيظ الجماعي دون انتظار إنهاء المحطة السابقة.
                    </p>
                    <button type="button" class="candy-btn ${progress.teacherMode ? 'candy-coral' : 'candy-emerald'} full sm" id="btnParentToggleTeacher">
                        ${progress.teacherMode ? '🔒 العودة للتدرّج التعليمي التلقائي' : '🔓 فتح جميع الكتب والأحاديث الآن'}
                    </button>
                </div>

                <!-- 2. Screen Time Daily Guard -->
                <div class="toy-card" style="border-color:var(--violet-main);margin-bottom:0;">
                    <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:6px;">
                        <strong style="color:var(--story-navy);font-size:.98rem;">⏱️ وقت الشاشة اليومي</strong>
                        <span style="font-size:.78rem;font-weight:900;color:var(--violet-dark);">المُستخدم اليوم: ${toAr(usedMin)} دقيقة</span>
                    </div>
                    <p style="margin:0 0 10px;font-size:.82rem;color:var(--story-muted);font-weight:700;">
                        حدّد المدة المناسبة لطفلك يومياً، وسيتوقف الموقع بلطف مع رسالة تشجيعية عند انتهاء الوقت.
                    </p>
                    <div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:10px;">
                        ${[0, 15, 30, 45, 60].map(m => `
                            <button type="button" class="filter-pill ${limitMin === m ? 'active' : ''}" data-stlimit="${m}">
                                ${m === 0 ? 'مفتوح' : `${toAr(m)} دقيقة`}
                            </button>
                        `).join('')}
                    </div>
                    ${limitMin > 0 ? `<button type="button" class="candy-btn candy-soft sm full" id="btnResetScreenTime">↺ تصفير عدّاد اليوم (+تمديد)</button>` : ''}
                </div>
            </div>

            <!-- 3. Family Quick Progress Summary -->
            <div class="toy-card" style="margin-top:12px;background:var(--sky-soft);border-color:var(--sky-light);">
                <div style="font-weight:900;color:var(--story-navy);margin-bottom:8px;">📊 ملخص إنجاز الطفل: ${progress.studentName.trim() || 'بطل السنة'}</div>
                <div class="stats-grid" style="grid-template-columns:repeat(4,1fr);margin:6px 0 12px;">
                    <div class="stat-tile"><strong>${toAr(mDone)}/٢٨</strong><small>معجم الصغار</small></div>
                    <div class="stat-tile"><strong>${toAr(nDone)}/٤٢</strong><small>الأربعون</small></div>
                    <div class="stat-tile"><strong>${toAr(progress.points)}</strong><small>النقاط</small></div>
                    <div class="stat-tile"><strong>${toAr(galCount)}</strong><small>لوحات معرضي</small></div>
                </div>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                    <button type="button" class="candy-btn sm" id="btnParentOpenDash">📊 لوحة التقدّم التفصيلية</button>
                    <button type="button" class="candy-btn candy-gold sm" id="btnParentOpenCert">🏅 الشهادات والطباعة</button>
                    <button type="button" class="candy-btn candy-soft sm" id="btnParentOpenProfile">👤 تعديل بيانات الطفل</button>
                </div>
            </div>
        `;

        document.getElementById('btnParentToggleTeacher').onclick = () => {
            progress.teacherMode = !progress.teacherMode;
            saveProgress();
            showToast(progress.teacherMode ? '🎓 تم فتح جميع الكتب والأحاديث لولي الأمر والمعلم' : '🔒 تم العودة للتدرّج التعليمي');
            renderParentsModal();
            if (!window.SunnahStation.getState()) switchTab(currentTab);
        };
        body.querySelectorAll('[data-stlimit]').forEach(b => {
            b.onclick = () => {
                progress.screenTimeLimitMin = Number(b.dataset.stlimit);
                saveProgress();
                checkScreenTimeLock();
                renderParentsModal();
                showToast(progress.screenTimeLimitMin ? `⏱️ تم ضبط وقت الشاشة على ${toAr(progress.screenTimeLimitMin)} دقيقة يومياً` : 'تم إلغاء حد وقت الشاشة');
            };
        });
        const rstSt = document.getElementById('btnResetScreenTime');
        if (rstSt) {
            rstSt.onclick = () => {
                progress.screenTimeUsedSec = 0;
                saveProgress();
                checkScreenTimeLock();
                renderParentsModal();
                showToast('تم تصفير عدّاد وقت الشاشة لليوم ⏱️');
            };
        }
        document.getElementById('btnParentOpenDash').onclick = () => {
            document.getElementById('parentsModal').hidden = true;
            openDashboardModal();
        };
        document.getElementById('btnParentOpenCert').onclick = () => {
            document.getElementById('parentsModal').hidden = true;
            openCertModal(progress.activeBookId);
        };
        document.getElementById('btnParentOpenProfile').onclick = () => {
            document.getElementById('parentsModal').hidden = true;
            document.getElementById('btnProfile').click();
        };
    }

    /* ================= TAB 1: MUJTAHID-INSPIRED PLAYFUL KIDS HOMEPAGE & JOURNEY MAP ================= */
    function renderStudy() {
        const bookId = isBookUnlocked(progress.activeBookId) ? progress.activeBookId : 'mojam_sighar';
        progress.activeBookId = bookId;
        const ds = appData.datasets[bookId];
        const bp = progress.books[bookId];
        const chapters = appData.chapters[bookId] || appData.chapters.mojam_sighar;
        const fId = frontierId(bookId);
        const fHadith = ds.hadiths.find(h => h.id === fId) || ds.hadiths[0];
        const activeWorld = getChapter(bookId, selectedWorldId);
        const worldHadiths = ds.hadiths.filter(h => h.stage === selectedWorldId);
        const qNorm = normalizeArabic(searchQuery);
        const medals = computeMedals();
        const earnedMedals = medals.filter(m => m.earned).length;
        const heroName = progress.studentName.trim() || 'بطل السنة';
        const galCount = (progress.myGallery || []).length;

        const filtered = worldHadiths.filter(h => {
            if (mapFilter === 'open' && (!isHadithUnlocked(bookId, h.id) || bp.completed.includes(h.id))) return false;
            if (mapFilter === 'done' && !bp.completed.includes(h.id)) return false;
            if (mapFilter === 'recite' && (!isHadithUnlocked(bookId, h.id) || bp.recited.includes(h.id))) return false;
            if (qNorm) {
                const hay = normalizeArabic(h.title + ' ' + h.header + ' ' + (h.paragraphs || []).join(' '));
                if (!hay.includes(qNorm)) return false;
            }
            return true;
        });

        const root = document.getElementById('tab-study');
        root.innerHTML = `
            <!-- 1. FULL-WIDTH ANIMATED STORYBOOK HERO (Mujtahid & Amira-inspired with Omar & Maryam!) -->
            <section class="portal-hero">
                <div class="portal-hero-deco" aria-hidden="true"></div>
                <div class="portal-hero-grid">
                    <div class="portal-hero-copy">
                        <div class="hero-kicker-pills">
                            <span>✨ عالم عمر ومريم للسنة النبوية</span>
                            <span>🛡️ آمن ومجاني ١٠٠٪</span>
                        </div>
                        <h1 class="portal-hero-title">
                            مرحباً يا <span class="hero-name-hl">${heroName}</span>!<br>
                            هيا نحفظ ونلعب مع أحاديث النبي ﷺ
                        </h1>
                        <p class="portal-hero-sub">
                            استمع لتلاوة الأحاديث كلمة بكلمة، افهم معانيها بالصور، سمّع بصوتك، وتحدَّ أبطال السنة في «من سيربح مليون حسنة؟» ولوّن لوحاتك في معرضك الخاص!
                        </p>
                        <div class="portal-hero-ctas">
                            <button type="button" class="candy-btn candy-gold" id="btnContinueHero">▶ أكمل رحلتك: ${fHadith.header}</button>
                            <button type="button" class="candy-btn candy-violet" id="btnHeroQuiz">⚡ مسابقة مليون حسنة</button>
                            <button type="button" class="candy-btn candy-soft" id="btnQuickBrowseMap">📖 فهرس الأحاديث</button>
                        </div>
                    </div>

                    <div class="portal-hero-stage">
                        <div class="mascot-stage-glow"></div>
                        <img src="asset.php?f=img/boy_guide.png" alt="عمر" class="hero-mascot m-boy">
                        <div class="hero-next-bubble" id="btnBubbleContinue" title="افتح محطتك الحالية">
                            <span style="font-size:.7rem;font-weight:900;color:var(--teal-dark);">محطتك الآن في ${ds.meta.title}</span>
                            <strong style="font-size:.88rem;color:var(--story-navy);">${fHadith.title}</strong>
                        </div>
                        <img src="asset.php?f=img/girl_guide.png" alt="مريم" class="hero-mascot m-girl">
                    </div>
                </div>
            </section>

            <!-- 2. INTERACTIVE WORLDS PORTAL STRIP ("استكشف عوالم المنصة") -->
            <section class="worlds-portal-strip">
                <button type="button" class="portal-tile" data-jump="quiz" style="--pt-bg:#F3EDFF;--pt-c:#7C3AED;--pt-bd:#C4B5FD;">
                    <span class="pt-icon">🎮</span>
                    <div><strong>مليون حسنة</strong><small>١٥ سؤالاً و٤ وسائل مساعدة</small></div>
                </button>
                <button type="button" class="portal-tile" data-jump="coloring" style="--pt-bg:#FFEBF0;--pt-c:#E11D48;--pt-bd:#FDA4AF;">
                    <span class="pt-icon">🎨</span>
                    <div><strong>المرسم ومعرضي</strong><small>${galCount ? `${toAr(galCount)} لوحة محفوظة` : 'لوّن واحفظ رسوماتك'}</small></div>
                </button>
                <button type="button" class="portal-tile" data-jump="stories" style="--pt-bg:#FFF4DC;--pt-c:#D97706;--pt-bd:#FCD34D;">
                    <span class="pt-icon">🎧</span>
                    <div><strong>واحة الاستماع</strong><small>تلاوة متواصلة وحديث اليوم</small></div>
                </button>
                <button type="button" class="portal-tile" data-jump="practice" style="--pt-bg:#E6FAF3;--pt-c:#059669;--pt-bd:#6EE7B7;">
                    <span class="pt-icon">✨</span>
                    <div><strong>خطة الوالدين</strong><small>٧ خطوات لحفظ حديث يومياً</small></div>
                </button>
            </section>

            <!-- 3. SEQUENTIAL ILLUSTRATED BOOKS SHELF (5-Column Desktop Showcase) -->
            <div class="row-head" style="margin-top:6px;">
                <h2>📚 مسار كتب السنة النبوية (تُفتح تباعاً)</h2>
                <button type="button" class="pill-link" id="btnOpenLibrary">عرض المكتبة كاملة ⬅️</button>
            </div>

            <div class="books-portal-grid">
                ${appData.books.map((b, idx) => {
                    const unlocked = b.isAvailable && isBookUnlocked(b.id);
                    const sel = b.id === bookId && unlocked;
                    const done = b.isAvailable ? progress.books[b.id].completed.length : 0;
                    const pct = Math.round((done / Math.max(1, b.hadithCount)) * 100);
                    return `
                        <button type="button" class="book-portal-card ${sel ? 'active' : ''} ${!unlocked ? 'locked' : ''}"
                                data-book="${b.id}" style="--b-accent:${b.accent};--b-dark:${b.accentDark};">
                            <div class="bpc-cover-wrap">
                                <img src="${b.cover}" alt="${b.title}" class="bpc-cover" loading="lazy">
                                <span class="bpc-lvl">الكتاب ${toAr(idx + 1)}</span>
                                ${!unlocked ? `<div class="bpc-lock">🔒</div>` : (sel ? `<span class="bpc-active-tag">نشط ✓</span>` : '')}
                            </div>
                            <div class="bpc-body">
                                <div class="bpc-title">${b.title}</div>
                                <div class="bpc-sub">${unlocked ? `${toAr(done)} / ${toAr(b.hadithCount)} حديث` : (b.isAvailable ? 'يُفتح بعد السابق' : 'قريباً')}</div>
                                ${unlocked ? `<div class="bpc-bar"><div style="width:${pct}%;"></div></div>` : ''}
                            </div>
                        </button>
                    `;
                }).join('')}
            </div>

            ${lockedBookHint ? `<div class="lock-banner">🔒 ${lockedBookHint}</div>` : ''}

            <!-- 4. 4-DOOR ILLUSTRATED WORLDS GRID (4-Col Desktop / 2x2 Mobile) -->
            <div class="row-head">
                <h2>🗺️ أبواب العوالم الأربعة في ${ds.meta.title}</h2>
                <span style="font-size:.8rem;color:var(--story-muted);font-weight:800;">اختر باباً لاستكشاف أحاديثه</span>
            </div>
            <div class="worlds-grid">
                ${chapters.map(ch => {
                    const chHadiths = ds.hadiths.filter(h => h.stage === ch.id);
                    const chDone = chHadiths.filter(h => bp.completed.includes(h.id)).length;
                    const active = ch.id === selectedWorldId;
                    return `
                        <button type="button" class="world-door ${active ? 'active' : ''}" data-world="${ch.id}"
                                style="--w-main:${ch.main};--w-dark:${ch.dark};--w-ink:${ch.ink};--w-bg:${ch.bg};--w-border:${ch.border};">
                            <div class="world-scene-wrap">
                                <img src="${assetUrl(ch.scene)}" alt="${ch.name}" class="world-scene" loading="lazy">
                                <div class="world-scene-overlay"></div>
                                <span class="world-ord-badge">${ch.ord}</span>
                                <span class="world-prog-badge">⭐ ${toAr(chDone)}/${toAr(chHadiths.length)}</span>
                            </div>
                            <div class="world-door-body">
                                <div class="world-door-title">${ch.name}</div>
                                <div class="world-door-range">الأحاديث ${ch.range}</div>
                            </div>
                        </button>
                    `;
                }).join('')}
            </div>

            <!-- 5. Selected World Summary & Filters -->
            <div class="toy-card" style="border-color:${activeWorld.border};background:${progress.darkMode ? 'var(--surface-white)' : activeWorld.bg};">
                <div style="display:flex;align-items:center;gap:12px;">
                    <img src="${assetUrl(activeWorld.guide)}" alt="" style="width:52px;height:52px;border-radius:50%;background:#fff;border:2.5px solid ${activeWorld.main};">
                    <div>
                        <strong style="color:${progress.darkMode ? activeWorld.main : activeWorld.ink};font-size:1.02rem;">${activeWorld.ord} — ${activeWorld.name}</strong>
                        <div style="font-size:.84rem;color:var(--story-muted);font-weight:700;">${activeWorld.story}</div>
                    </div>
                </div>
            </div>

            <div class="filter-bar">
                <button type="button" class="filter-pill ${mapFilter === 'all' ? 'active' : ''}" data-mf="all">الكل</button>
                <button type="button" class="filter-pill ${mapFilter === 'open' ? 'active' : ''}" data-mf="open">مفتوحة</button>
                <button type="button" class="filter-pill ${mapFilter === 'done' ? 'active' : ''}" data-mf="done">مكتملة</button>
                <button type="button" class="filter-pill ${mapFilter === 'recite' ? 'active' : ''}" data-mf="recite">تحتاج تسميع</button>
                <input type="search" class="search-input" id="mapSearchInput" placeholder="ابحث في هذا الباب..." value="${searchQuery}">
            </div>

            <!-- 6. 2-Column Desktop Stepping-Stone Hadith Adventure Grid -->
            <div class="hadith-path portal-hadith-grid">
                ${filtered.length ? filtered.map(h => {
                    const unlocked = isHadithUnlocked(bookId, h.id);
                    const rec = getHadithRecord(bookId, h.id);
                    const isFront = h.id === fId && !rec.quizCompleted;
                    return `
                        <article class="hadith-node ${rec.quizCompleted ? 'done' : ''} ${isFront ? 'frontier' : ''} ${!unlocked ? 'locked' : ''}" data-hid="${h.id}">
                            <div class="node-num-badge" style="--n-color:${activeWorld.main};">
                                ${unlocked ? toAr(h.id) : '🔒'}
                            </div>
                            ${h.poster ? `<img src="${assetUrl(h.poster)}" alt="" class="node-poster-mini" loading="lazy">` : ''}
                            <div class="node-info">
                                <div class="node-header">${h.header}</div>
                                <div class="node-title">${h.title}</div>
                                <div class="node-stars">
                                    <span class="stars-row">${'★'.repeat(rec.stars)}${'☆'.repeat(3 - rec.stars)}</span>
                                    <span>${!unlocked ? 'يُفتح بعد السابق' : (rec.quizCompleted ? 'مكتمل ✓' : (isFront ? 'محطتك الآن!' : 'مفتوح'))}</span>
                                </div>
                            </div>
                            <span style="font-size:1.15rem;color:${activeWorld.main};">${unlocked ? '◀' : '🔒'}</span>
                        </article>
                    `;
                }).join('') : `<div class="toy-card" style="text-align:center;color:var(--story-muted);grid-column:1/-1;">لا توجد أحاديث مطابقة لهذا التصنيف.</div>`}
            </div>

            <!-- 7. COLLECTIBLE MEDALS SHELF ("ميدالياتي وإنجازاتي") -->
            <div class="row-head" style="margin-top:22px;">
                <h2>🏅 ميداليات البطل وإنجازاته (${toAr(earnedMedals)} / ${toAr(medals.length)})</h2>
                <button type="button" class="pill-link" id="btnOpenDashFromHome">📊 لوحة التقدّم</button>
            </div>
            <div class="medals-grid">
                ${medals.map(m => `
                    <div class="medal-card ${m.earned ? 'earned' : 'locked'}" style="--m-col:${m.color};">
                        <div class="medal-icon">${m.icon}</div>
                        <div class="medal-title">${m.title}</div>
                        <div class="medal-desc">${m.desc}</div>
                    </div>
                `).join('')}
            </div>
        `;

        document.getElementById('btnOpenLibrary').onclick = openLibraryModal;
        document.getElementById('btnContinueHero').onclick = () => window.SunnahStation.open(bookId, fHadith, getCtxApp());
        document.getElementById('btnBubbleContinue').onclick = () => window.SunnahStation.open(bookId, fHadith, getCtxApp());
        document.getElementById('btnHeroQuiz').onclick = () => switchTab('quiz');
        document.getElementById('btnQuickBrowseMap').onclick = () => openHadithBrowserModal(bookId);
        document.getElementById('btnOpenDashFromHome').onclick = openDashboardModal;

        root.querySelectorAll('[data-jump]').forEach(btn => {
            btn.onclick = () => switchTab(btn.dataset.jump);
        });

        root.querySelectorAll('[data-book]').forEach(btn => {
            btn.onclick = () => {
                const bid = btn.dataset.book;
                const b = appData.books.find(x => x.id === bid);
                if (b.isAvailable && isBookUnlocked(bid)) {
                    lockedBookHint = '';
                    progress.activeBookId = bid;
                    selectedWorldId = 1;
                    saveProgress();
                    renderStudy();
                } else {
                    lockedBookHint = `${b.title}: ${bookUnlockHint(bid)}`;
                    renderStudy();
                }
            };
        });

        root.querySelectorAll('[data-world]').forEach(btn => {
            btn.onclick = () => { selectedWorldId = Number(btn.dataset.world); renderStudy(); };
        });

        root.querySelectorAll('[data-mf]').forEach(btn => {
            btn.onclick = () => { mapFilter = btn.dataset.mf; renderStudy(); };
        });

        document.getElementById('mapSearchInput').oninput = (e) => {
            searchQuery = e.target.value;
            renderStudy();
            const inp = document.getElementById('mapSearchInput');
            if (inp) { inp.focus(); inp.setSelectionRange(inp.value.length, inp.value.length); }
        };

        root.querySelectorAll('[data-hid]').forEach(card => {
            card.onclick = () => {
                const hid = Number(card.dataset.hid);
                if (!isHadithUnlocked(bookId, hid)) {
                    showToast('أتمم الحديث السابق أولاً أو فعّل وضع المعلم من ركن الأهل 🛡️');
                    return;
                }
                const h = ds.hadiths.find(x => x.id === hid);
                window.SunnahStation.open(bookId, h, getCtxApp());
            };
        });
    }

    /* ================= TAB 3: EXACT 1:1 DAILY PRACTICE ================= */
    function renderPractice() {
        const bookId = isBookUnlocked(progress.activeBookId) ? progress.activeBookId : 'mojam_sighar';
        const ds = appData.datasets[bookId];
        const todayH = ds.hadiths.find(h => h.id === frontierId(bookId)) || ds.hadiths[0];
        const steps = appData.dailyMethodSteps || [];
        const deeds = appData.dailyDeeds || [];
        const doneSteps = steps.filter(s => progress.checkedSteps.includes(s.id)).length;
        const stepPct = Math.round((doneSteps / Math.max(1, steps.length)) * 100);
        const allStepsDone = steps.length > 0 && doneSteps === steps.length;

        const root = document.getElementById('tab-practice');
        root.innerHTML = `
            <div class="practice-hero">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
                    <span class="practice-tag">#معجم_الصغار • خطة الوالدين والطفل</span>
                    <span class="practice-counter">${toAr(doneSteps)} / ${toAr(steps.length)} خطوات</span>
                </div>
                <div style="display:flex;align-items:center;gap:12px;">
                    <img src="asset.php?f=img/book_guide.png" alt="" class="spotlight-mascot" style="width:68px;height:68px;">
                    <div style="flex:1;min-width:0;">
                        <h2 style="margin:0 0 4px;font-size:1.18rem;font-weight:900;color:#fff;">حفّظ ولدك حديثاً واحداً كل يوم</h2>
                        <div style="font-size:.82rem;opacity:.92;font-weight:700;">الطريقة التربوية العملية لترسيخ السنة في قلب طفلك</div>
                    </div>
                </div>
                <div class="practice-prog-track"><div class="practice-prog-fill" style="width:${stepPct}%;"></div></div>
                <button type="button" class="candy-btn candy-gold full" id="btnPracticeToday" style="margin-top:12px;">
                    ✨ حديث اليوم: ${todayH.header} — ${todayH.title} ⬅️
                </button>
            </div>

            ${allStepsDone ? `
                <div class="toy-card" style="background:var(--gold-soft);border:2.5px solid var(--gold-main);text-align:center;">
                    <div style="font-size:2rem;">🏆</div>
                    <div style="font-weight:900;color:var(--gold-deep);font-size:1rem;">ما شاء الله! أتممتم خطة اليوم كاملة!</div>
                    <div style="font-size:.82rem;color:var(--story-muted);font-weight:700;margin-top:3px;">بارك الله فيكم وفي بطلكم الصغير — ثمرة الاستمرار عظيمة بإذن الله.</div>
                </div>
            ` : ''}

            <div class="practice-split-grid">
                <div>
                    <div class="row-head">
                        <h2>📋 خطوات الحفظ اليومية الـ ٧</h2>
                        ${doneSteps > 0 ? `<button type="button" class="pill-link" id="btnResetDailySteps">↺ تصفير اليوم</button>` : ''}
                    </div>
                    ${steps.map(step => {
                        const done = progress.checkedSteps.includes(step.id);
                        const acc = step.accent || '#00BFA5';
                        return `
                            <div class="practice-step-card ${done ? 'checked' : ''}" data-pstep="${step.id}" style="--step-acc:${acc};">
                                <div class="practice-step-icon">${done ? '✓' : (step.icon || toAr(step.id))}</div>
                                <div style="flex:1;min-width:0;">
                                    <span class="practice-step-num">الخطوة ${toAr(step.id)}</span>
                                    <strong style="display:block;font-size:.93rem;color:var(--story-navy);">${step.title}</strong>
                                    <div style="font-size:.8rem;color:var(--story-muted);margin-top:2px;">${step.desc}</div>
                                </div>
                                <div class="check-circle">${done ? '✓' : ''}</div>
                            </div>
                        `;
                    }).join('')}
                </div>

                <div>
                    <div class="row-head">
                        <h2>🌱 أخلاق وأعمال صالحة أطبقها اليوم</h2>
                    </div>
                    ${deeds.map(deed => {
                        const done = progress.checkedDeeds.includes(deed.id);
                        const acc = deed.accent || '#FF476F';
                        return `
                            <div class="practice-step-card deed ${done ? 'checked' : ''}" data-deed="${deed.id}" style="--step-acc:${acc};">
                                <div class="check-circle" style="margin-top:2px;">${done ? '✓' : ''}</div>
                                <div style="flex:1;min-width:0;">
                                    <strong style="display:block;font-size:.92rem;color:var(--story-navy);">${deed.title}</strong>
                                    ${deed.hadithRef ? `<div style="font-size:.76rem;color:var(--teal-dark);font-weight:800;margin-top:2px;">📖 ${deed.hadithRef}</div>` : ''}
                                </div>
                                <span class="deed-pts-pill ${done ? 'done' : ''}">
                                    ${done ? 'تم ✓' : `+${toAr(deed.points)} نقطة`}
                                </span>
                            </div>
                        `;
                    }).join('')}
                </div>
            </div>
        `;

        document.getElementById('btnPracticeToday').onclick = () => window.SunnahStation.open(bookId, todayH, getCtxApp());
        const resetBtn = document.getElementById('btnResetDailySteps');
        if (resetBtn) {
            resetBtn.onclick = () => { progress.checkedSteps = []; saveProgress(); renderPractice(); };
        }
        root.querySelectorAll('[data-pstep]').forEach(el => {
            el.onclick = () => {
                const id = Number(el.dataset.pstep);
                if (progress.checkedSteps.includes(id)) {
                    progress.checkedSteps = progress.checkedSteps.filter(x => x !== id);
                } else {
                    progress.checkedSteps.push(id);
                    if (progress.checkedSteps.length >= steps.length) {
                        if (window.SunnahSFX) window.SunnahSFX.sparkle();
                        addPoints(100);
                        showToast('ما شاء الله! أتممتم خطة اليوم الـ ٧ (+١٠٠ نقطة) 🏆');
                    } else if (window.SunnahSFX) {
                        window.SunnahSFX.correct();
                    }
                }
                saveProgress();
                renderPractice();
            };
        });
        root.querySelectorAll('[data-deed]').forEach(el => {
            el.onclick = () => {
                const id = Number(el.dataset.deed);
                const d = deeds.find(x => x.id === id);
                if (progress.checkedDeeds.includes(id)) {
                    progress.checkedDeeds = progress.checkedDeeds.filter(x => x !== id);
                } else {
                    progress.checkedDeeds.push(id);
                    addPoints(d.points);
                    if (window.SunnahSFX) window.SunnahSFX.correct();
                    showToast(`بارك الله فيك! (+${toAr(d.points)} نقطة) 🌟`);
                }
                saveProgress();
                renderPractice();
            };
        });
    }

    /* ================= TAB 5: AUDIO STORIES OASIS ================= */
    function renderStories() {
        if (!isBookUnlocked(playlistBookId)) playlistBookId = 'mojam_sighar';
        const availBooks = (appData.books || []).filter(b => b.isAvailable);
        const ds = appData.datasets[playlistBookId];
        const list = ds.hadiths || [];
        const dayIdx = Math.floor((new Date() - new Date(new Date().getFullYear(), 0, 0)) / 86400000);
        const mojamList = (appData.datasets.mojam_sighar && appData.datasets.mojam_sighar.hadiths) || [];
        const spotlightH = mojamList.length ? mojamList[dayIdx % mojamList.length] : list[0];
        const activeCur = (playlistIndex >= 0 && playlistIndex < list.length) ? list[playlistIndex] : null;
        const isPlaying = !!(playlistAudio && !playlistAudio.paused);

        const root = document.getElementById('tab-stories');
        root.innerHTML = `
            ${spotlightH ? `
                <div class="spotlight-card" style="background:linear-gradient(135deg,#FF9800 0%,#FF476F 60%,#D81B4A 100%);border-color:#FFD54F;">
                    <div class="spotlight-inner">
                        <img src="${assetUrl(spotlightH.poster)}" alt="${spotlightH.title}" class="spotlight-mascot" style="object-fit:cover;padding:0;width:86px;height:86px;">
                        <div style="flex:1;min-width:0;">
                            <div style="font-size:.78rem;font-weight:900;color:#FFF5B0;">☀️ حديث اليوم • معجم الصغار</div>
                            <h2 style="margin:3px 0 4px;font-size:1.16rem;font-weight:900;">${spotlightH.header}: ${spotlightH.title}</h2>
                            ${spotlightH.meaning ? `<div style="font-size:.82rem;opacity:.93;line-height:1.45;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">${spotlightH.meaning}</div>` : ''}
                            <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:9px;">
                                <button type="button" class="candy-btn candy-gold sm" id="btnSpotListen">▶ استمع الآن</button>
                                <button type="button" class="candy-btn candy-soft sm" id="btnSpotStudy">📖 احفظه الآن</button>
                            </div>
                        </div>
                    </div>
                </div>
            ` : ''}

            ${activeCur ? `
                <div class="story-now-playing">
                    <div style="display:flex;align-items:center;gap:10px;">
                        <button type="button" class="play-fab" id="plPlay" style="width:42px;height:42px;font-size:1rem;">${isPlaying ? '⏸' : '▶'}</button>
                        <div style="flex:1;min-width:0;">
                            <div style="font-size:.74rem;font-weight:900;color:var(--sky-dark);">🎧 يُتلى الآن — ${ds.meta.title}</div>
                            <div style="font-size:.9rem;font-weight:900;color:var(--story-navy);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${activeCur.header}: ${activeCur.title}</div>
                            <div class="story-prog-row">
                                <div class="story-prog-track"><div class="story-prog-fill" id="storyProgressFill" style="width:${playlistAudio && playlistAudio.duration ? Math.min(100, (playlistAudio.currentTime / playlistAudio.duration) * 100) : 0}%;"></div></div>
                                <span id="storyTimeLbl">${formatSec(playlistAudio ? playlistAudio.currentTime : 0)} / ${formatSec((playlistAudio && playlistAudio.duration) || activeCur.duration)}</span>
                            </div>
                        </div>
                        <button type="button" class="candy-btn candy-soft sm" id="plNext" title="الحديث التالي">⏭</button>
                    </div>
                </div>
            ` : ''}

            <div class="row-head">
                <h2>🎧 واحة الاستماع المتواصل</h2>
                <span style="font-size:.78rem;color:var(--story-muted);font-weight:800;">اضغط أي قصة لتشغيلها تلقائياً</span>
            </div>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:12px;">
                ${availBooks.map(book => {
                    const unlocked = isBookUnlocked(book.id);
                    const active = playlistBookId === book.id && unlocked;
                    return `
                        <button type="button" class="book-chip ${active ? 'active' : ''} ${!unlocked ? 'locked' : ''}"
                                data-plbook="${book.id}" style="min-width:0;width:100%;--b-accent:${book.accent};--b-dark:${book.accentDark};">
                            <img src="${book.cover}" alt="${book.title}" class="book-chip-cover" style="width:44px;height:44px;border-radius:12px;">
                            <div style="min-width:0;flex:1;">
                                <div class="book-chip-title">${book.title}</div>
                                <div class="book-chip-sub">${unlocked ? `${toAr(book.hadithCount)} قصة صوتية` : '🔒 مغلق مؤقتاً'}</div>
                            </div>
                        </button>
                    `;
                }).join('')}
            </div>

            ${storiesLockedNotice ? `<div class="lock-banner">🔒 ${storiesLockedNotice}</div>` : ''}

            <div class="hadith-path portal-hadith-grid">
                ${list.map((h, i) => {
                    const isCur = i === playlistIndex;
                    const lesson = (h.lessons && h.lessons[0]) || h.meaning || '';
                    return `
                        <article class="hadith-node ${isCur ? 'frontier' : ''}" data-plidx="${i}">
                            ${h.poster ? `<img src="${assetUrl(h.poster)}" alt="${h.title}" class="node-poster-mini" style="width:58px;height:58px;border-radius:16px;" loading="lazy">` : `<div class="node-num-badge">${toAr(h.id)}</div>`}
                            <div class="node-info">
                                <div class="node-header">${h.header} • ⏱️ ${formatSec(h.duration)}</div>
                                <div class="node-title">${h.title}</div>
                                ${lesson ? `<div style="font-size:.77rem;color:var(--story-muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${lesson}</div>` : ''}
                            </div>
                            <button type="button" class="story-play-circle ${isCur && isPlaying ? 'playing' : ''}" data-plplay="${i}" aria-label="تشغيل ${h.title}">
                                ${isCur && isPlaying ? '⏸' : '▶'}
                            </button>
                        </article>
                    `;
                }).join('')}
            </div>
        `;

        const bindAudioEvents = (audioEl, totalLen) => {
            audioEl.ontimeupdate = () => {
                const fill = document.getElementById('storyProgressFill');
                const lbl = document.getElementById('storyTimeLbl');
                const dur = audioEl.duration || (list[playlistIndex] && list[playlistIndex].duration) || 1;
                if (fill) fill.style.width = `${Math.min(100, (audioEl.currentTime / dur) * 100)}%`;
                if (lbl) lbl.textContent = `${formatSec(audioEl.currentTime)} / ${formatSec(dur)}`;
            };
            audioEl.onended = () => playIdx((playlistIndex + 1) % totalLen);
        };

        const playIdx = (i) => {
            playlistIndex = (i + list.length) % list.length;
            if (playlistAudio) playlistAudio.pause();
            playlistAudio = new Audio(assetUrl(list[playlistIndex].audio));
            bindAudioEvents(playlistAudio, list.length);
            playlistAudio.play().catch(() => {});
            renderStories();
        };

        if (spotlightH) {
            document.getElementById('btnSpotListen').onclick = () => {
                playlistBookId = 'mojam_sighar';
                const idx = mojamList.findIndex(x => x.id === spotlightH.id);
                playlistIndex = Math.max(0, idx);
                if (playlistAudio) playlistAudio.pause();
                playlistAudio = new Audio(assetUrl(spotlightH.audio));
                bindAudioEvents(playlistAudio, mojamList.length);
                playlistAudio.play().catch(() => {});
                renderStories();
            };
            document.getElementById('btnSpotStudy').onclick = () => {
                if (playlistAudio) playlistAudio.pause();
                window.SunnahStation.open('mojam_sighar', spotlightH, getCtxApp());
            };
        }

        const plPlay = document.getElementById('plPlay');
        if (plPlay) {
            plPlay.onclick = () => {
                if (!playlistAudio) playIdx(Math.max(0, playlistIndex));
                else if (playlistAudio.paused) { playlistAudio.play().catch(() => {}); renderStories(); }
                else { playlistAudio.pause(); renderStories(); }
            };
        }
        const plNext = document.getElementById('plNext');
        if (plNext) plNext.onclick = () => playIdx(playlistIndex + 1);

        root.querySelectorAll('[data-plbook]').forEach(b => {
            b.onclick = () => {
                const bid = b.dataset.plbook;
                if (!isBookUnlocked(bid)) {
                    const bk = availBooks.find(x => x.id === bid);
                    storiesLockedNotice = `${bk ? bk.title : ''}: ${bookUnlockHint(bid)}`;
                    renderStories();
                    return;
                }
                storiesLockedNotice = '';
                if (playlistBookId !== bid) {
                    if (playlistAudio) { playlistAudio.pause(); playlistAudio = null; }
                    playlistBookId = bid;
                    playlistIndex = -1;
                }
                renderStories();
            };
        });

        root.querySelectorAll('[data-plidx]').forEach(c => {
            c.onclick = (e) => {
                const idx = Number(c.dataset.plidx);
                if (e.target.closest('[data-plplay]') && idx === playlistIndex && playlistAudio) {
                    if (playlistAudio.paused) playlistAudio.play().catch(() => {});
                    else playlistAudio.pause();
                    renderStories();
                } else {
                    playIdx(idx);
                }
            };
        });
    }

    /* ================= MODALS: BROWSER, LIBRARY, CIRCULAR-RING DASHBOARD, POSTER, CERT ================= */
    function openHadithBrowserModal(bookId) {
        const ds = appData.datasets[bookId];
        document.getElementById('browserModalTitle').textContent = `📚 مستعرض أحاديث ${ds.meta.title}`;
        const body = document.getElementById('browserModalBody');
        body.innerHTML = `
            <div class="hadith-path portal-hadith-grid">
                ${ds.hadiths.map(h => {
                    const unlocked = isHadithUnlocked(bookId, h.id);
                    const rec = getHadithRecord(bookId, h.id);
                    return `
                        <article class="hadith-node ${rec.quizCompleted ? 'done' : ''} ${!unlocked ? 'locked' : ''}" data-bhid="${h.id}">
                            <div class="node-num-badge">${unlocked ? toAr(h.id) : '🔒'}</div>
                            <div class="node-info">
                                <div class="node-header">${h.header}</div>
                                <div class="node-title">${h.title}</div>
                            </div>
                            <span class="stars-row">${'★'.repeat(rec.stars)}${'☆'.repeat(3 - rec.stars)}</span>
                        </article>
                    `;
                }).join('')}
            </div>
        `;
        body.querySelectorAll('[data-bhid]').forEach(el => {
            el.onclick = () => {
                const hid = Number(el.dataset.bhid);
                if (!isHadithUnlocked(bookId, hid)) { showToast('أتمم الحديث السابق أو فعّل وضع المعلم من ركن الأهل 🛡️'); return; }
                document.getElementById('browserModal').hidden = true;
                window.SunnahStation.open(bookId, ds.hadiths.find(x => x.id === hid), getCtxApp());
            };
        });
        document.getElementById('browserModal').hidden = false;
    }

    function openLibraryModal() {
        const body = document.getElementById('libraryModalBody');
        body.innerHTML = appData.books.map((b, idx) => {
            const unlocked = b.isAvailable && isBookUnlocked(b.id);
            const active = b.id === progress.activeBookId && unlocked;
            const done = b.isAvailable ? progress.books[b.id].completed.length : 0;
            const pct = Math.round((done / Math.max(1, b.hadithCount)) * 100);
            return `
                <div class="toy-card" style="display:flex;align-items:center;gap:12px;border-color:${active ? 'var(--gold-main)' : b.accent};">
                    <div style="position:relative;width:78px;height:78px;border-radius:18px;overflow:hidden;flex-shrink:0;border:2px solid ${b.accent};">
                        <img src="${b.cover}" alt="${b.title}" style="width:100%;height:100%;object-fit:cover;${unlocked ? '' : 'filter:grayscale(35%) brightness(.78);'}">
                        ${!unlocked ? `<div style="position:absolute;inset:0;background:rgba(0,0,0,.35);display:flex;align-items:center;justify-content:center;font-size:1.3rem;">🔒</div>` : ''}
                    </div>
                    <div style="flex:1;min-width:0;">
                        <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;margin-bottom:2px;">
                            <span style="background:${b.accent};color:#fff;padding:1px 8px;border-radius:999px;font-size:.7rem;font-weight:900;">الكتاب ${toAr(idx + 1)}</span>
                            ${active ? `<span style="background:var(--gold-soft);color:var(--gold-deep);border:1px solid var(--gold-main);padding:1px 8px;border-radius:999px;font-size:.7rem;font-weight:900;">نشط حالياً</span>` : ''}
                        </div>
                        <strong style="color:var(--story-navy);font-size:1rem;">${b.title}</strong>
                        <div style="font-size:.78rem;color:var(--story-muted);">${b.author} • ${b.subtitle}</div>
                        ${unlocked ? `
                            <div style="display:flex;align-items:center;gap:8px;margin-top:6px;">
                                <div class="dash-bar-track" style="flex:1;"><div class="dash-bar-fill" style="width:${pct}%;background:${b.accent};"></div></div>
                                <span style="font-size:.74rem;font-weight:900;color:${b.accentDark};">${toAr(done)}/${toAr(b.hadithCount)}</span>
                            </div>
                        ` : `<div style="font-size:.76rem;color:var(--gold-deep);font-weight:800;margin-top:5px;">🔒 ${bookUnlockHint(b.id)}</div>`}
                    </div>
                    ${unlocked ? `<button type="button" class="candy-btn sm" data-libopen="${b.id}">${active ? 'متابعة' : 'فتح'}</button>` : ''}
                </div>
            `;
        }).join('');
        body.querySelectorAll('[data-libopen]').forEach(b => {
            b.onclick = () => {
                progress.activeBookId = b.dataset.libopen;
                selectedWorldId = 1;
                saveProgress();
                document.getElementById('libraryModal').hidden = true;
                switchTab('study');
            };
        });
        document.getElementById('libraryModal').hidden = false;
    }

    function svgRing(pct, size, stroke, color, label) {
        const r = (size - stroke) / 2;
        const circ = 2 * Math.PI * r;
        const offset = circ - (Math.max(0, Math.min(100, pct)) / 100) * circ;
        return `
            <div class="dash-ring-wrap" style="width:${size}px;height:${size}px;">
                <svg class="dash-ring-svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">
                    <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="var(--subtle-border)" stroke-width="${stroke}" />
                    <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${color}" stroke-width="${stroke}"
                            stroke-linecap="round" stroke-dasharray="${circ}" stroke-dashoffset="${offset}"
                            transform="rotate(-90 ${size / 2} ${size / 2})" />
                </svg>
                <div class="dash-ring-label">${label}</div>
            </div>
        `;
    }

    function openDashboardModal() {
        dashBookId = isBookUnlocked(progress.activeBookId) ? progress.activeBookId : 'mojam_sighar';
        dashStatusFilter = 'all';
        dashWorldFilter = 0;
        renderDashboardContent();
        document.getElementById('dashboardModal').hidden = false;
    }

    function renderDashboardContent() {
        const ds = appData.datasets[dashBookId];
        const chapters = appData.chapters[dashBookId] || appData.chapters.mojam_sighar;
        const hadiths = ds.hadiths || [];
        const records = hadiths.map(h => ({ h, rec: getHadithRecord(dashBookId, h.id) }));

        const masteredCount = records.filter(x => x.rec.quizCompleted).length;
        const totalCount = hadiths.length;
        const overallPct = Math.round((masteredCount / Math.max(1, totalCount)) * 100);
        const totalStars = records.reduce((acc, x) => acc + x.rec.stars, 0);
        const avgPct = Math.round(records.reduce((acc, x) => acc + x.rec.pct, 0) / Math.max(1, totalCount));
        const ageText = progress.studentAge ? ` • ${toAr(progress.studentAge)} سنوات` : '';
        const medals = computeMedals();

        const filtered = records.filter(({ h, rec }) => {
            if (dashWorldFilter > 0 && h.stage !== dashWorldFilter) return false;
            if (dashStatusFilter === 'mastered') return rec.quizCompleted;
            if (dashStatusFilter === 'in_progress') return !rec.quizCompleted && rec.stepsDone > 0;
            if (dashStatusFilter === 'not_started') return rec.stepsDone === 0;
            return true;
        });

        const body = document.getElementById('dashboardModalBody');
        body.innerHTML = `
            <div style="display:flex;gap:8px;justify-content:center;flex-wrap:wrap;margin-bottom:12px;">
                <button type="button" class="candy-btn sm ${dashBookId === 'mojam_sighar' ? '' : 'candy-soft'}" data-dbook="mojam_sighar">📘 معجم الصغار</button>
                <button type="button" class="candy-btn sm ${dashBookId === 'nawawi_40' ? 'candy-coral' : 'candy-soft'}" data-dbook="nawawi_40">${isBookUnlocked('nawawi_40') ? '📕' : '🔒'} الأربعون النووية</button>
            </div>

            <div class="dash-hero">
                ${svgRing(overallPct, 114, 11, '#FFB000', `<strong style="font-size:1.35rem;color:#fff;">${toAr(overallPct)}٪</strong><span style="font-size:.68rem;color:#FFE47A;font-weight:800;">محفوظة</span>`)}
                <div style="flex:1;min-width:0;">
                    <div style="display:flex;align-items:center;gap:8px;">
                        <img src="${assetUrl(progress.avatar === 'girl' ? 'img/girl_guide.png' : 'img/boy_guide.png')}" alt="" style="width:42px;height:42px;border-radius:50%;background:#fff;border:2px solid var(--gold-light);">
                        <div>
                            <div style="font-size:1.05rem;font-weight:900;color:#fff;">${progress.studentName.trim() || 'بطل السنة'}${ageText}</div>
                            <div style="font-size:.78rem;font-weight:800;color:#FFE47A;">🏅 ${getRank()} • ${toAr(masteredCount)} / ${toAr(totalCount)} حديث</div>
                        </div>
                    </div>
                    <div class="dash-4stats">
                        <div class="dash-mini-stat"><strong>⭐ ${toAr(totalStars)}</strong><small>النجوم</small></div>
                        <div class="dash-mini-stat"><strong>🔥 ${toAr(progress.streakDays || 1)}</strong><small>السلسلة</small></div>
                        <div class="dash-mini-stat"><strong>🎯 ${toAr(avgPct)}٪</strong><small>متوسط الإتقان</small></div>
                        <div class="dash-mini-stat"><strong>🏆 ${toAr(progress.points)}</strong><small>النقاط</small></div>
                    </div>
                </div>
            </div>

            <div class="medals-grid compact" style="margin-bottom:14px;">
                ${medals.map(m => `
                    <div class="medal-card ${m.earned ? 'earned' : 'locked'}" style="--m-col:${m.color};">
                        <div class="medal-icon">${m.icon}</div>
                        <div class="medal-title">${m.title}</div>
                    </div>
                `).join('')}
            </div>

            <div class="toy-card" style="padding:12px 14px;">
                <div style="font-size:.86rem;font-weight:900;color:var(--story-navy);margin-bottom:8px;">🗺️ التقدّم في العوالم الأربعة</div>
                <div style="display:grid;grid-template-columns:repeat(2,1fr);gap:10px;">
                    ${chapters.map(ch => {
                        const list = hadiths.filter(h => h.stage === ch.id);
                        const d = list.filter(h => getHadithRecord(dashBookId, h.id).quizCompleted).length;
                        const p = Math.round((d / Math.max(1, list.length)) * 100);
                        return `
                            <div class="dash-world-tile" data-dworld="${ch.id}">
                                <div style="display:flex;justify-content:space-between;font-size:.78rem;font-weight:900;margin-bottom:4px;">
                                    <span style="color:var(--story-navy);">${ch.name}</span>
                                    <span style="color:${ch.dark};">${toAr(d)}/${toAr(list.length)}</span>
                                </div>
                                <div class="dash-bar-track"><div class="dash-bar-fill" style="width:${p}%;background:${ch.main};"></div></div>
                            </div>
                        `;
                    }).join('')}
                </div>
            </div>

            <div class="filter-bar" style="margin-bottom:8px;">
                <button type="button" class="filter-pill ${dashStatusFilter === 'all' ? 'active' : ''}" data-dsf="all">الكل (${toAr(totalCount)})</button>
                <button type="button" class="filter-pill ${dashStatusFilter === 'mastered' ? 'active' : ''}" data-dsf="mastered">محفوظة (${toAr(masteredCount)})</button>
                <button type="button" class="filter-pill ${dashStatusFilter === 'in_progress' ? 'active' : ''}" data-dsf="in_progress">قيد الحفظ</button>
                <button type="button" class="filter-pill ${dashStatusFilter === 'not_started' ? 'active' : ''}" data-dsf="not_started">لم تبدأ</button>
            </div>
            <div class="filter-bar" style="margin-bottom:12px;">
                <button type="button" class="filter-pill ${dashWorldFilter === 0 ? 'active' : ''}" data-dworld="0">كل العوالم</button>
                ${chapters.map(ch => `<button type="button" class="filter-pill ${dashWorldFilter === ch.id ? 'active' : ''}" data-dworld="${ch.id}">${ch.name}</button>`).join('')}
            </div>

            <div style="display:flex;flex-direction:column;gap:9px;margin-bottom:14px;">
                ${filtered.length ? filtered.map(({ h, rec }) => {
                    const ch = getChapter(dashBookId, h.stage);
                    const unlocked = isHadithUnlocked(dashBookId, h.id);
                    const ringCol = rec.quizCompleted ? '#1CC85C' : (rec.stepsDone > 0 ? '#FFB000' : ch.main);
                    return `
                        <div class="dash-hadith-card ${unlocked ? '' : 'locked'}" data-djump="${h.id}">
                            ${svgRing(rec.pct, 52, 5, ringCol, `<strong style="font-size:.72rem;color:var(--story-navy);">${toAr(rec.pct)}٪</strong>`)}
                            <div style="flex:1;min-width:0;">
                                <div style="font-size:.73rem;font-weight:800;color:${ch.dark};">${h.header} • ${ch.name}</div>
                                <div style="font-size:.92rem;font-weight:900;color:var(--story-navy);margin:1px 0 5px;">${h.title}</div>
                                <div class="dash-mini-steps">
                                    <span class="dash-step-chip ${rec.listened ? 'on' : ''}">🎧 استمع</span>
                                    <span class="dash-step-chip ${rec.learned ? 'on' : ''}">💡 افهم</span>
                                    <span class="dash-step-chip ${rec.memorized ? 'on' : ''}">🎙️ سمّع</span>
                                    <span class="dash-step-chip ${rec.quizCompleted ? 'on' : ''}">⭐ العب</span>
                                </div>
                            </div>
                            <span style="font-size:1rem;color:${ch.main};">${unlocked ? '◀' : '🔒'}</span>
                        </div>
                    `;
                }).join('') : `<div class="toy-card" style="text-align:center;color:var(--story-muted);">لا توجد أحاديث ضمن هذا التصنيف حالياً.</div>`}
            </div>

            <button type="button" class="candy-btn candy-gold full" id="btnDashCert">🏅 عرض وتحميل شهادات البطل</button>
        `;

        body.querySelectorAll('[data-dbook]').forEach(btn => {
            btn.onclick = () => {
                const bid = btn.dataset.dbook;
                if (!isBookUnlocked(bid)) { showToast(bookUnlockHint(bid)); return; }
                dashBookId = bid;
                dashWorldFilter = 0;
                renderDashboardContent();
            };
        });
        body.querySelectorAll('[data-dsf]').forEach(btn => {
            btn.onclick = () => { dashStatusFilter = btn.dataset.dsf; renderDashboardContent(); };
        });
        body.querySelectorAll('[data-dworld]').forEach(btn => {
            btn.onclick = () => { dashWorldFilter = Number(btn.dataset.dworld); renderDashboardContent(); };
        });
        body.querySelectorAll('[data-djump]').forEach(card => {
            card.onclick = () => {
                const hid = Number(card.dataset.djump);
                if (!isHadithUnlocked(dashBookId, hid)) { showToast('أتمم الحديث السابق أو فعّل وضع المعلم من ركن الأهل 🛡️'); return; }
                const h = ds.hadiths.find(x => x.id === hid);
                document.getElementById('dashboardModal').hidden = true;
                window.SunnahStation.open(dashBookId, h, getCtxApp());
            };
        });
        document.getElementById('btnDashCert').onclick = () => {
            document.getElementById('dashboardModal').hidden = true;
            openCertModal(dashBookId);
        };
    }

    function openPoster(title, url) {
        document.getElementById('posterModalTitle').textContent = title;
        document.getElementById('posterModalImg').src = url;
        document.getElementById('posterModal').hidden = false;
    }

    let certBookId = 'mojam_sighar';
    function openCertModal(bid) {
        certBookId = bid || progress.activeBookId || 'mojam_sighar';
        document.getElementById('certModal').hidden = false;
        drawCertificate();
    }

    function drawCertificate() {
        const canvas = document.getElementById('certCanvas');
        const ctx = canvas.getContext('2d');
        const isMojam = certBookId === 'mojam_sighar';
        document.getElementById('certBookMojam').className = 'candy-btn sm ' + (isMojam ? '' : 'candy-soft');
        document.getElementById('certBookNawawi').className = 'candy-btn sm ' + (!isMojam ? '' : 'candy-soft');

        const img = new Image();
        img.crossOrigin = 'anonymous';
        img.onload = () => {
            canvas.width = img.width;
            canvas.height = img.height;
            ctx.drawImage(img, 0, 0);
            const name = progress.studentName.trim() || 'البطل الصغير';
            const today = new Date().toLocaleDateString('ar-EG', { year: 'numeric', month: 'long', day: 'numeric' });
            ctx.textAlign = 'center';
            ctx.fillStyle = '#172542';
            ctx.font = `bold ${Math.round(canvas.width * 0.042)}px CairoCustom, Cairo, sans-serif`;
            ctx.fillText(name, canvas.width * 0.5, isMojam ? canvas.height * 0.315 : canvas.height * 0.455);
            ctx.font = `bold ${Math.round(canvas.width * 0.022)}px CairoCustom, Cairo, sans-serif`;
            ctx.fillStyle = '#334E68';
            ctx.fillText(today, isMojam ? canvas.width * 0.28 : canvas.width * 0.5, isMojam ? canvas.height * 0.915 : canvas.height * 0.86);
        };
        img.src = isMojam ? 'asset.php?f=certificate_mojam.jpg' : 'asset.php?f=certificate_template.png';
    }

    function notifyEmbedHeight() {
        if (!document.body.classList.contains('is-embed')) return;
        try {
            window.parent.postMessage({ type: 'SUNNAH_KIDS_HEIGHT', height: document.documentElement.scrollHeight }, '*');
        } catch {}
    }

    async function init() {
        document.querySelectorAll('[data-close]').forEach(b => {
            b.onclick = () => { document.getElementById(b.dataset.close).hidden = true; };
        });
        document.querySelectorAll('.dock-tab, .dnav-pill').forEach(b => {
            b.onclick = () => switchTab(b.dataset.tab);
        });
        document.querySelectorAll('[data-ftab]').forEach(b => {
            b.onclick = () => switchTab(b.dataset.ftab);
        });
        const brandHome = document.getElementById('btnBrandHome');
        if (brandHome) brandHome.onclick = () => switchTab('study');

        const toggleTheme = () => { progress.darkMode = !progress.darkMode; saveProgress(); };
        document.getElementById('btnTheme').onclick = toggleTheme;
        document.getElementById('btnStationTheme').onclick = toggleTheme;

        const parentsBtn = document.getElementById('btnParentsCorner');
        if (parentsBtn) parentsBtn.onclick = () => openParentsModal(true);
        const footerParentsBtn = document.getElementById('btnFooterParents');
        if (footerParentsBtn) footerParentsBtn.onclick = () => openParentsModal(true);
        const unlockStBtn = document.getElementById('btnUnlockScreenTime');
        if (unlockStBtn) unlockStBtn.onclick = () => openParentsModal(true);

        document.getElementById('btnDashboard').onclick = openDashboardModal;
        const certTop = document.getElementById('btnCertTop');
        if (certTop) certTop.onclick = () => openCertModal(progress.activeBookId);
        document.getElementById('btnBackToMap').onclick = () => { window.SunnahStation.close(true); switchTab(currentTab); };
        document.getElementById('btnOpenHadithBrowser').onclick = () => {
            const st = window.SunnahStation.getState();
            openHadithBrowserModal(st ? st.bookId : progress.activeBookId);
        };

        // Profile modal
        document.getElementById('btnProfile').onclick = () => {
            document.getElementById('inputStudentName').value = progress.studentName || '';
            const ageInp = document.getElementById('inputStudentAge');
            if (ageInp) ageInp.value = progress.studentAge ? String(progress.studentAge) : '';
            document.querySelectorAll('.avatar-choice').forEach(b => b.classList.toggle('active', b.dataset.avatar === progress.avatar));
            document.getElementById('profileStats').innerHTML = `
                <div class="stat-tile"><strong>${toAr(progress.books.mojam_sighar.completed.length)}/٢٨</strong><small>معجم الصغار</small></div>
                <div class="stat-tile"><strong>${toAr(progress.books.nawawi_40.completed.length)}/٤٢</strong><small>الأربعون</small></div>
                <div class="stat-tile"><strong>${toAr(progress.points)}</strong><small>النقاط</small></div>
            `;
            document.getElementById('profileModal').hidden = false;
        };
        document.querySelectorAll('.avatar-choice').forEach(b => {
            b.onclick = () => {
                progress.avatar = b.dataset.avatar;
                document.querySelectorAll('.avatar-choice').forEach(x => x.classList.toggle('active', x === b));
            };
        });
        document.getElementById('saveProfileBtn').onclick = () => {
            progress.studentName = document.getElementById('inputStudentName').value.trim();
            const ageInp = document.getElementById('inputStudentAge');
            if (ageInp) progress.studentAge = normalizeAge(ageInp.value);
            saveProgress();
            document.getElementById('profileModal').hidden = true;
            if (window.SunnahSFX) window.SunnahSFX.sparkle();
            showToast('تم حفظ بطاقة البطل 🌟');
            if (!window.SunnahStation.getState()) switchTab(currentTab);
        };
        document.getElementById('openCertBtn').onclick = () => {
            document.getElementById('profileModal').hidden = true;
            openCertModal(progress.activeBookId);
        };
        const replayObBtn = document.getElementById('btnReplayOnboarding');
        if (replayObBtn) {
            replayObBtn.onclick = () => {
                document.getElementById('profileModal').hidden = true;
                if (window.SunnahOnboarding) window.SunnahOnboarding.open(getCtxApp());
            };
        }

        // Certificate controls
        document.getElementById('certBookMojam').onclick = () => { certBookId = 'mojam_sighar'; drawCertificate(); };
        document.getElementById('certBookNawawi').onclick = () => { certBookId = 'nawawi_40'; drawCertificate(); };
        document.getElementById('downloadCertBtn').onclick = () => {
            const a = document.createElement('a');
            a.download = `sunnah-certificate-${certBookId}.png`;
            a.href = document.getElementById('certCanvas').toDataURL('image/png');
            a.click();
            showToast('تم تحميل الشهادة بنجاح 🏅');
        };
        document.getElementById('printCertBtn').onclick = () => window.print();

        try {
            const res = await fetch('api.php?action=bootstrap');
            if (!res.ok) throw new Error('HTTP ' + res.status);
            appData = await res.json();
            document.getElementById('loadingBox').hidden = true;

            const initBook = document.body.dataset.initialBook;
            if (initBook && isBookUnlocked(initBook)) progress.activeBookId = initBook;

            const initHid = Number(document.body.dataset.initialHadith || 0);
            updateTopBar();
            switchTab(currentTab);
            startScreenTimeTicker();

            if (initHid > 0) {
                const ds = appData.datasets[progress.activeBookId];
                const h = ds && ds.hadiths.find(x => x.id === initHid);
                if (h) window.SunnahStation.open(progress.activeBookId, h, getCtxApp());
            } else if (!progress.onboardingDone && !document.body.classList.contains('is-embed') && window.SunnahOnboarding) {
                window.SunnahOnboarding.open(getCtxApp());
            }
            new ResizeObserver(notifyEmbedHeight).observe(document.body);
        } catch {
            document.getElementById('loadingBox').innerHTML = `<p>تعذر تحميل البيانات. تأكد من تشغيل المجلد على خادم PHP.</p>`;
        }
    }

    init();
})();
