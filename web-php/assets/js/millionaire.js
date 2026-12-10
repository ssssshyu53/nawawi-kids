/**
 * Quiz Arena: Mojam Intro Quiz + Authentic "من سيربح مليون حسنة؟" (Points-Based)
 */
window.SunnahMillionaire = (function () {
    const LADDER = [
        100, 200, 300, 500, 1000,
        2000, 4000, 8000, 16000, 32000,
        64000, 125000, 250000, 500000, 1000000
    ];
    const SAFE_INDICES = [4, 9];

    let view = 'hub'; // 'hub' | 'intro' | 'millionaire'
    let introState = null;
    let mState = null;

    function buildQuestionPool(data, isBookUnlocked) {
        const pool = [];
        const addDataset = (bookId) => {
            const ds = data.datasets[bookId];
            if (!ds || !ds.hadiths) return;
            ds.hadiths.forEach(h => {
                (h.exercises || []).forEach(ex => {
                    if (ex.options && ex.options.length >= 3) {
                        const opts = ex.options.slice(0, 4);
                        // Ensure 4 options for classic Millionaire experience
                        while (opts.length < 4) opts.push('جميع ما سبق غير صحيح');
                        pool.push({
                            q: ex.q,
                            options: opts,
                            correct: ex.correct,
                            feedback: ex.feedback || '',
                            source: h.title
                        });
                    }
                });
            });
        };
        addDataset('mojam_sighar');
        if (isBookUnlocked('nawawi_40')) addDataset('nawawi_40');
        // Shuffle
        for (let i = pool.length - 1; i > 0; i--) {
            const j = Math.floor(Math.random() * (i + 1));
            [pool[i], pool[j]] = [pool[j], pool[i]];
        }
        return pool;
    }

    function startMillionaire(data, isBookUnlocked) {
        const pool = buildQuestionPool(data, isBookUnlocked);
        mState = {
            pool,
            usedCount: 15,
            questions: pool.slice(0, 15),
            idx: 0,
            selected: null,
            phase: 'playing', // 'playing' | 'confirm' | 'revealed' | 'won' | 'lost' | 'walked'
            eliminated: [],
            lifelines: { fifty: true, audience: true, phone: true, swap: true },
            hintBox: '',
            audienceData: null,
            earnedPoints: 0,
        };
        view = 'millionaire';
    }

    function startIntro(data) {
        introState = {
            questions: data.mojamIntroQuiz || [],
            idx: 0,
            score: 0,
            answered: false,
            picked: null,
            finished: false
        };
        view = 'intro';
    }

    function render(container, ctxApp) {
        if (view === 'intro' && introState) {
            renderIntro(container, ctxApp);
            return;
        }
        if (view === 'millionaire' && mState) {
            renderMillionaire(container, ctxApp);
            return;
        }
        renderHub(container, ctxApp);
    }

    function renderHub(container, ctxApp) {
        const { progress, toAr } = ctxApp;
        container.innerHTML = `
            <div class="hero-card" style="background:linear-gradient(135deg,#FF9800 0%,#FF476F 55%,#7C4DFF 100%);">
                <div class="hero-main">
                    <span class="hero-kicker">🏆 ساحة المسابقات التفاعلية</span>
                    <h2 class="hero-title">تحدّي أبطال السنة النبوية</h2>
                    <p class="hero-sub">اختبر معلوماتك واجمع النقاط في المسابقات الشيّقة — رصيدك الحالي: <strong>${toAr(progress.points)} نقطة</strong></p>
                </div>
            </div>

            <div class="hadith-grid">
                <div class="quiz-card" style="border-color:var(--amber);">
                    <span class="station-badge" style="background:#FFF4DC;color:#9A4C00;">مسابقة كبرى • ١٥ مستوى</span>
                    <h3 style="margin:10px 0 6px;">👑 من سيربح مليون حسنة؟</h3>
                    <p style="color:var(--ink-muted);font-size:.9rem;margin:0 0 14px;">
                        نظام المسابقة الحقيقي بـ ١٥ سؤالاً متدرجاً، محطتي أمان، و٤ وسائل مساعدة (٥٠:٥٠، رأي الجمهور، اتصال بصديق، تغيير السؤال) وتجميع بالنقاط!
                    </p>
                    <button class="btn btn-gold" id="btnStartMillionaire" style="width:100%;">🚀 ابدأ المسابقة الآن</button>
                </div>

                <div class="quiz-card" style="border-color:var(--teal);">
                    <span class="station-badge">اختبار تمهيدي • ٦ أسئلة</span>
                    <h3 style="margin:10px 0 6px;">📘 اختبار مقدمة معجم الصغار</h3>
                    <p style="color:var(--ink-muted);font-size:.9rem;margin:0 0 14px;">
                        تعرّف على قصة تأليف كتاب «معجم الصغار من الأحاديث النبوية القصار» للشيخ أحمد الجوهري وعدد أحاديثه وترتيبها.
                    </p>
                    <button class="btn btn-primary" id="btnStartIntroQuiz" style="width:100%;">✨ ابدأ اختبار المقدمة</button>
                </div>
            </div>
        `;

        container.querySelector('#btnStartMillionaire').onclick = () => {
            startMillionaire(ctxApp.data, ctxApp.isBookUnlocked);
            render(container, ctxApp);
        };
        container.querySelector('#btnStartIntroQuiz').onclick = () => {
            startIntro(ctxApp.data);
            render(container, ctxApp);
        };
    }

    function renderIntro(container, ctxApp) {
        const { toAr, addPoints } = ctxApp;
        if (introState.finished) {
            container.innerHTML = `
                <div class="quiz-card" style="text-align:center;padding:30px;">
                    <div style="font-size:3rem;">🎉</div>
                    <h2>أحسنت يا بطل!</h2>
                    <p>نتيجتك: <strong>${toAr(introState.score)} / ${toAr(introState.questions.length)}</strong></p>
                    <div style="display:flex;gap:10px;justify-content:center;margin-top:16px;">
                        <button class="btn btn-primary" id="btnIntroRetry">🔄 إعادة الاختبار</button>
                        <button class="btn btn-outline" id="btnIntroBack">⬅️ العودة للمسابقات</button>
                    </div>
                </div>
            `;
            container.querySelector('#btnIntroRetry').onclick = () => { startIntro(ctxApp.data); render(container, ctxApp); };
            container.querySelector('#btnIntroBack').onclick = () => { view = 'hub'; render(container, ctxApp); };
            return;
        }

        const q = introState.questions[introState.idx];
        container.innerHTML = `
            <div class="quiz-card">
                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
                    <span class="station-badge">سؤال ${toAr(introState.idx + 1)} من ${toAr(introState.questions.length)}</span>
                    <button class="btn btn-sm btn-outline" id="btnIntroExit">✕ خروج</button>
                </div>
                <h3 style="margin:6px 0 12px;">${q.q}</h3>
                <div>
                    ${q.options.map((opt, i) => {
                        let cls = 'option-btn';
                        if (introState.answered) {
                            if (i === q.correct) cls += ' correct';
                            else if (i === introState.picked) cls += ' wrong';
                        }
                        return `<button class="${cls}" data-iopt="${i}" ${introState.answered ? 'disabled' : ''}>${opt}</button>`;
                    }).join('')}
                </div>
                ${introState.answered ? `
                    <div class="info-card" style="margin-top:14px;">
                        <strong>${introState.picked === q.correct ? '✅ إجابة صحيحة!' : '💡 الإجابة الصحيحة:'}</strong>
                        <p style="margin:4px 0 0;">${q.feedback}</p>
                    </div>
                    <button class="btn btn-primary" id="btnIntroNext" style="margin-top:10px;">
                        ${introState.idx + 1 < introState.questions.length ? 'السؤال التالي ⬅️' : 'عرض النتيجة 🏆'}
                    </button>
                ` : ''}
            </div>
        `;

        container.querySelector('#btnIntroExit').onclick = () => { view = 'hub'; render(container, ctxApp); };
        container.querySelectorAll('[data-iopt]').forEach(btn => {
            btn.onclick = () => {
                const pick = Number(btn.dataset.iopt);
                introState.picked = pick;
                introState.answered = true;
                if (pick === q.correct) {
                    introState.score++;
                    addPoints(20);
                }
                render(container, ctxApp);
            };
        });
        const nextBtn = container.querySelector('#btnIntroNext');
        if (nextBtn) {
            nextBtn.onclick = () => {
                if (introState.idx + 1 < introState.questions.length) {
                    introState.idx++;
                    introState.answered = false;
                    introState.picked = null;
                } else {
                    introState.finished = true;
                }
                render(container, ctxApp);
            };
        }
    }

    function renderMillionaire(container, ctxApp) {
        const { toAr, addPoints, showToast } = ctxApp;
        const st = mState;

        if (st.phase === 'won' || st.phase === 'lost' || st.phase === 'walked') {
            const title = st.phase === 'won'
                ? '👑 مبروك! ربحت المليون نقطة!'
                : st.phase === 'walked'
                    ? '👏 انسحاب ذكي وموفّق!'
                    : '💪 محاولة رائعة يا بطل!';
            container.innerHTML = `
                <div class="millionaire-shell" style="text-align:center;padding:30px;">
                    <div style="font-size:3.2rem;">${st.phase === 'won' ? '🏆' : '🌟'}</div>
                    <h2 style="margin:8px 0;">${title}</h2>
                    <p style="font-size:1.2rem;margin:8px 0 18px;">رصيدك المكتسب في هذه الجولة: <strong>${toAr(st.earnedPoints.toLocaleString('en-US'))} نقطة</strong></p>
                    <div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">
                        <button class="btn btn-gold" id="btnMReplay">🔄 جولة جديدة</button>
                        <button class="btn btn-outline" id="btnMBack">⬅️ العودة للمسابقات</button>
                    </div>
                </div>
            `;
            container.querySelector('#btnMReplay').onclick = () => { startMillionaire(ctxApp.data, ctxApp.isBookUnlocked); render(container, ctxApp); };
            container.querySelector('#btnMBack').onclick = () => { view = 'hub'; render(container, ctxApp); };
            return;
        }

        const q = st.questions[st.idx];
        const currentReward = LADDER[st.idx];
        const currentBank = st.idx > 0 ? LADDER[st.idx - 1] : 0;
        const letters = ['أ', 'ب', 'ج', 'د'];

        container.innerHTML = `
            <div class="millionaire-shell">
                <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:10px;">
                    <div>
                        <strong>👑 من سيربح مليون حسنة؟</strong>
                        <div style="font-size:.84rem;opacity:.92;">السؤال ${toAr(st.idx + 1)} / ١٥ • قيمة السؤال: <strong>${toAr(currentReward.toLocaleString('en-US'))} نقطة</strong></div>
                    </div>
                    <div style="display:flex;gap:8px;">
                        ${currentBank > 0 ? `<button class="btn btn-sm btn-gold" id="btnWalkAway">💼 انسحاب بـ ${toAr(currentBank.toLocaleString('en-US'))} نقطة</button>` : ''}
                        <button class="btn btn-sm btn-outline" id="btnMExit">✕ خروج</button>
                    </div>
                </div>

                <div class="ladder-chips">
                    ${LADDER.map((pts, i) => {
                        let cls = 'ladder-chip';
                        if (i === st.idx) cls += ' current';
                        else if (i < st.idx) cls += ' passed';
                        else if (SAFE_INDICES.includes(i)) cls += ' safe';
                        return `<span class="${cls}">${toAr(i + 1)}: ${toAr(pts.toLocaleString('en-US'))}</span>`;
                    }).join('')}
                </div>

                <div class="lifelines-row">
                    <button class="lifeline-btn" id="llFifty" ${!st.lifelines.fifty || st.phase !== 'playing' ? 'disabled' : ''}>✂️ ٥٠:٥٠</button>
                    <button class="lifeline-btn" id="llAudience" ${!st.lifelines.audience || st.phase !== 'playing' ? 'disabled' : ''}>📊 رأي الجمهور</button>
                    <button class="lifeline-btn" id="llPhone" ${!st.lifelines.phone || st.phase !== 'playing' ? 'disabled' : ''}>📞 اتصال بصديق</button>
                    <button class="lifeline-btn" id="llSwap" ${!st.lifelines.swap || st.phase !== 'playing' ? 'disabled' : ''}>🔄 تغيير السؤال</button>
                </div>

                ${st.hintBox ? `<div style="background:rgba(255,255,255,0.18);border-radius:14px;padding:10px 14px;margin-bottom:10px;">${st.hintBox}</div>` : ''}
                ${st.audienceData ? `
                    <div class="audience-bars">
                        ${st.audienceData.map((pct, i) => `
                            <div class="aud-bar-wrap">
                                <div class="aud-bar"><div class="aud-fill" style="height:${Math.max(8, pct)}%;"></div></div>
                                <small>${letters[i]} (${toAr(pct)}%)</small>
                            </div>
                        `).join('')}
                    </div>
                ` : ''}

                <div class="m-question-box">
                    <h3 style="margin:0 0 12px;">${q.q}</h3>
                    ${q.options.map((opt, i) => {
                        let cls = 'option-btn';
                        if (st.eliminated.includes(i)) cls += ' eliminated';
                        if (st.phase === 'confirm' && st.selected === i) cls += ' selected';
                        if (st.phase === 'revealed') {
                            if (i === q.correct) cls += ' correct';
                            else if (i === st.selected) cls += ' wrong';
                        }
                        return `<button class="${cls}" data-mopt="${i}" ${st.phase === 'revealed' || st.eliminated.includes(i) ? 'disabled' : ''}>
                            <strong>${letters[i]})</strong> ${opt}
                        </button>`;
                    }).join('')}

                    ${st.phase === 'confirm' ? `
                        <div style="display:flex;gap:10px;margin-top:14px;flex-wrap:wrap;">
                            <button class="btn btn-gold" id="btnConfirmFinal">✅ نعم، إجابة نهائية!</button>
                            <button class="btn btn-outline" id="btnChangePick">تغيير الاختيار</button>
                        </div>
                    ` : ''}

                    ${st.phase === 'revealed' ? `
                        <div class="info-card" style="margin-top:12px;">
                            <strong>${st.selected === q.correct ? '🎉 إجابة صحيحة وموفقة!' : '😔 للأسف إجابة خاطئة'}</strong>
                            <p style="margin:4px 0 0;">${q.feedback || ''}</p>
                        </div>
                        <button class="btn btn-primary" id="btnMContinue" style="margin-top:8px;">
                            ${st.selected === q.correct ? (st.idx === 14 ? 'استلام الجائزة الكبرى 👑' : 'السؤال التالي ⬅️') : 'عرض النتيجة'}
                        </button>
                    ` : ''}
                </div>
            </div>
        `;

        container.querySelector('#btnMExit').onclick = () => { view = 'hub'; render(container, ctxApp); };
        const walkBtn = container.querySelector('#btnWalkAway');
        if (walkBtn) {
            walkBtn.onclick = () => {
                st.earnedPoints = currentBank;
                addPoints(currentBank);
                st.phase = 'walked';
                render(container, ctxApp);
            };
        }

        // Lifelines
        container.querySelector('#llFifty').onclick = () => {
            st.lifelines.fifty = false;
            const wrongs = [0, 1, 2, 3].filter(i => i !== q.correct);
            wrongs.sort(() => Math.random() - 0.5);
            st.eliminated = wrongs.slice(0, 2);
            render(container, ctxApp);
        };
        container.querySelector('#llAudience').onclick = () => {
            st.lifelines.audience = false;
            const vals = [0, 0, 0, 0];
            const mainPct = 56 + Math.floor(Math.random() * 20);
            vals[q.correct] = mainPct;
            let rem = 100 - mainPct;
            const others = [0, 1, 2, 3].filter(i => i !== q.correct && !st.eliminated.includes(i));
            others.forEach((idx, k) => {
                const v = k === others.length - 1 ? rem : Math.floor(Math.random() * rem);
                vals[idx] = v;
                rem -= v;
            });
            st.audienceData = vals;
            render(container, ctxApp);
        };
        container.querySelector('#llPhone').onclick = () => {
            st.lifelines.phone = false;
            st.hintBox = `📞 <strong>صديقك عمر يقول:</strong> "أتذكر هذا الحديث جيداً! أظن بنسبة كبيرة أن الإجابة الصحيحة هي الاختيار <strong>(${letters[q.correct]})</strong>."`;
            render(container, ctxApp);
        };
        container.querySelector('#llSwap').onclick = () => {
            st.lifelines.swap = false;
            if (st.usedCount < st.pool.length) {
                st.questions[st.idx] = st.pool[st.usedCount++];
                st.eliminated = [];
                st.hintBox = '🔄 تم استبدال السؤال بسؤال جديد!';
                st.audienceData = null;
                render(container, ctxApp);
            } else {
                showToast('لا توجد أسئلة إضافية للتبديل');
            }
        };

        container.querySelectorAll('[data-mopt]').forEach(btn => {
            btn.onclick = () => {
                if (st.phase !== 'playing' && st.phase !== 'confirm') return;
                st.selected = Number(btn.dataset.mopt);
                st.phase = 'confirm';
                render(container, ctxApp);
            };
        });

        const btnConfirm = container.querySelector('#btnConfirmFinal');
        if (btnConfirm) {
            btnConfirm.onclick = () => {
                st.phase = 'revealed';
                render(container, ctxApp);
            };
        }
        const btnChange = container.querySelector('#btnChangePick');
        if (btnChange) {
            btnChange.onclick = () => {
                st.selected = null;
                st.phase = 'playing';
                render(container, ctxApp);
            };
        }

        const btnContinue = container.querySelector('#btnMContinue');
        if (btnContinue) {
            btnContinue.onclick = () => {
                if (st.selected === q.correct) {
                    if (st.idx === 14) {
                        st.earnedPoints = LADDER[14];
                        addPoints(st.earnedPoints);
                        st.phase = 'won';
                    } else {
                        st.idx++;
                        st.selected = null;
                        st.phase = 'playing';
                        st.eliminated = [];
                        st.hintBox = '';
                        st.audienceData = null;
                    }
                } else {
                    let safePts = 0;
                    if (st.idx > 9) safePts = LADDER[9];
                    else if (st.idx > 4) safePts = LADDER[4];
                    st.earnedPoints = safePts;
                    if (safePts > 0) addPoints(safePts);
                    st.phase = 'lost';
                }
                render(container, ctxApp);
            };
        }
    }

    return { render };
})();
