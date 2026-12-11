/**
 * Exact 1:1 Mirror of Android SunnahQuizArenaScreen.kt + MillionaireGameStage.kt
 * - "من سيربح مليون حسنة؟" Hero Scoreboard Banner (scored strictly in Points)
 * - "سؤال اليوم الذهبي (+١٬٠٠٠ نقطة)" Daily Sunnah Question
 * - Sequential 5-Book Cover Selector + Locked Preview OR 2-Column Playable Levels Grid (Intro + All Hadiths)
 * - Authentic MillionaireGameStage with 15-tier ladder dialog, Safe Havens, 500ms suspense lock-in,
 *   Walk-Away confirm dialog, and 4 classic lifelines (50:50, Audience Poll bars, 30s Phone-a-Friend, Switch Question)
 */
window.SunnahMillionaire = (function () {
    const CLASSIC_LADDER = [
        100, 200, 300, 500, 1000,
        2000, 4000, 8000, 16000, 32000,
        64000, 125000, 250000, 500000, 1000000
    ];
    const LETTERS = ['أ', 'ب', 'ج', 'د', 'هـ'];
    const OPT_COLORS = ['#FF476F', '#00BFA5', '#0099FF', '#8B5CF6', '#FF9800'];

    let selectedBookId = 'mojam_sighar';
    let session = null;
    let phoneTimer = null;

    function formatPts(points, toAr) {
        const s = Math.max(0, Math.floor(points || 0)).toString();
        let out = '';
        for (let i = 0; i < s.length; i++) {
            out += s[i];
            const rem = s.length - 1 - i;
            if (rem > 0 && rem % 3 === 0) out += '٬';
        }
        return toAr(out);
    }

    function getPointsRank(pts) {
        if (pts >= 1000000) return 'مليونير النقاط 🏆';
        if (pts >= 250000) return 'نجم المليون';
        if (pts >= 32000) return 'فارس المسابقات';
        if (pts >= 5000) return 'نجم المعرفة';
        if (pts >= 1000) return 'طالب الحديث';
        return 'متسابق جديد';
    }

    function todayKey() {
        const d = new Date();
        return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
    }

    function dayOfYear() {
        const now = new Date();
        const start = new Date(now.getFullYear(), 0, 0);
        return Math.floor((now - start) / 86400000);
    }

    function buildLadder(cfg) {
        if (cfg.isDailyQuestion) return [1000];
        const count = Math.max(1, cfg.questions.length);
        if (count === 15) return CLASSIC_LADDER.slice();
        if (count >= 15) return CLASSIC_LADDER.slice(0, count);
        const presets = {
            1: [1000],
            2: [500, 2000],
            3: [500, 1000, 5000],
            4: [300, 1000, 4000, 16000],
            5: [200, 500, 1000, 4000, 16000],
            6: [200, 500, 1000, 4000, 16000, 64000]
        };
        if (presets[count]) return presets[count];
        return Array.from({ length: count }, (_, i) => {
            const idx = Math.floor((i / Math.max(1, count - 1)) * (CLASSIC_LADDER.length - 1));
            return CLASSIC_LADDER[idx];
        });
    }

    function safeHavensFor(size) {
        if (size >= 15) return new Set([4, 9]);
        if (size >= 10) return new Set([4]);
        if (size >= 5) return new Set([2]);
        return new Set();
    }

    function shuffleCopy(arr) {
        const a = arr.slice();
        for (let i = a.length - 1; i > 0; i--) {
            const j = Math.floor(Math.random() * (i + 1));
            [a[i], a[j]] = [a[j], a[i]];
        }
        return a;
    }

    function stopPhoneTimer() {
        if (phoneTimer) { clearInterval(phoneTimer); phoneTimer = null; }
    }

    function startSession(cfg) {
        stopPhoneTimer();
        const ladder = buildLadder(cfg);
        session = {
            ...cfg,
            origQuestions: cfg.questions.slice(),
            origReserves: (cfg.reserveQuestions || []).slice(),
            questions: cfg.questions.slice(),
            reserves: (cfg.reserveQuestions || []).slice(),
            ladder,
            safeHavens: safeHavensFor(ladder.length),
            idx: 0,
            earnedPoints: 0,
            safePoints: 0,
            correctCount: 0,
            pendingOption: null,
            suspensing: false,
            revealedOption: null,
            outcome: 'PLAYING', // PLAYING | WON_ALL | WALKED_AWAY | WRONG_ANSWER
            rewarded: false,
            justHitSafe: false,
            usedFifty: false,
            usedAudience: false,
            usedPhone: false,
            usedSwitch: false,
            eliminated: new Set(),
            audiencePoll: null,
            phoneMessage: null,
            phoneSeconds: 30,
            showLadder: false,
            showWalkConfirm: false
        };
    }

    function render(container, ctxApp) {
        if (session) {
            renderStage(container, ctxApp);
        } else {
            renderLobby(container, ctxApp);
        }
        ctxApp.notifyEmbedHeight();
    }

    /* ==================== ARENA LOBBY (SunnahQuizArenaScreen.kt) ==================== */
    function renderLobby(container, ctxApp) {
        const { data, progress, isBookUnlocked, bookUnlockHint, toAr } = ctxApp;
        const books = data.books || [];
        const mojamDs = data.datasets.mojam_sighar || { hadiths: [] };
        const nawawiDs = data.datasets.nawawi_40 || { hadiths: [] };
        const introQs = data.mojamIntroQuiz || [];

        const allMojamQs = [...introQs, ...mojamDs.hadiths.flatMap(h => h.exercises || [])];
        const allNawawiQs = nawawiDs.hadiths.flatMap(h => h.exercises || []);
        const dailyPool = allMojamQs.length ? allMojamQs : allNawawiQs;
        const dailyQ = dailyPool.length ? dailyPool[dayOfYear() % dailyPool.length] : null;
        const dailyDone = progress.dailyQuestionDate === todayKey();

        const currentBook = books.find(b => b.id === selectedBookId) || books[0];
        const isCurrentUnlocked = currentBook && currentBook.isAvailable && isBookUnlocked(currentBook.id);
        const playableBook = isCurrentUnlocked ? currentBook : books[0];
        const playablePool = playableBook.id === 'nawawi_40' ? allNawawiQs : allMojamQs;
        const completedLevels = progress.completedQuizLevels || [];

        container.innerHTML = `
            <!-- 1. Vibrant "من سيربح مليون حسنة؟" Hero Scoreboard Banner -->
            <div class="arena-hero-banner">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:12px;margin-bottom:10px;">
                    <div style="flex:1;min-width:0;">
                        <h2 style="margin:0;color:#fff;font-size:1.22rem;font-weight:900;">من سيربح مليون حسنة؟</h2>
                        <div style="font-size:.82rem;font-weight:800;color:#FFE47A;margin-top:2px;">١٥ سؤالاً • ٤ وسائل مساعدة • ${getPointsRank(progress.points)}</div>
                    </div>
                    <div class="arena-points-pill">
                        <div style="font-size:1.05rem;font-weight:900;color:#FFE47A;line-height:1.1;">${formatPts(progress.points, toAr)}</div>
                        <div style="font-size:.7rem;font-weight:800;color:#fff;">نقطة</div>
                    </div>
                </div>

                <div class="arena-lifelines-preview">
                    <span>٥٠ : ٥٠</span>
                    <span>رأي الجمهور</span>
                    <span>اتصال بصديق</span>
                    <span>تغيير السؤال</span>
                </div>

                <button type="button" class="candy-btn candy-gold full" id="btnStartMillionShow">
                    ⚡ ابدأ مسابقة المليون نقطة (${playableBook.title})
                </button>
            </div>

            <!-- 2. Daily Sunnah Question Card -->
            ${dailyQ ? `
                <div class="toy-card" style="background:${dailyDone ? 'var(--emerald-soft)' : 'var(--gold-soft)'};border-color:${dailyDone ? 'var(--emerald-main)' : 'var(--gold-main)'};">
                    <div style="display:flex;align-items:center;gap:12px;">
                        <div style="width:46px;height:46px;border-radius:16px;background:${dailyDone ? 'var(--emerald-main)' : 'var(--gold-main)'};color:#fff;display:flex;align-items:center;justify-content:center;font-size:1.4rem;flex-shrink:0;">
                            ${dailyDone ? '✅' : '✨'}
                        </div>
                        <div style="flex:1;min-width:0;">
                            <div style="font-weight:900;font-size:.92rem;color:var(--story-navy);">${dailyDone ? 'أحسنت! أتممت سؤال اليوم' : 'سؤال اليوم الذهبي (+١٬٠٠٠ نقطة)'}</div>
                            <div style="font-size:.8rem;color:var(--story-muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${dailyQ.q}</div>
                        </div>
                        <button type="button" class="candy-btn sm ${dailyDone ? 'candy-emerald' : 'candy-coral'}" id="btnPlayDailyQ">
                            ${dailyDone ? 'أعده' : 'أجب'}
                        </button>
                    </div>
                </div>
            ` : ''}

            <!-- 3. Sequential Book Selector Strip -->
            <div class="row-head">
                <h2>مستويات كتب السنة (تُفتح تباعاً)</h2>
            </div>
            <div class="books-row">
                ${books.map((b, idx) => {
                    const unlocked = b.isAvailable && isBookUnlocked(b.id);
                    const sel = b.id === selectedBookId;
                    return `
                        <button type="button" class="book-chip ${sel ? 'active' : ''} ${!unlocked ? 'locked' : ''}"
                                data-abook="${b.id}" style="--b-accent:${b.accent};--b-dark:${b.accentDark};">
                            <img src="${b.cover}" alt="${b.title}" class="book-chip-cover" loading="lazy">
                            <div style="min-width:0;flex:1;">
                                <div class="book-chip-sub">كتاب ${toAr(idx + 1)}</div>
                                <div class="book-chip-title">${b.title}</div>
                            </div>
                        </button>
                    `;
                }).join('')}
            </div>

            <!-- 4. Locked Book Preview OR 2-Column Playable Levels Grid -->
            ${!isCurrentUnlocked ? `
                <div class="toy-card" style="text-align:center;padding:24px 16px;border-color:${currentBook.accent};">
                    <div style="position:relative;width:112px;height:112px;margin:0 auto 10px;border-radius:24px;overflow:hidden;border:3px solid ${currentBook.accent};">
                        <img src="${currentBook.cover}" alt="${currentBook.title}" style="width:100%;height:100%;object-fit:cover;opacity:.65;">
                        <div style="position:absolute;inset:0;background:rgba(0,0,0,.3);display:flex;align-items:center;justify-content:center;font-size:1.7rem;">🔒</div>
                    </div>
                    <h3 style="margin:4px 0;color:var(--story-navy);font-size:1.15rem;">${currentBook.title}</h3>
                    <div style="font-size:.86rem;font-weight:800;color:${currentBook.accentDark};margin-bottom:10px;">${currentBook.author}</div>
                    <div class="lock-banner" style="justify-content:center;">🔒 ${bookUnlockHint(currentBook.id)}</div>
                </div>
            ` : (() => {
                const isMojam = currentBook.id === 'mojam_sighar';
                const ds = isMojam ? mojamDs : nawawiDs;
                const bp = progress.books[currentBook.id] || { completed: [] };
                const introDone = completedLevels.includes('mojam:0');
                return `
                    ${isMojam && introQs.length ? `
                        <button type="button" class="quiz-level-tile full-row ${introDone ? 'done' : ''}" id="btnArenaIntro" style="--lvl-accent:var(--violet-main);">
                            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
                                <span class="lvl-badge">المستوى ٠</span>
                                <span>${introDone ? '✅' : '▶'}</span>
                            </div>
                            <div style="font-weight:900;color:var(--story-navy);font-size:.94rem;">المقدمة — تعرّف على معجم الصغار</div>
                            <div style="font-size:.76rem;color:var(--story-muted);font-weight:700;margin-top:3px;">${toAr(introQs.length)} مراحل</div>
                        </button>
                    ` : ''}

                    <div class="quiz-levels-grid">
                        ${ds.hadiths.map(h => {
                            const lKey = `${currentBook.id}:${h.id}`;
                            const done = completedLevels.includes(lKey) || bp.completed.includes(h.id);
                            return `
                                <button type="button" class="quiz-level-tile ${done ? 'done' : ''}" data-alvl="${h.id}" style="--lvl-accent:${currentBook.accent};">
                                    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
                                        <span class="lvl-badge">${h.number_ar || ('حديث ' + toAr(h.id))}</span>
                                        <span>${done ? '✅' : '▶'}</span>
                                    </div>
                                    <div class="lvl-title">${h.title}</div>
                                    <div style="font-size:.74rem;color:var(--story-muted);font-weight:700;margin-top:4px;">${toAr((h.exercises || []).length)} مراحل</div>
                                </button>
                            `;
                        }).join('')}
                    </div>
                `;
            })()}
        `;

        document.getElementById('btnStartMillionShow').onclick = () => {
            const shuf = shuffleCopy(playablePool);
            const main15 = shuf.slice(0, 15);
            if (!main15.length) return;
            startSession({
                levelKey: `mega_${playableBook.id}`,
                title: 'من سيربح مليون حسنة؟',
                subtitle: `١٥ سؤالاً من ${playableBook.title} إلى ١٬٠٠٠٬٠٠٠ نقطة`,
                questions: main15,
                reserveQuestions: shuf.slice(15, 20),
                hintText: `تذكّر معاني أحاديث ${playableBook.title} وثق بإجابتك!`,
                isDailyQuestion: false,
                isMillionShow: true
            });
            render(container, ctxApp);
        };

        const dailyBtn = document.getElementById('btnPlayDailyQ');
        if (dailyBtn && dailyQ) {
            dailyBtn.onclick = () => {
                startSession({
                    levelKey: null,
                    title: 'سؤال اليوم الذهبي',
                    subtitle: 'أجب واربح +١٬٠٠٠ نقطة فورية',
                    questions: [dailyQ],
                    reserveQuestions: shuffleCopy(allMojamQs.filter(q => q !== dailyQ)).slice(0, 2),
                    hintText: 'هذا السؤال من كنوز معجم الصغار!',
                    isDailyQuestion: true,
                    isMillionShow: false
                });
                render(container, ctxApp);
            };
        }

        container.querySelectorAll('[data-abook]').forEach(btn => {
            btn.onclick = () => { selectedBookId = btn.dataset.abook; render(container, ctxApp); };
        });

        const introBtn = document.getElementById('btnArenaIntro');
        if (introBtn) {
            introBtn.onclick = () => {
                startSession({
                    levelKey: 'mojam:0',
                    title: 'مقدمة معجم الصغار',
                    subtitle: '٦ أسئلة تعريفية ممتعة عن الكتاب',
                    questions: introQs,
                    reserveQuestions: shuffleCopy(allMojamQs.filter(q => !introQs.includes(q))).slice(0, 3),
                    hintText: 'معجم الصغار يضم ٢٨ حديثاً قصيراً مرتباً على حروف الهجاء للشيخ أحمد الجوهري.',
                    isDailyQuestion: false,
                    isMillionShow: false
                });
                render(container, ctxApp);
            };
        }

        container.querySelectorAll('[data-alvl]').forEach(btn => {
            btn.onclick = () => {
                const hid = Number(btn.dataset.alvl);
                const isMojam = currentBook.id === 'mojam_sighar';
                const ds = isMojam ? mojamDs : nawawiDs;
                const pool = isMojam ? allMojamQs : allNawawiQs;
                const h = ds.hadiths.find(x => x.id === hid);
                if (!h || !(h.exercises && h.exercises.length)) return;
                startSession({
                    levelKey: `${currentBook.id}:${h.id}`,
                    title: `${h.number_ar || ('حديث ' + toAr(h.id))}: ${h.title}`,
                    subtitle: currentBook.title,
                    questions: h.exercises,
                    reserveQuestions: shuffleCopy(pool.filter(q => !h.exercises.includes(q))).slice(0, 3),
                    hintText: h.meaning || 'تذكّر نص الحديث ومعناه الجميل!',
                    isDailyQuestion: false,
                    isMillionShow: false
                });
                render(container, ctxApp);
            };
        });
    }

    /* ==================== MILLIONAIRE GAME STAGE (MillionaireGameStage.kt) ==================== */
    function renderStage(container, ctxApp) {
        const { toAr, progress } = ctxApp;
        const s = session;
        const total = Math.max(1, s.questions.length);
        const curQ = s.questions[s.idx];
        const curTierPts = s.ladder[s.idx] || s.ladder[s.ladder.length - 1];
        const isSafe = s.safeHavens.has(s.idx);
        const friendImg = ctxApp.assetUrl(progress.avatar === 'girl' ? 'img/girl_guide.png' : 'img/boy_guide.png');

        // Reward once when reaching outcome
        if (s.outcome !== 'PLAYING' && !s.rewarded) {
            s.rewarded = true;
            stopPhoneTimer();
            const finalPts = s.outcome === 'WRONG_ANSWER' ? s.safePoints : s.earnedPoints;
            const completedFull = s.outcome === 'WON_ALL';
            if (finalPts > 0) ctxApp.addPoints(finalPts);
            if (completedFull && s.levelKey) {
                if (!progress.completedQuizLevels) progress.completedQuizLevels = [];
                if (!progress.completedQuizLevels.includes(s.levelKey)) {
                    progress.completedQuizLevels.push(s.levelKey);
                }
            }
            if (s.isDailyQuestion && completedFull) {
                progress.dailyQuestionDate = todayKey();
            }
            ctxApp.saveProgress();
            if (s.outcome === 'WON_ALL' && window.SunnahSFX) window.SunnahSFX.sparkle();
        }

        const topBarHtml = `
            <div class="m-top-bar">
                <button type="button" class="m-pill-btn" id="mExitBtn">→ خروج</button>
                <button type="button" class="m-ladder-pill" id="mOpenLadder">
                    📊 ${formatPts(curTierPts, toAr)} نقطة ${isSafe ? '🛡️' : ''}
                </button>
                ${(s.outcome === 'PLAYING' && s.earnedPoints > 0 && s.revealedOption === null && !s.suspensing)
                    ? `<button type="button" class="m-pill-btn coral" id="mWalkAwayBtn">💼 انسحاب</button>`
                    : ''}
            </div>
        `;

        if (s.outcome !== 'PLAYING' || !curQ) {
            const finalPts = s.outcome === 'WRONG_ANSWER' ? s.safePoints : s.earnedPoints;
            const emoji = s.outcome === 'WON_ALL' ? '🏆' : (s.outcome === 'WALKED_AWAY' ? '💼' : '🌟');
            const heading = s.outcome === 'WON_ALL'
                ? 'أحسنت! ربحت الجائزة الكبرى!'
                : (s.outcome === 'WALKED_AWAY' ? 'انسحاب ذكي وموفّق!' : 'محاولة رائعة يا بطل!');
            const sub = s.outcome === 'WRONG_ANSWER' && s.safePoints > 0
                ? `احتفظت برصيد محطة الأمان المضمونة (${formatPts(s.safePoints, toAr)} نقطة)`
                : `أجبت إجابة صحيحة على ${toAr(s.correctCount)} من ${toAr(total)} سؤال`;

            container.innerHTML = `
                ${topBarHtml}
                <div class="toy-card" style="text-align:center;padding:26px 18px;border-color:var(--gold-main);">
                    <div style="font-size:3.2rem;">${emoji}</div>
                    <h2 style="margin:6px 0;color:var(--story-navy);">${heading}</h2>
                    <p style="margin:0 0 12px;color:var(--story-muted);font-weight:700;">${sub}</p>
                    <div style="display:inline-block;background:var(--gold-soft);border:2px solid var(--gold-main);border-radius:20px;padding:10px 22px;margin-bottom:16px;">
                        <div style="font-size:1.5rem;font-weight:900;color:var(--gold-deep);">+${formatPts(finalPts, toAr)} نقطة</div>
                        <div style="font-size:.78rem;color:var(--gold-dark);font-weight:800;">تمت إضافتها إلى رصيدك</div>
                    </div>
                    <div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">
                        <button type="button" class="candy-btn candy-gold" id="mReplayBtn">🔄 جولة جديدة</button>
                        <button type="button" class="candy-btn candy-soft" id="mBackLobbyBtn">⬅️ العودة للساحة</button>
                    </div>
                </div>
            `;
            document.getElementById('mExitBtn').onclick = () => { stopPhoneTimer(); session = null; render(container, ctxApp); };
            document.getElementById('mOpenLadder').onclick = () => { s.showLadder = true; render(container, ctxApp); };
            document.getElementById('mReplayBtn').onclick = () => {
                startSession({
                    levelKey: s.levelKey, title: s.title, subtitle: s.subtitle,
                    questions: s.origQuestions, reserveQuestions: s.origReserves,
                    hintText: s.hintText, isDailyQuestion: s.isDailyQuestion, isMillionShow: s.isMillionShow
                });
                render(container, ctxApp);
            };
            document.getElementById('mBackLobbyBtn').onclick = () => { stopPhoneTimer(); session = null; render(container, ctxApp); };
            return;
        }

        const canLifeline = s.revealedOption === null && !s.suspensing;
        const canSwitch = canLifeline && !s.usedSwitch && s.reserves.length > 0;
        const barColors = [
            'linear-gradient(180deg,#FF6B8B,#FF476F)',
            'linear-gradient(180deg,#2DD4BF,#00BFA5)',
            'linear-gradient(180deg,#38BDF8,#0099FF)',
            'linear-gradient(180deg,#A78BFA,#8B5CF6)'
        ];

        container.innerHTML = `
            ${topBarHtml}

            <!-- Meta Strip -->
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:10px;flex-wrap:wrap;">
                <span class="pill-stat" style="background:var(--violet-soft);border:1.5px solid var(--violet-border);color:var(--violet-dark);">
                    السؤال ${toAr(s.idx + 1)} من ${toAr(total)}
                </span>
                <span class="pill-stat" style="background:var(--teal-soft);border:1.5px solid var(--teal-border);color:var(--teal-dark);">
                    ${s.safePoints > 0 ? `المضمون: ${formatPts(s.safePoints, toAr)} نقطة` : (s.earnedPoints > 0 ? `رصيدك: ${formatPts(s.earnedPoints, toAr)} نقطة` : s.title)}
                </span>
            </div>

            <!-- 4 Classic Saturated Candy Lifelines with Red X when Used -->
            <div class="m-lifelines-grid">
                <button type="button" class="m-ll-pill ${s.usedFifty ? 'used' : ''}" style="--ll-bg:#0099FF;--ll-bd:#0066B8;" id="llFifty" ${!canLifeline || s.usedFifty || curQ.options.length <= 2 ? 'disabled' : ''}>٥٠ : ٥٠</button>
                <button type="button" class="m-ll-pill ${s.usedAudience ? 'used' : ''}" style="--ll-bg:#8B5CF6;--ll-bd:#6D28D9;" id="llAudience" ${!canLifeline || s.usedAudience ? 'disabled' : ''}>👥 الجمهور</button>
                <button type="button" class="m-ll-pill ${s.usedPhone ? 'used' : ''}" style="--ll-bg:#00BFA5;--ll-bd:#00796B;" id="llPhone" ${!canLifeline || s.usedPhone ? 'disabled' : ''}>📞 صديق</button>
                <button type="button" class="m-ll-pill ${(s.usedSwitch || !s.reserves.length) ? 'used' : ''}" style="--ll-bg:#FF6D00;--ll-bd:#D84315;" id="llSwitch" ${!canSwitch ? 'disabled' : ''}>🔄 تغيير</button>
            </div>

            <!-- Audience Poll Panel -->
            ${s.audiencePoll ? `
                <div class="toy-card" style="border-color:var(--violet-main);">
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                        <strong style="color:var(--violet-dark);">👥 تصويت الجمهور</strong>
                        <button type="button" class="close-x" id="closeAudPanel" style="width:28px;height:28px;font-size:.82rem;">✕</button>
                    </div>
                    <div class="aud-bars-v2">
                        ${s.audiencePoll.map((pct, i) => `
                            <div class="aud-col">
                                <span style="font-size:.76rem;font-weight:900;color:var(--story-navy);">${toAr(pct)}٪</span>
                                <div class="aud-track"><div class="aud-bar-fill" style="height:${Math.max(6, pct)}%;background:${barColors[i % barColors.length]};"></div></div>
                                <span class="aud-letter">${LETTERS[i]}</span>
                            </div>
                        `).join('')}
                    </div>
                </div>
            ` : ''}

            <!-- Phone a Friend Panel (30s countdown) -->
            ${s.phoneMessage ? `
                <div class="toy-card" style="border-color:var(--teal-main);background:var(--teal-soft);">
                    <div style="display:flex;align-items:center;gap:10px;">
                        <img src="${friendImg}" alt="صديقك" style="width:52px;height:52px;border-radius:50%;background:#fff;border:2px solid var(--teal-main);">
                        <div style="flex:1;">
                            <div style="display:flex;justify-content:space-between;align-items:center;">
                                <strong style="color:var(--teal-dark);font-size:.86rem;">📞 اتصال بصديق</strong>
                                <span class="pill-stat pill-streak" id="phoneCountdown">⏱️ ${toAr(s.phoneSeconds)}ث</span>
                            </div>
                            <div style="font-size:.86rem;font-weight:800;color:var(--story-ink);margin-top:4px;white-space:pre-line;">${s.phoneMessage}</div>
                        </div>
                    </div>
                </div>
            ` : ''}

            <!-- Saturated Question Card -->
            <div class="m-question-hero">
                ${isSafe ? `<div class="m-safe-tag">★ سؤال محطة الأمان المضمونة (${formatPts(curTierPts, toAr)} نقطة) ★</div>` : ''}
                <div style="font-size:1.06rem;font-weight:900;color:#fff;text-align:center;line-height:1.6;">${curQ.q}</div>
            </div>

            <!-- ToyCard Answer Options -->
            <div style="display:flex;flex-direction:column;gap:10px;">
                ${curQ.options.map((opt, idx) => {
                    const isElim = s.eliminated.has(idx);
                    const isPending = s.pendingOption === idx;
                    const isRev = s.revealedOption !== null;
                    const isCor = idx === curQ.correct;
                    const isCh = s.revealedOption === idx;
                    let cls = 'm-opt-card';
                    if (isElim) cls += ' elim';
                    else if (isRev && isCor) cls += ' right';
                    else if (isRev && isCh && !isCor) cls += ' wrong';
                    else if (isPending) cls += ' pending';
                    const badgeCol = isElim ? 'var(--locked-bg)' : (isRev && isCor ? 'var(--emerald-main)' : (isRev && isCh && !isCor ? 'var(--coral-main)' : (isPending ? '#D97706' : OPT_COLORS[idx % OPT_COLORS.length])));
                    return `
                        <button type="button" class="${cls}" data-mopt="${idx}" ${(isElim || isRev || s.suspensing) ? 'disabled' : ''}>
                            <span class="m-opt-letter" style="background:${badgeCol};">${LETTERS[idx] || toAr(idx + 1)}</span>
                            <span style="flex:1;text-align:right;">${isElim ? '— — —' : opt}</span>
                        </button>
                    `;
                }).join('')}
            </div>

            <!-- Final Answer Lock-In CTA -->
            ${(s.pendingOption !== null && s.revealedOption === null) ? `
                <button type="button" class="candy-btn candy-gold full" id="btnLockFinal" style="margin-top:12px;">
                    ${s.suspensing ? '⏳ جارٍ التحقق من الجواب...' : `✅ تأكيد الجواب النهائي (${LETTERS[s.pendingOption]})!`}
                </button>
            ` : ''}

            <!-- Post-Reveal Card -->
            ${s.revealedOption !== null ? (() => {
                const ok = s.revealedOption === curQ.correct;
                const msg = ok && s.justHitSafe
                    ? `★ أحسنت! وصلت لمحطة الأمان المضمونة: ${formatPts(s.safePoints, toAr)} نقطة! ★`
                    : (ok ? `إجابة صحيحة! رصيدك الآن ${formatPts(s.earnedPoints, toAr)} نقطة 🎉` : `للأسف إجابة خاطئة! تحتفظ بالرصيد المضمون (${formatPts(s.safePoints, toAr)} نقطة)`);
                const btnLbl = !ok ? 'عرض النتيجة النهائية'
                    : (s.idx + 1 >= total ? `استلام الجائزة الكبرى (${formatPts(s.earnedPoints, toAr)} نقطة) 🏆` : `السؤال التالي (${formatPts(s.ladder[s.idx + 1], toAr)} نقطة)`);
                return `
                    <div class="toy-card" style="margin-top:12px;background:${ok ? 'var(--emerald-soft)' : 'var(--coral-soft)'};border-color:${ok ? 'var(--emerald-main)' : 'var(--coral-main)'};">
                        <div style="font-weight:900;color:${ok ? 'var(--emerald-dark)' : 'var(--coral-deep)'};margin-bottom:6px;">${msg}</div>
                        ${curQ.feedback ? `<div style="font-size:.86rem;font-weight:700;color:var(--story-ink);margin-bottom:10px;">${curQ.feedback}</div>` : ''}
                        <button type="button" class="candy-btn ${ok ? 'candy-emerald' : 'candy-gold'} full" id="btnMNext">${btnLbl}</button>
                    </div>
                `;
            })() : ''}

            <!-- Interactive Prize Ladder Overlay -->
            ${s.showLadder ? `
                <div class="modal-backdrop" id="mLadderBackdrop">
                    <div class="modal-box" role="dialog" aria-modal="true">
                        <div class="modal-head">
                            <h2>🏆 سُلّم النقاط</h2>
                            <button type="button" class="close-x" id="closeLadderModal">✕</button>
                        </div>
                        <div class="modal-body" style="gap:6px;">
                            ${s.ladder.map((pts, i) => ({ pts, i })).reverse().map(({ pts, i }) => {
                                const isCur = i === s.idx;
                                const isDone = i < s.idx;
                                const isSh = s.safeHavens.has(i);
                                return `
                                    <div class="ladder-row ${isCur ? 'cur' : (isDone ? 'done' : (isSh ? 'safe' : ''))}">
                                        <span>${toAr(i + 1)} ${isSh ? '🛡️ محطة أمان' : ''}</span>
                                        <strong>${formatPts(pts, toAr)} نقطة</strong>
                                    </div>
                                `;
                            }).join('')}
                        </div>
                    </div>
                </div>
            ` : ''}

            <!-- Walk Away Confirm Overlay -->
            ${s.showWalkConfirm ? `
                <div class="modal-backdrop" id="mWalkBackdrop">
                    <div class="modal-box" role="dialog" aria-modal="true">
                        <div class="modal-body" style="text-align:center;padding:22px;">
                            <div style="font-size:2.6rem;">🏆</div>
                            <h3 style="margin:4px 0;color:var(--story-navy);">انسحاب آمن بالنقاط؟</h3>
                            <p style="margin:0 0 14px;color:var(--story-muted);font-size:.9rem;">
                                إذا انسحبت الآن ستحتفظ بكامل رصيدك الحالي (<strong>${formatPts(s.earnedPoints, toAr)} نقطة</strong>) وتُضاف مباشرةً إلى حسابك!
                            </p>
                            <div style="display:flex;gap:10px;">
                                <button type="button" class="candy-btn candy-sky" style="flex:1;" id="cancelWalkBtn">أكمل اللعب</button>
                                <button type="button" class="candy-btn candy-gold" style="flex:1;" id="confirmWalkBtn">نعم، انسحب</button>
                            </div>
                        </div>
                    </div>
                </div>
            ` : ''}
        `;

        // Wire handlers
        document.getElementById('mExitBtn').onclick = () => { stopPhoneTimer(); session = null; render(container, ctxApp); };
        document.getElementById('mOpenLadder').onclick = () => { s.showLadder = true; render(container, ctxApp); };
        const walkBtn = document.getElementById('mWalkAwayBtn');
        if (walkBtn) walkBtn.onclick = () => { s.showWalkConfirm = true; render(container, ctxApp); };

        const lockAnswer = (choiceIdx) => {
            if (s.suspensing || s.revealedOption !== null) return;
            s.suspensing = true;
            render(container, ctxApp);
            setTimeout(() => {
                if (!session || session !== s) return;
                s.suspensing = false;
                s.revealedOption = choiceIdx;
                s.pendingOption = null;
                if (choiceIdx === curQ.correct) {
                    if (window.SunnahSFX) window.SunnahSFX.correct();
                    s.correctCount++;
                    s.earnedPoints = curTierPts;
                    if (isSafe) { s.safePoints = curTierPts; s.justHitSafe = true; }
                    else s.justHitSafe = false;
                } else {
                    if (window.SunnahSFX) window.SunnahSFX.wrong();
                }
                render(container, ctxApp);
            }, 500);
        };

        container.querySelectorAll('[data-mopt]').forEach(btn => {
            btn.onclick = () => {
                const idx = Number(btn.dataset.mopt);
                if (s.pendingOption === idx) lockAnswer(idx);
                else { s.pendingOption = idx; render(container, ctxApp); }
            };
        });

        const lockBtn = document.getElementById('btnLockFinal');
        if (lockBtn) lockBtn.onclick = () => lockAnswer(s.pendingOption);

        const nextBtn = document.getElementById('btnMNext');
        if (nextBtn) {
            nextBtn.onclick = () => {
                const ok = s.revealedOption === curQ.correct;
                if (!ok) s.outcome = 'WRONG_ANSWER';
                else if (s.idx + 1 >= total) s.outcome = 'WON_ALL';
                else {
                    s.idx++;
                    s.revealedOption = null;
                    s.pendingOption = null;
                    s.eliminated = new Set();
                    s.audiencePoll = null;
                    s.phoneMessage = null;
                    s.justHitSafe = false;
                    stopPhoneTimer();
                }
                render(container, ctxApp);
            };
        }

        // 4 Classic Lifelines
        document.getElementById('llFifty').onclick = () => {
            const wrongs = curQ.options.map((_, i) => i).filter(i => i !== curQ.correct);
            const take = curQ.options.length >= 4 ? 2 : 1;
            s.eliminated = new Set(shuffleCopy(wrongs).slice(0, take));
            if (s.pendingOption !== null && s.eliminated.has(s.pendingOption)) s.pendingOption = null;
            s.usedFifty = true;
            render(container, ctxApp);
        };

        document.getElementById('llAudience').onclick = () => {
            const count = curQ.options.length;
            const vals = Array(count).fill(0);
            const activeIdx = curQ.options.map((_, i) => i).filter(i => !s.eliminated.has(i));
            const mainPct = 55 + Math.floor(Math.random() * 23);
            vals[curQ.correct] = mainPct;
            let rem = 100 - mainPct;
            const others = activeIdx.filter(i => i !== curQ.correct);
            others.forEach((o, k) => {
                const v = k === others.length - 1 ? rem : Math.floor(Math.random() * (rem + 1));
                vals[o] = v;
                rem -= v;
            });
            s.audiencePoll = vals;
            s.usedAudience = true;
            render(container, ctxApp);
        };

        document.getElementById('llPhone').onclick = () => {
            const letter = LETTERS[curQ.correct] || 'أ';
            const text = curQ.options[curQ.correct] || '';
            const conf = s.idx < total / 2 ? 'أنا متأكد جداً' : 'أظن بنسبة كبيرة';
            const clue = s.hintText ? `تذكّر أن: ${s.hintText}\n` : '';
            s.phoneMessage = `أهلاً يا بطل! ${clue}${conf} أن الإجابة الصحيحة هي (${letter}): «${text}»!`;
            s.phoneSeconds = 30;
            s.usedPhone = true;
            stopPhoneTimer();
            phoneTimer = setInterval(() => {
                if (!session || session !== s || !s.phoneMessage) { stopPhoneTimer(); return; }
                s.phoneSeconds = Math.max(0, s.phoneSeconds - 1);
                const elCd = document.getElementById('phoneCountdown');
                if (elCd) elCd.textContent = `⏱️ ${toAr(s.phoneSeconds)}ث`;
                if (s.phoneSeconds <= 0) stopPhoneTimer();
            }, 1000);
            render(container, ctxApp);
        };

        document.getElementById('llSwitch').onclick = () => {
            if (!s.reserves.length) return;
            s.questions[s.idx] = s.reserves.shift();
            s.eliminated = new Set();
            s.audiencePoll = null;
            s.phoneMessage = null;
            s.pendingOption = null;
            s.usedSwitch = true;
            stopPhoneTimer();
            render(container, ctxApp);
        };

        const closeAud = document.getElementById('closeAudPanel');
        if (closeAud) closeAud.onclick = () => { s.audiencePoll = null; render(container, ctxApp); };
        const closeLad = document.getElementById('closeLadderModal');
        if (closeLad) closeLad.onclick = () => { s.showLadder = false; render(container, ctxApp); };
        const cancelWalk = document.getElementById('cancelWalkBtn');
        if (cancelWalk) cancelWalk.onclick = () => { s.showWalkConfirm = false; render(container, ctxApp); };
        const confirmWalk = document.getElementById('confirmWalkBtn');
        if (confirmWalk) confirmWalk.onclick = () => { s.showWalkConfirm = false; s.outcome = 'WALKED_AWAY'; render(container, ctxApp); };
    }

    return { render };
})();
