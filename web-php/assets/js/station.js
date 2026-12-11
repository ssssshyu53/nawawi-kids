/**
 * Full-Screen Hadith Browser & Synchronized Recitation Station
 * Exact mirror of Android StationScreen.kt + ListenTab.kt + LearnTab.kt + MemorizeTab.kt + QuizTab.kt
 */
window.SunnahStation = (function () {
    const SPEEDS = [0.75, 0.9, 1.0, 1.15];
    const LOOP_MODES = [1, 3, 999];
    const FONT_SIZES = { sm: 21, md: 26, lg: 31 };

    let st = null;
    let rafId = null;

    function open(bookId, hadith, ctxApp) {
        close(false);
        const chapter = ctxApp.getChapter(bookId, hadith.stage);
        const audio = new Audio(ctxApp.assetUrl(hadith.audio));

        // Build paragraph time ranges from word timestamps for Paragraph Repeat
        const paraRanges = {};
        (hadith.words || []).forEach(w => {
            if (!paraRanges[w.p]) paraRanges[w.p] = { s: w.s, e: w.e };
            else {
                paraRanges[w.p].s = Math.min(paraRanges[w.p].s, w.s);
                paraRanges[w.p].e = Math.max(paraRanges[w.p].e, w.e);
            }
        });

        st = {
            bookId,
            hadith,
            chapter,
            ctxApp,
            stab: 'listen',
            audio,
            paraRanges,
            activePara: 0,
            repeatPara: false,
            speed: 1.0,
            loopMode: 1,
            loopCount: 0,
            drawerOpen: false,
            activeWordIdx: -1,
            lastSpokenIdx: -1,
            activeNoteIdx: -1,
            memMode: 'hide', // 'voice' | 'hide'
            hidePct: 35,
            firstLetterHint: false,
            peeked: new Set(),
            spokenSet: new Set(),
            speechRec: null,
            mediaRecorder: null,
            selfAudioUrl: null,
            isRecordingSelf: false,
            quizMode: 'hero', // 'hero' | 'true_false' | 'fill_blank' | 'puzzle' | 'vocab'
            heroSolved: new Set(),
            heroWrongs: {},
            tfSeed: 1,
            tfAnswers: {},
            fbSeed: 1,
            fbSolved: {},
            fbWrongs: {},
            puzzleSeed: 1,
            puzzleChosen: [],
            puzzleWrong: null,
            puzzleSolvedNow: false,
            vocabSeed: 1,
            vocabSelWord: null,
            vocabMatched: new Set(),
            vocabWrong: false,
            vocabSolvedNow: false
        };

        document.body.classList.add('in-station');
        document.getElementById('hubTopBar').hidden = true;
        document.getElementById('stationTopBar').hidden = false;
        document.getElementById('stickyAudioWrap').hidden = false;
        document.querySelectorAll('.tab-panel').forEach(p => { p.hidden = true; });
        document.getElementById('stationView').hidden = false;

        wireAudio(st);
        renderTopBar();
        renderStationView();
        renderAudioCapsule();
        ctxApp.markStep(bookId, hadith.id, 'listened');
        window.scrollTo({ top: 0, behavior: 'smooth' });
        ctxApp.notifyEmbedHeight();
    }

    function close(restoreHub = true) {
        if (rafId) { cancelAnimationFrame(rafId); rafId = null; }
        if (st) {
            if (st.audio) { st.audio.pause(); st.audio.src = ''; }
            if (st.speechRec) { try { st.speechRec.stop(); } catch {} }
            if (st.mediaRecorder && st.isRecordingSelf) { try { st.mediaRecorder.stop(); } catch {} }
            if (st.selfAudioUrl) { URL.revokeObjectURL(st.selfAudioUrl); }
            st = null;
        }
        document.body.classList.remove('in-station');
        document.getElementById('stationTopBar').hidden = true;
        document.getElementById('stickyAudioWrap').hidden = true;
        document.getElementById('stationView').hidden = true;
        if (restoreHub) {
            document.getElementById('hubTopBar').hidden = false;
        }
    }

    function wireAudio(s) {
        const audio = s.audio;
        audio.onended = () => {
            s.loopCount++;
            if (s.loopMode === 999 || s.loopCount < s.loopMode) {
                audio.currentTime = 0;
                audio.play().catch(() => {});
            } else {
                s.loopCount = 0;
                renderAudioCapsule();
            }
        };

        const tick = () => {
            if (!st || st !== s) return;
            const t = audio.currentTime || 0;

            // Paragraph repeat guard
            if (s.repeatPara && !audio.paused && s.paraRanges[s.activePara]) {
                const pr = s.paraRanges[s.activePara];
                if (t >= pr.e + 0.12) {
                    audio.currentTime = pr.s;
                }
            }

            // Find active main word
            const words = s.hadith.words || [];
            let aIdx = -1;
            let lastIdx = -1;
            for (let i = 0; i < words.length; i++) {
                if (t >= words[i].s - 0.04 && t <= words[i].e + 0.06) {
                    aIdx = i;
                    s.activePara = words[i].p;
                    break;
                }
                if (t > words[i].e + 0.06) lastIdx = i;
            }
            if (aIdx >= 0) lastIdx = aIdx - 1;

            // Find active author note word
            const notes = s.hadith.author_note || [];
            let nIdx = -1;
            for (let i = 0; i < notes.length; i++) {
                if (t >= notes[i].s - 0.04 && t <= notes[i].e + 0.06) {
                    nIdx = i;
                    break;
                }
            }

            if (aIdx !== s.activeWordIdx || lastIdx !== s.lastSpokenIdx || nIdx !== s.activeNoteIdx) {
                s.activeWordIdx = aIdx;
                s.lastSpokenIdx = lastIdx;
                s.activeNoteIdx = nIdx;
                updateWordHighlights();
            }
            updateAudioProgressDOM();
            rafId = requestAnimationFrame(tick);
        };
        rafId = requestAnimationFrame(tick);
    }

    function updateWordHighlights() {
        if (!st) return;
        const container = document.getElementById('stationView');
        if (!container) return;
        container.querySelectorAll('[data-widx]').forEach(el => {
            const idx = Number(el.dataset.widx);
            el.classList.toggle('active', idx === st.activeWordIdx);
            el.classList.toggle('spoken', idx !== st.activeWordIdx && idx <= st.lastSpokenIdx);
        });
        container.querySelectorAll('[data-nidx]').forEach(el => {
            const idx = Number(el.dataset.nidx);
            el.classList.toggle('active', idx === st.activeNoteIdx);
        });
        const preview = document.getElementById('capsuleActiveWord');
        if (preview) {
            const w = st.activeWordIdx >= 0 ? st.hadith.words[st.activeWordIdx] : null;
            preview.textContent = w ? `🎙️ ${w.t}` : st.hadith.title;
        }
    }

    function updateAudioProgressDOM() {
        if (!st) return;
        const audio = st.audio;
        const dur = audio.duration || st.hadith.duration || 1;
        const cur = audio.currentTime || 0;
        const seek = document.getElementById('capsuleSeek');
        const curEl = document.getElementById('capsuleCur');
        const durEl = document.getElementById('capsuleDur');
        if (seek && document.activeElement !== seek) {
            seek.value = Math.min(100, (cur / dur) * 100);
        }
        if (curEl) curEl.textContent = st.ctxApp.formatSec(cur);
        if (durEl) durEl.textContent = st.ctxApp.formatSec(dur);
    }

    function renderTopBar() {
        const { bookId, hadith, chapter, ctxApp } = st;
        const ds = ctxApp.data.datasets[bookId];
        const total = ds.hadiths.length;
        const lbl = document.getElementById('stTopChapterLabel');
        lbl.textContent = `${chapter.name} • ${ctxApp.toAr(hadith.id)}/${ctxApp.toAr(total)}`;
        const pill = document.getElementById('btnOpenHadithBrowser');
        pill.style.setProperty('--w-bg', chapter.bg);
        pill.style.setProperty('--w-main', chapter.main);
        pill.style.setProperty('--w-ink', chapter.ink);

        const prevBtn = document.getElementById('btnPrevHadith');
        const nextBtn = document.getElementById('btnNextHadith');
        const canPrev = hadith.id > 1 && ctxApp.isHadithUnlocked(bookId, hadith.id - 1);
        const canNext = hadith.id < total && ctxApp.isHadithUnlocked(bookId, hadith.id + 1);
        prevBtn.disabled = !canPrev;
        nextBtn.disabled = !canNext;
        prevBtn.onclick = () => {
            if (canPrev) open(bookId, ds.hadiths.find(x => x.id === hadith.id - 1), ctxApp);
        };
        nextBtn.onclick = () => {
            if (canNext) open(bookId, ds.hadiths.find(x => x.id === hadith.id + 1), ctxApp);
        };
    }

    function renderAudioCapsule() {
        if (!st) return;
        const { audio, ctxApp } = st;
        const cap = document.getElementById('stickyAudioCapsule');
        const isPlaying = !audio.paused;
        const speedTxt = st.speed === 0.75 ? '٠.٧٥×' : st.speed === 0.9 ? '٠.٩×' : st.speed === 1.15 ? '١.١٥×' : '١×';
        const loopTxt = st.loopMode === 3 ? '٣×' : st.loopMode === 999 ? 'دائم' : 'تكرار';
        const paraCount = Object.keys(st.paraRanges).length;

        cap.innerHTML = `
            <div class="audio-compact-row">
                <button type="button" class="play-fab" id="capPlayBtn" aria-label="${isPlaying ? 'إيقاف' : 'تشغيل'}">${isPlaying ? '⏸' : '▶'}</button>
                <div class="audio-meta-col">
                    <div class="audio-word-preview" id="capsuleActiveWord">${st.hadith.title}</div>
                    <div class="audio-seek-row">
                        <span id="capsuleCur">${ctxApp.formatSec(audio.currentTime)}</span>
                        <input type="range" id="capsuleSeek" min="0" max="100" step="0.2" value="0">
                        <span id="capsuleDur">${ctxApp.formatSec(audio.duration || st.hadith.duration)}</span>
                    </div>
                </div>
                <button type="button" class="candy-btn candy-gold sm" id="capSpeedBtn">${speedTxt}</button>
                <button type="button" class="candy-btn candy-soft sm" id="capExpandBtn" title="المزيد من التحكم">${st.drawerOpen ? '⌄' : '⌃'}</button>
            </div>
            ${st.drawerOpen ? `
                <div class="audio-expanded">
                    <button type="button" class="candy-btn candy-soft sm" id="capRew5">⏪ -٥ث</button>
                    <button type="button" class="candy-btn candy-soft sm" id="capRestart">↺ من البداية</button>
                    <button type="button" class="candy-btn candy-soft sm" id="capFwd5">⏩ +٥ث</button>
                    <button type="button" class="candy-btn ${st.loopMode > 1 ? 'candy-coral' : 'candy-soft'} sm" id="capLoopBtn">🔁 ${loopTxt}</button>
                    ${paraCount > 1 ? `
                        <button type="button" class="candy-btn ${st.repeatPara ? 'candy-violet' : 'candy-soft'} sm" id="capRepPara">🔂 تكرار الفقرة ${ctxApp.toAr(st.activePara + 1)}</button>
                        <button type="button" class="candy-btn candy-soft sm" id="capPrevPara">فقرة سابقة</button>
                        <button type="button" class="candy-btn candy-soft sm" id="capNextPara">فقرة تالية</button>
                    ` : ''}
                </div>
            ` : ''}
        `;

        document.getElementById('capPlayBtn').onclick = () => {
            if (audio.paused) audio.play().catch(() => {});
            else audio.pause();
            renderAudioCapsule();
        };
        document.getElementById('capSpeedBtn').onclick = () => {
            st.speed = SPEEDS[(SPEEDS.indexOf(st.speed) + 1) % SPEEDS.length];
            audio.playbackRate = st.speed;
            renderAudioCapsule();
        };
        document.getElementById('capExpandBtn').onclick = () => {
            st.drawerOpen = !st.drawerOpen;
            renderAudioCapsule();
        };
        document.getElementById('capsuleSeek').oninput = (e) => {
            const dur = audio.duration || st.hadith.duration || 1;
            audio.currentTime = (Number(e.target.value) / 100) * dur;
        };

        if (st.drawerOpen) {
            document.getElementById('capRew5').onclick = () => { audio.currentTime = Math.max(0, audio.currentTime - 5); };
            document.getElementById('capFwd5').onclick = () => { audio.currentTime = Math.min(audio.duration || st.hadith.duration || 0, audio.currentTime + 5); };
            document.getElementById('capRestart').onclick = () => { audio.currentTime = 0; audio.play().catch(() => {}); renderAudioCapsule(); };
            document.getElementById('capLoopBtn').onclick = () => {
                st.loopMode = LOOP_MODES[(LOOP_MODES.indexOf(st.loopMode) + 1) % LOOP_MODES.length];
                st.loopCount = 0;
                renderAudioCapsule();
            };
            if (paraCount > 1) {
                document.getElementById('capRepPara').onclick = () => { st.repeatPara = !st.repeatPara; renderAudioCapsule(); };
                document.getElementById('capPrevPara').onclick = () => {
                    st.activePara = Math.max(0, st.activePara - 1);
                    if (st.paraRanges[st.activePara]) audio.currentTime = st.paraRanges[st.activePara].s;
                    renderAudioCapsule();
                };
                document.getElementById('capNextPara').onclick = () => {
                    st.activePara = Math.min(paraCount - 1, st.activePara + 1);
                    if (st.paraRanges[st.activePara]) audio.currentTime = st.paraRanges[st.activePara].s;
                    renderAudioCapsule();
                };
            }
        }
    }

    function renderStationView() {
        const { bookId, hadith, chapter, ctxApp } = st;
        const rec = ctxApp.getHadithRecord(bookId, hadith.id);
        const root = document.getElementById('stationView');
        root.style.setProperty('--w-main', chapter.main);
        root.style.setProperty('--w-dark', chapter.dark);
        root.style.setProperty('--w-bg', chapter.bg);
        root.style.setProperty('--w-ink', chapter.ink);

        root.innerHTML = `
            <div class="station-hero-header">
                <div>
                    <div style="font-size:.78rem;opacity:.92;font-weight:800;">${hadith.header}</div>
                    <h2 style="margin:2px 0 0;font-size:1.15rem;font-weight:900;">${hadith.title}</h2>
                </div>
                <div style="text-align:center;background:rgba(255,255,255,.2);padding:6px 11px;border-radius:16px;">
                    <div style="color:#FFE14D;font-size:.96rem;letter-spacing:1px;">${'★'.repeat(rec.stars)}${'☆'.repeat(3 - rec.stars)}</div>
                    <div style="font-size:.7rem;font-weight:800;">إتقان الحديث</div>
                </div>
            </div>

            <div class="station-tabs-bar">
                <button type="button" class="st-tab ${st.stab === 'listen' ? 'active' : ''}" data-stab="listen">🎧 استمع ${rec.listened ? '✓' : ''}</button>
                <button type="button" class="st-tab ${st.stab === 'learn' ? 'active' : ''}" data-stab="learn">📖 تعلّم ${rec.learned ? '✓' : ''}</button>
                <button type="button" class="st-tab ${st.stab === 'memorize' ? 'active' : ''}" data-stab="memorize">🎙️ سمّع ${rec.memorized ? '✓' : ''}</button>
                <button type="button" class="st-tab ${st.stab === 'quiz' ? 'active' : ''}" data-stab="quiz">✅ اختبر ${rec.quizCompleted ? '✓' : ''}</button>
            </div>

            <div id="stationTabContent"></div>
        `;

        root.querySelectorAll('[data-stab]').forEach(btn => {
            btn.onclick = () => {
                st.stab = btn.dataset.stab;
                if (st.stab === 'learn') ctxApp.markStep(bookId, hadith.id, 'learned');
                renderStationView();
                ctxApp.notifyEmbedHeight();
            };
        });

        const content = document.getElementById('stationTabContent');
        if (st.stab === 'listen') renderListenTab(content);
        else if (st.stab === 'learn') renderLearnTab(content);
        else if (st.stab === 'memorize') renderMemorizeTab(content);
        else if (st.stab === 'quiz') renderQuizTab(content);
    }

    function renderListenTab(el) {
        const { hadith, chapter, ctxApp } = st;
        const fKey = ctxApp.progress.fontSize || 'md';
        const fPx = FONT_SIZES[fKey] || 26;

        const byPara = {};
        (hadith.words || []).forEach((w, idx) => {
            if (!byPara[w.p]) byPara[w.p] = [];
            byPara[w.p].push({ ...w, idx });
        });
        const pKeys = Object.keys(byPara).map(Number).sort((a, b) => a - b);

        const noteByPara = {};
        (hadith.author_note || []).forEach((w, idx) => {
            if (!noteByPara[w.p]) noteByPara[w.p] = [];
            noteByPara[w.p].push({ ...w, idx });
        });
        const nKeys = Object.keys(noteByPara).map(Number).sort((a, b) => a - b);

        el.innerHTML = `
            <div class="cloud-matn-card" style="border-color:${chapter.main};color:${chapter.main};">
                <div class="matn-head">
                    <div style="display:flex;align-items:center;gap:8px;min-width:0;">
                        <img src="asset.php?f=img/book_guide.png" alt="" style="width:30px;height:30px;border-radius:50%;">
                        <strong style="font-size:.82rem;color:${chapter.ink};">نص الحديث — اضغط أي كلمة لسماعها</strong>
                    </div>
                    <div class="font-switcher">
                        <button type="button" class="font-opt ${fKey === 'sm' ? 'active' : ''}" data-fs="sm">صغير</button>
                        <button type="button" class="font-opt ${fKey === 'md' ? 'active' : ''}" data-fs="md">متوسط</button>
                        <button type="button" class="font-opt ${fKey === 'lg' ? 'active' : ''}" data-fs="lg">كبير</button>
                    </div>
                </div>

                <div class="matn-words" style="font-size:${fPx}px;">
                    ${pKeys.length ? pKeys.map(p => `
                        <div class="matn-para">
                            ${byPara[p].map(w => `<span class="w-chip" data-widx="${w.idx}" data-s="${w.s}">${w.t}</span>`).join('')}
                        </div>
                    `).join('') : (hadith.paragraphs || []).map(p => `<p style="margin:0;color:var(--story-ink);">${p}</p>`).join('')}
                </div>

                <div style="margin-top:16px;">
                    <button type="button" class="candy-btn candy-gold full" id="btnGoLearn">الخطوة ٢: هيا نفهم الحديث ⬅️</button>
                </div>
            </div>

            ${nKeys.length ? `
                <div class="author-note-card">
                    <div style="display:flex;align-items:center;gap:10px;margin-bottom:10px;">
                        <span style="font-size:1.35rem;">📜</span>
                        <div>
                            <div style="font-weight:900;color:var(--violet-dark);font-size:.9rem;">تعقيب من المؤلف — الإمام النووي رحمه الله</div>
                            <span style="display:inline-block;background:var(--surface-white);border:1px solid var(--violet-border);border-radius:999px;padding:1px 9px;font-size:.72rem;color:var(--violet-dark);font-weight:800;">للفائدة فقط • غير مطلوب للحفظ أو التسميع</span>
                        </div>
                    </div>
                    <div class="matn-words" style="font-size:${Math.max(19, fPx - 3)}px;">
                        ${nKeys.map(p => `
                            <div class="matn-para">
                                ${noteByPara[p].map(w => `<span class="w-chip" data-nidx="${w.idx}" data-s="${w.s}">${w.t}</span>`).join('')}
                            </div>
                        `).join('')}
                    </div>
                </div>
            ` : ''}

            <div class="toy-card">
                <div style="display:flex;align-items:center;gap:8px;margin-bottom:10px;">
                    <span style="width:34px;height:34px;border-radius:11px;background:var(--coral-soft);display:flex;align-items:center;justify-content:center;">🖼️</span>
                    <strong style="color:var(--story-navy);">اللوحة المصورة للحديث</strong>
                </div>
                ${hadith.poster ? `
                    <div class="poster-frame" id="btnOpenPoster">
                        <img src="${ctxApp.assetUrl(hadith.poster)}" alt="${hadith.title}">
                        <span class="poster-zoom-pill">🔍 اضغط لتكبير اللوحة الكاملة</span>
                    </div>
                ` : `<img src="${ctxApp.assetUrl(chapter.scene)}" alt="" style="width:100%;height:180px;object-fit:cover;border-radius:18px;">`}
            </div>
        `;

        el.querySelectorAll('[data-fs]').forEach(b => {
            b.onclick = () => {
                ctxApp.progress.fontSize = b.dataset.fs;
                ctxApp.saveProgress();
                renderListenTab(el);
            };
        });
        el.querySelectorAll('[data-s]').forEach(chip => {
            chip.onclick = () => {
                st.audio.currentTime = Math.max(0, parseFloat(chip.dataset.s));
                st.audio.play().catch(() => {});
                renderAudioCapsule();
            };
        });
        document.getElementById('btnGoLearn').onclick = () => {
            st.stab = 'learn';
            ctxApp.markStep(st.bookId, hadith.id, 'learned');
            renderStationView();
        };
        const posterBtn = document.getElementById('btnOpenPoster');
        if (posterBtn) {
            posterBtn.onclick = () => ctxApp.openPoster(hadith.title, ctxApp.assetUrl(hadith.poster));
        }
        updateWordHighlights();
    }

    function renderLearnTab(el) {
        const { hadith, ctxApp } = st;
        el.innerHTML = `
            ${hadith.poster ? `
                <div class="toy-card">
                    <div class="poster-frame" id="btnLearnPoster">
                        <img src="${ctxApp.assetUrl(hadith.poster)}" alt="${hadith.title}">
                        <span class="poster-zoom-pill">🔍 اضغط لتكبير اللوحة</span>
                    </div>
                </div>
            ` : ''}

            ${hadith.meaning ? `
                <div class="toy-card" style="border-color:var(--teal-border);">
                    <h3 style="margin:0 0 6px;color:var(--teal-dark);font-size:1rem;">💡 المعنى العام للحديث</h3>
                    <p style="margin:0;font-size:.96rem;">${hadith.meaning}</p>
                </div>
            ` : ''}

            ${(hadith.ghareeb && hadith.ghareeb.length) ? `
                <div class="toy-card" style="border-color:var(--coral-border);">
                    <h3 style="margin:0 0 10px;color:var(--coral-dark);font-size:1rem;">📖 معاني الكلمات</h3>
                    <div class="vocab-grid">
                        ${hadith.ghareeb.map(g => `<div class="vocab-chip"><strong>${g.w}</strong><span>${g.m}</span></div>`).join('')}
                    </div>
                </div>
            ` : ''}

            ${(hadith.lessons && hadith.lessons.length) ? `
                <div class="toy-card" style="border-color:var(--gold-border);">
                    <h3 style="margin:0 0 8px;color:var(--gold-deep);font-size:1rem;">🌟 ماذا نتعلم من هذا الحديث؟</h3>
                    <ul style="margin:0;padding-right:20px;">${hadith.lessons.map(l => `<li style="margin-bottom:5px;font-weight:700;">${l}</li>`).join('')}</ul>
                </div>
            ` : ''}

            ${hadith.source ? `
                <div class="toy-card" style="border-color:var(--violet-border);background:var(--violet-soft);">
                    <h3 style="margin:0 0 5px;color:var(--violet-dark);font-size:.94rem;">📚 تخريج الحديث</h3>
                    <p style="margin:0;font-size:.88rem;">${hadith.source}</p>
                </div>
            ` : ''}

            <button type="button" class="candy-btn candy-coral full" id="btnGoMem">الخطوة ٣: هيا نحفظ ونسمّع 🎙️</button>
        `;

        const lp = document.getElementById('btnLearnPoster');
        if (lp) lp.onclick = () => ctxApp.openPoster(hadith.title, ctxApp.assetUrl(hadith.poster));
        document.getElementById('btnGoMem').onclick = () => {
            st.stab = 'memorize';
            renderStationView();
        };
    }

    function renderMemorizeTab(el) {
        const { hadith, ctxApp } = st;
        const tokens = (hadith.paragraphs || []).join(' ').split(/\s+/).filter(Boolean);
        const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;

        el.innerHTML = `
            <div class="toy-card">
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:12px;">
                    <button type="button" class="candy-btn sm ${st.memMode === 'hide' ? '' : 'candy-soft'}" id="btnModeHide">🙈 الإخفاء التدريجي</button>
                    <button type="button" class="candy-btn sm ${st.memMode === 'voice' ? 'candy-coral' : 'candy-soft'}" id="btnModeVoice">🎙️ التسميع الصوتي</button>
                </div>

                ${st.memMode === 'hide' ? `
                    <div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:10px;">
                        <button type="button" class="filter-pill ${st.hidePct === 35 ? 'active' : ''}" data-hpct="35">إخفاء ٣٥٪</button>
                        <button type="button" class="filter-pill ${st.hidePct === 65 ? 'active' : ''}" data-hpct="65">إخفاء ٦٥٪</button>
                        <button type="button" class="filter-pill ${st.hidePct === 100 ? 'active' : ''}" data-hpct="100">إخفاء ١٠٠٪</button>
                        <button type="button" class="filter-pill ${st.firstLetterHint ? 'active' : ''}" id="btnFirstLetter">تلميح أول حرف</button>
                        <button type="button" class="filter-pill" id="btnRevealAll">👁️ كشف الكل</button>
                    </div>
                ` : `
                    <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin-bottom:10px;">
                        ${SpeechRecognition
                            ? `<button type="button" class="candy-btn candy-coral sm" id="btnToggleMic">${st.speechRec ? '⏹️ إيقاف الميكروفون' : '🎙️ ابدأ التسميع الصوتي'}</button>`
                            : `<span style="font-size:.82rem;color:var(--coral-dark);font-weight:800;">التعرف الصوتي المباشر متاح في متصفح Chrome/Edge، ويمكنك استخدام مسجل الصوت أدناه.</span>`
                        }
                        <button type="button" class="candy-btn candy-soft sm" id="btnResetVoice">↺ إعادة</button>
                        <span id="voicePctLbl" style="font-weight:900;color:var(--teal-dark);font-size:.86rem;">التطابق: ${ctxApp.toAr(Math.round((st.spokenSet.size / Math.max(1, tokens.length)) * 100))}%</span>
                    </div>
                `}

                <div class="matn-words" style="font-size:24px;background:var(--subtle-surface);padding:14px;border-radius:18px;">
                    <div class="matn-para">
                        ${tokens.map((tok, i) => {
                            if (st.memMode === 'voice') {
                                const hit = st.spokenSet.has(i);
                                return `<span class="w-chip ${hit ? 'hidden-word revealed' : 'hidden-word'}" data-mtok="${i}">${tok}</span>`;
                            }
                            const hideIt = st.hidePct === 100 || (st.hidePct === 65 ? (i % 3 !== 0) : (i % 3 === 1));
                            const peeked = st.peeked.has(i);
                            const label = (hideIt && !peeked && st.firstLetterHint) ? (tok.charAt(0) + '...') : tok;
                            return `<span class="w-chip ${hideIt && !peeked ? ('hidden-word' + (st.firstLetterHint ? ' first-hint' : '')) : (peeked ? 'hidden-word revealed' : '')}" data-mtok="${i}">${label}</span>`;
                        }).join('')}
                    </div>
                </div>

                <!-- Self Voice Recorder -->
                <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin-top:12px;padding-top:12px;border-top:1px dashed var(--subtle-border);">
                    <button type="button" class="candy-btn candy-sky sm" id="btnSelfRec">${st.isRecordingSelf ? '⏹️ إيقاف التسجيل' : '🔴 سجّل صوتك واسمعه'}</button>
                    ${st.selfAudioUrl ? `<audio controls src="${st.selfAudioUrl}" style="height:36px;flex:1;min-width:180px;"></audio>` : ''}
                </div>

                <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:14px;">
                    <button type="button" class="candy-btn candy-emerald" style="flex:1;" id="btnConfirmMem">✅ أتممت الحفظ والتسميع</button>
                    <button type="button" class="candy-btn candy-gold" id="btnGoQuiz">الخطوة ٤: اختبر ⬅️</button>
                </div>
            </div>
        `;

        document.getElementById('btnModeHide').onclick = () => { st.memMode = 'hide'; renderMemorizeTab(el); };
        document.getElementById('btnModeVoice').onclick = () => { st.memMode = 'voice'; renderMemorizeTab(el); };

        if (st.memMode === 'hide') {
            el.querySelectorAll('[data-hpct]').forEach(b => {
                b.onclick = () => { st.hidePct = Number(b.dataset.hpct); st.peeked.clear(); renderMemorizeTab(el); };
            });
            document.getElementById('btnFirstLetter').onclick = () => { st.firstLetterHint = !st.firstLetterHint; renderMemorizeTab(el); };
            document.getElementById('btnRevealAll').onclick = () => { tokens.forEach((_, i) => st.peeked.add(i)); renderMemorizeTab(el); };
        } else {
            document.getElementById('btnResetVoice').onclick = () => { st.spokenSet.clear(); renderMemorizeTab(el); };
            const micBtn = document.getElementById('btnToggleMic');
            if (micBtn && SpeechRecognition) {
                micBtn.onclick = () => {
                    if (st.speechRec) {
                        try { st.speechRec.stop(); } catch {}
                        st.speechRec = null;
                        renderMemorizeTab(el);
                        return;
                    }
                    const rec = new SpeechRecognition();
                    rec.lang = 'ar-SA';
                    rec.continuous = true;
                    rec.interimResults = true;
                    st.speechRec = rec;
                    const normTokens = tokens.map(ctxApp.normalizeArabic);
                    rec.onresult = (ev) => {
                        let txt = '';
                        for (let i = 0; i < ev.results.length; i++) txt += ' ' + ev.results[i][0].transcript;
                        const heard = new Set(ctxApp.normalizeArabic(txt).split(' ').filter(Boolean));
                        normTokens.forEach((nt, idx) => { if (nt && heard.has(nt)) st.spokenSet.add(idx); });
                        const pct = Math.round((st.spokenSet.size / Math.max(1, tokens.length)) * 100);
                        const lbl = document.getElementById('voicePctLbl');
                        if (lbl) lbl.textContent = `التطابق: ${ctxApp.toAr(pct)}%`;
                        el.querySelectorAll('[data-mtok]').forEach((chip, idx) => {
                            if (st.spokenSet.has(idx)) chip.classList.add('revealed');
                        });
                        if (pct >= 75) {
                            ctxApp.markStep(st.bookId, hadith.id, 'memorized');
                            ctxApp.showToast('ما شاء الله! نجحت في التسميع الصوتي 🎉');
                        }
                    };
                    rec.onerror = () => { st.speechRec = null; ctxApp.showToast('تأكد من السماح للميكروفون في المتصفح'); renderMemorizeTab(el); };
                    rec.start();
                    renderMemorizeTab(el);
                };
            }
        }

        el.querySelectorAll('[data-mtok]').forEach(chip => {
            chip.onclick = () => {
                const i = Number(chip.dataset.mtok);
                if (st.peeked.has(i)) st.peeked.delete(i); else st.peeked.add(i);
                renderMemorizeTab(el);
            };
        });

        document.getElementById('btnSelfRec').onclick = async () => {
            if (st.isRecordingSelf && st.mediaRecorder) {
                st.mediaRecorder.stop();
                st.isRecordingSelf = false;
                return;
            }
            if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
                ctxApp.showToast('متصفحك لا يدعم تسجيل الصوت');
                return;
            }
            try {
                const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
                const chunks = [];
                const mr = new MediaRecorder(stream);
                mr.ondataavailable = (e) => { if (e.data.size > 0) chunks.push(e.data); };
                mr.onstop = () => {
                    stream.getTracks().forEach(t => t.stop());
                    if (st.selfAudioUrl) URL.revokeObjectURL(st.selfAudioUrl);
                    st.selfAudioUrl = URL.createObjectURL(new Blob(chunks, { type: 'audio/webm' }));
                    st.isRecordingSelf = false;
                    renderMemorizeTab(el);
                };
                st.mediaRecorder = mr;
                st.isRecordingSelf = true;
                mr.start();
                renderMemorizeTab(el);
            } catch {
                ctxApp.showToast('يرجى السماح بصلاحية الميكروفون لتسجيل صوتك');
            }
        };

        document.getElementById('btnConfirmMem').onclick = () => {
            ctxApp.markStep(st.bookId, hadith.id, 'memorized');
            ctxApp.showToast('أحسنت يا بطل! تم تسجيل حفظك وتسميعك (+٤٠ نقطة) 🌟');
            renderStationView();
        };
        document.getElementById('btnGoQuiz').onclick = () => { st.stab = 'quiz'; renderStationView(); };
    }

    function seededRng(seed) {
        let s = (seed >>> 0) || 1;
        return () => {
            s = (s * 1664525 + 1013904223) >>> 0;
            return s / 4294967296;
        };
    }

    function seededShuffle(arr, seed) {
        const out = arr.slice();
        const rng = seededRng(seed);
        for (let i = out.length - 1; i > 0; i--) {
            const j = Math.floor(rng() * (i + 1));
            [out[i], out[j]] = [out[j], out[i]];
        }
        return out;
    }

    function sfxCorrect() { if (window.SunnahSFX) window.SunnahSFX.correct(); }
    function sfxWrong() { if (window.SunnahSFX) window.SunnahSFX.wrong(); }
    function sfxSparkle() { if (window.SunnahSFX) window.SunnahSFX.sparkle(); }

    function renderQuizTab(el) {
        const { bookId, hadith, ctxApp } = st;
        const bp = ctxApp.progress.books[bookId] || {};
        const doneHero = (bp.completed || []).includes(hadith.id);
        const donePuzzle = (bp.puzzleSolved || []).includes(hadith.id);
        const doneVocab = (bp.vocabSolved || []).includes(hadith.id);

        const modes = [
            { id: 'hero', label: 'أسئلة النجمة', icon: '❓', done: doneHero, cls: 'candy-coral' },
            { id: 'true_false', label: 'صواب أم خطأ', icon: '☑️', done: false, cls: 'candy-gold' },
            { id: 'fill_blank', label: 'أكمل الفراغ', icon: '✏️', done: false, cls: 'candy-sky' },
            { id: 'puzzle', label: 'رتّب الكلمات', icon: '🧩', done: donePuzzle, cls: '' },
            { id: 'vocab', label: 'وصّل المعاني', icon: '🔗', done: doneVocab, cls: 'candy-violet' }
        ];

        el.innerHTML = `
            <div class="quiz-modes-strip">
                ${modes.map(m => {
                    const active = st.quizMode === m.id;
                    return `<button type="button" class="candy-btn sm ${active ? m.cls : 'candy-soft'}" data-qm="${m.id}">
                        ${m.done && !active ? '✅' : m.icon} ${m.label}
                    </button>`;
                }).join('')}
            </div>
            <div id="quizSubRoot"></div>
        `;

        el.querySelectorAll('[data-qm]').forEach(b => {
            b.onclick = () => { st.quizMode = b.dataset.qm; renderQuizTab(el); ctxApp.notifyEmbedHeight(); };
        });

        const sub = document.getElementById('quizSubRoot');
        if (st.quizMode === 'hero') renderHeroQuiz(sub);
        else if (st.quizMode === 'true_false') renderTrueFalseGame(sub);
        else if (st.quizMode === 'fill_blank') renderFillInBlankGame(sub);
        else if (st.quizMode === 'puzzle') renderWordPuzzle(sub);
        else renderVocabMatch(sub);
    }

    /* ---------- MINI-GAME #1: HERO QUIZ (Exact QuizTab.kt HeroQuizSection) ---------- */
    function renderHeroQuiz(el) {
        const { bookId, hadith, ctxApp } = st;
        const ds = ctxApp.data.datasets[bookId];
        const allHadiths = (ds && ds.hadiths) || [];
        const bp = ctxApp.progress.books[bookId];
        const exs = hadith.exercises || [];
        const isAlreadyDone = bp.completed.includes(hadith.id);
        const solvedCount = st.heroSolved.size;
        const totalQ = exs.length;
        const showBanner = isAlreadyDone || (totalQ > 0 && solvedCount >= totalQ);
        const letters = ['أ', 'ب', 'ج', 'د'];
        const heroName = (ctxApp.progress.studentName || '').trim() || 'بطل السنة';
        const cardThemes = [
            { bg: 'var(--sky-soft)', border: 'var(--sky-accent)' },
            { bg: 'var(--gold-soft)', border: 'var(--gold-border)' },
            { bg: 'var(--violet-soft)', border: 'var(--violet-border)' }
        ];

        if (!totalQ) {
            el.innerHTML = `<div class="toy-card">لا توجد أسئلة لهذا الحديث بعد. جرّب بقية الألعاب بالأعلى!</div>`;
            return;
        }

        const totalBooksH = allHadiths.length || 28;
        const allComplete = bp.completed.length >= totalBooksH;
        const nextHadith = allHadiths.find(h => h.id === hadith.id + 1);

        el.innerHTML = `
            <div class="toy-card">
                <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;margin-bottom:14px;">
                    <div>
                        <h3 style="margin:0;color:var(--coral-deep);font-size:1.05rem;">تحدّي الأبطال لفتح النجمة</h3>
                        <div style="font-size:.82rem;color:var(--story-muted);">أجب على الأسئلة الثلاثة لتفوز بنجمة هذا الحديث!</div>
                    </div>
                    <span class="pill-stat pill-stars">${isAlreadyDone && solvedCount < totalQ ? `${ctxApp.toAr(totalQ)}/${ctxApp.toAr(totalQ)} مكتسبة` : `${ctxApp.toAr(solvedCount)} / ${ctxApp.toAr(totalQ)}`}</span>
                </div>

                <div style="display:flex;flex-direction:column;gap:14px;">
                    ${exs.map((ex, qIdx) => {
                        const th = cardThemes[qIdx % cardThemes.length];
                        const isSolved = st.heroSolved.has(qIdx);
                        const wrongs = st.heroWrongs[qIdx] || [];
                        return `
                            <div class="hq-card" style="background:${th.bg};border-color:${th.border};">
                                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px;">
                                    <span class="hq-badge">التدريب ${ctxApp.toAr(qIdx + 1)}: ${ex.badge || 'فهم'}</span>
                                    <span style="font-size:.76rem;font-weight:900;color:${isSolved ? 'var(--emerald-dark)' : (wrongs.length ? 'var(--coral-dark)' : 'var(--gold-dark)')};">
                                        ${isSolved ? 'أحسنت!' : (wrongs.length ? 'جرّب خياراً آخر' : 'اختر الإجابة')}
                                    </span>
                                </div>
                                <div style="font-size:1rem;font-weight:900;color:var(--story-ink);margin-bottom:10px;">${ex.q}</div>
                                <div style="display:flex;flex-direction:column;gap:8px;">
                                    ${ex.options.map((opt, oIdx) => {
                                        const isRight = isSolved && oIdx === ex.correct;
                                        const isWrong = wrongs.includes(oIdx);
                                        const disabled = isSolved || isWrong;
                                        const cls = isRight ? 'hq-opt right' : (isWrong ? 'hq-opt wrong' : 'hq-opt');
                                        return `
                                            <button type="button" class="${cls}" data-hq="${qIdx}" data-ho="${oIdx}" ${disabled ? 'disabled' : ''}>
                                                <span class="hq-letter">${letters[oIdx] || ctxApp.toAr(oIdx + 1)}</span>
                                                <span style="flex:1;text-align:right;">${opt}</span>
                                            </button>
                                        `;
                                    }).join('')}
                                </div>
                                ${(isSolved || wrongs.length) ? `
                                    <div class="hq-feedback ${isSolved ? 'ok' : 'try'}">
                                        ${isSolved ? `ممتاز يا بطل! ${ex.feedback || ''}` : 'قريبة! راجع «افهم» أو «استمع» ثم جرّب إجابة أخرى.'}
                                    </div>
                                ` : ''}
                            </div>
                        `;
                    }).join('')}
                </div>

                ${showBanner ? `
                    <div class="star-celebration-banner">
                        <div class="star-celeb-icon">⭐</div>
                        <h3 style="margin:6px 0 4px;color:var(--emerald-dark);font-size:1.05rem;">
                            ${hadith.id < totalBooksH ? `أحسنت يا ${heroName}! ربحت نجمة هذه المحطة` : `مبارك يا ${heroName}! وصلت إلى آخر محطة في الحكاية`}
                        </h3>
                        <p style="margin:0 0 12px;font-size:.86rem;font-weight:700;color:var(--story-ink);">
                            ${nextHadith
                                ? `انفتحت المحطة التالية: ${nextHadith.header} «${nextHadith.title}»`
                                : (allComplete ? `أتممت جميع الأحاديث الـ ${ctxApp.toAr(totalBooksH)}! يمكنك الآن فتح الشهادة باسمك.` : `بعض المحطات السابقة بانتظارك على الخريطة لإكمال النجوم الـ ${ctxApp.toAr(totalBooksH)}!`)}
                        </p>
                        <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:center;">
                            <button type="button" class="candy-btn candy-sky sm" id="hqBackMap" style="flex:1;">🗺️ الخريطة</button>
                            ${nextHadith ? `<button type="button" class="candy-btn candy-emerald sm" id="hqNextStation" style="flex:1;">المحطة التالية ⬅️</button>` : ''}
                            ${!nextHadith && allComplete ? `<button type="button" class="candy-btn candy-coral sm" id="hqOpenCert" style="flex:1;">🏆 الشهادة</button>` : ''}
                        </div>
                    </div>
                ` : ''}
            </div>
        `;

        el.querySelectorAll('[data-hq]').forEach(btn => {
            btn.onclick = () => {
                const qIdx = Number(btn.dataset.hq);
                const oIdx = Number(btn.dataset.ho);
                const ex = exs[qIdx];
                if (oIdx === ex.correct) {
                    st.heroSolved.add(qIdx);
                    ctxApp.addPoints(15);
                    if (st.heroSolved.size >= totalQ) {
                        sfxSparkle();
                        ctxApp.markStep(bookId, hadith.id, 'quizCompleted');
                        renderTopBar();
                    } else {
                        sfxCorrect();
                    }
                } else {
                    if (!st.heroWrongs[qIdx]) st.heroWrongs[qIdx] = [];
                    if (!st.heroWrongs[qIdx].includes(oIdx)) st.heroWrongs[qIdx].push(oIdx);
                    sfxWrong();
                }
                renderHeroQuiz(el);
            };
        });

        const backMap = document.getElementById('hqBackMap');
        if (backMap) backMap.onclick = () => { close(true); ctxApp.refreshCurrentView(); };
        const nextBtn = document.getElementById('hqNextStation');
        if (nextBtn && nextHadith) nextBtn.onclick = () => open(bookId, nextHadith, ctxApp);
        const certBtn = document.getElementById('hqOpenCert');
        if (certBtn) certBtn.onclick = () => ctxApp.openCert(bookId);
    }

    /* ---------- MINI-GAME #2: TRUE / FALSE (Exact ExtraGames.kt TrueFalseChallengeGame) ---------- */
    function renderTrueFalseGame(el) {
        const { bookId, hadith, ctxApp } = st;
        const allHadiths = (ctxApp.data.datasets[bookId] && ctxApp.data.datasets[bookId].hadiths) || [];
        const heroName = (ctxApp.progress.studentName || '').trim() || 'بطل السنة';
        const seed = hadith.id * 4099 + st.tfSeed * 131;

        const built = [];
        const lessonsShuf = seededShuffle(hadith.lessons || [], seed + 1);
        if (lessonsShuf.length) {
            built.push({
                statement: `من الدروس التي نتعلّمها من هذا الحديث: «${lessonsShuf[0]}».`,
                isTrue: true,
                explanation: `صحيح! هذه من الفوائد الجميلة التي يعلّمنا إياها «${hadith.title}».`,
                tag: 'فوائد الحديث'
            });
        }
        const ownGh = seededShuffle(hadith.ghareeb || [], seed + 2)[0];
        const otherGhList = seededShuffle(
            allHadiths.filter(h => h.id !== hadith.id).flatMap(h => h.ghareeb || [])
                .filter(g => !ownGh || (g.m !== ownGh.m && g.w !== ownGh.w)),
            seed + 3
        );
        if (ownGh && otherGhList.length) {
            built.push({
                statement: `معنى كلمة «${ownGh.w}» في الحديث هو: «${otherGhList[0].m}».`,
                isTrue: false,
                explanation: `خطأ! المعنى الصحيح لكلمة «${ownGh.w}» هو: «${ownGh.m}».`,
                tag: 'معاني الكلمات'
            });
        }
        const secondGh = (hadith.ghareeb || []).find(g => !ownGh || g.w !== ownGh.w) || ownGh;
        if (secondGh) {
            built.push({
                statement: `كلمة «${secondGh.w}» معناها: «${secondGh.m}».`,
                isTrue: true,
                explanation: `أحسنت! «${secondGh.w}» تعني فعلاً «${secondGh.m}».`,
                tag: 'كنز المفردات'
            });
        }
        const otherH = seededShuffle(allHadiths.filter(h => h.id !== hadith.id), seed + 4)[0];
        if (otherH) {
            built.push({
                statement: `العنوان الرئيسي لهذا الحديث هو: «${otherH.title}».`,
                isTrue: false,
                explanation: `خطأ! عنوان هذا الحديث هو «${hadith.title}» (${hadith.header}).`,
                tag: 'معرفة الحديث'
            });
        }
        const items = seededShuffle(built, seed + 5).slice(0, 4);
        const answeredCount = Object.keys(st.tfAnswers).length;
        const correctCount = items.filter((it, i) => st.tfAnswers[i] === it.isTrue).length;
        const allAnswered = items.length > 0 && answeredCount === items.length;

        el.innerHTML = `
            <div class="toy-card" style="background:var(--gold-soft);border-color:var(--gold-border);">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:12px;">
                    <div>
                        <h3 style="margin:0;color:var(--gold-deep);font-size:1.05rem;">تحدّي صواب أم خطأ؟</h3>
                        <div style="font-size:.82rem;color:var(--story-muted);">اقرأ كل جملة بعناية واختر (صح ✓) أو (خطأ ✗) بسرعة!</div>
                    </div>
                    <button type="button" class="candy-btn candy-soft sm" id="tfRefresh" title="أسئلة جديدة">🔄</button>
                </div>

                <div style="display:flex;flex-direction:column;gap:12px;">
                    ${items.map((item, idx) => {
                        const ans = st.tfAnswers[idx];
                        const isAns = ans !== undefined;
                        const isOk = ans === item.isTrue;
                        return `
                            <div class="hq-card" style="background:var(--surface-white);border-color:${!isAns ? 'var(--gold-border)' : (isOk ? 'var(--emerald-main)' : 'var(--coral-main)')};">
                                <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                                    <span class="hq-badge" style="background:var(--gold-soft);color:var(--gold-deep);border-color:var(--gold-border);">${ctxApp.toAr(idx + 1)} • ${item.tag}</span>
                                    ${isAns ? `<span style="font-size:.76rem;font-weight:900;color:${isOk ? 'var(--emerald-dark)' : 'var(--coral-dark)'};">${isOk ? 'إجابة صحيحة!' : 'تعلّمت معلومة جديدة'}</span>` : ''}
                                </div>
                                <div style="font-size:.96rem;font-weight:800;color:var(--story-ink);margin-bottom:10px;">${item.statement}</div>
                                <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
                                    <button type="button" class="tf-btn ${isAns && item.isTrue ? 'right' : (ans === true && !item.isTrue ? 'wrong' : 'true-idle')}" data-tf="${idx}" data-val="1" ${isAns ? 'disabled' : ''}>✓ صح</button>
                                    <button type="button" class="tf-btn ${isAns && !item.isTrue ? 'right' : (ans === false && item.isTrue ? 'wrong' : 'false-idle')}" data-tf="${idx}" data-val="0" ${isAns ? 'disabled' : ''}>✗ خطأ</button>
                                </div>
                                ${isAns ? `<div class="hq-feedback ${isOk ? 'ok' : 'info'}">${item.explanation}</div>` : ''}
                            </div>
                        `;
                    }).join('')}
                </div>

                ${allAnswered ? `
                    <div class="hq-feedback ok" style="margin-top:12px;font-size:.9rem;">
                        ✨ رائع يا ${heroName}! نتيجتك ${ctxApp.toAr(correctCount)} من ${ctxApp.toAr(items.length)} — اضغط التحديث لجولة جديدة!
                    </div>
                ` : ''}
            </div>
        `;

        document.getElementById('tfRefresh').onclick = () => {
            st.tfSeed++;
            st.tfAnswers = {};
            renderTrueFalseGame(el);
        };
        el.querySelectorAll('[data-tf]').forEach(btn => {
            btn.onclick = () => {
                const idx = Number(btn.dataset.tf);
                const val = btn.dataset.val === '1';
                st.tfAnswers[idx] = val;
                if (val === items[idx].isTrue) { sfxCorrect(); ctxApp.addPoints(10); }
                else sfxWrong();
                renderTrueFalseGame(el);
            };
        });
    }

    /* ---------- MINI-GAME #3: FILL IN THE BLANK (Exact ExtraGames.kt FillInBlankGame) ---------- */
    function renderFillInBlankGame(el) {
        const { bookId, hadith, ctxApp } = st;
        const allHadiths = (ctxApp.data.datasets[bookId] && ctxApp.data.datasets[bookId].hadiths) || [];
        const heroName = (ctxApp.progress.studentName || '').trim() || 'بطل السنة';
        const seed = hadith.id * 6133 + st.fbSeed * 97;
        const words = (hadith.words || []).map(w => w.t);

        if (words.length < 6) {
            el.innerHTML = `<div class="toy-card">هذا الحديث قصير جداً، جرّب لعبة ترتيب الكلمات أو صواب أم خطأ!</div>`;
            return;
        }

        const qStart = Math.max(0, words.findIndex(w => w.includes('«')));
        const candIndices = [];
        for (let i = qStart; i < words.length; i++) {
            if (ctxApp.normalizeArabic(words[i]).length >= 4) candIndices.push(i);
        }
        const shufCands = seededShuffle(candIndices, seed + 1);
        const picked = [];
        for (const idx of shufCands) {
            if (!picked.some(p => Math.abs(p - idx) < 4)) picked.push(idx);
            if (picked.length === 3) break;
        }
        if (!picked.length) picked.push(Math.min(words.length - 1, Math.floor(words.length / 2)));
        picked.sort((a, b) => a - b);

        const seenNorm = new Set();
        const pool = [];
        const addWord = (w) => {
            const n = ctxApp.normalizeArabic(w);
            if (n.length >= 4 && !seenNorm.has(n)) { seenNorm.add(n); pool.push(w); }
        };
        words.forEach(addWord);
        allHadiths.filter(h => h.id !== hadith.id).slice(0, 8).forEach(h => (h.words || []).forEach(w => addWord(w.t)));

        const questions = picked.map((tIdx, qIdx) => {
            const s = Math.max(0, tIdx - 3);
            const e = Math.min(words.length - 1, tIdx + 3);
            const before = tIdx > s ? words.slice(s, tIdx).join(' ') : '';
            const after = tIdx < e ? words.slice(tIdx + 1, e + 1).join(' ') : '';
            const correct = words[tIdx];
            const cNorm = ctxApp.normalizeArabic(correct);
            const dists = seededShuffle(pool.filter(w => ctxApp.normalizeArabic(w) !== cNorm), seed + 10 + qIdx).slice(0, 3);
            return { before, after, correct, options: seededShuffle([correct, ...dists], seed + 40 + qIdx) };
        });

        const solvedCount = Object.keys(st.fbSolved).length;
        const allDone = questions.length > 0 && solvedCount === questions.length;

        el.innerHTML = `
            <div class="toy-card" style="background:var(--sky-soft);border-color:var(--sky-light);">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:12px;">
                    <div>
                        <h3 style="margin:0;color:var(--sky-dark);font-size:1.05rem;">لعبة أكمل الكلمة الناقصة</h3>
                        <div style="font-size:.82rem;color:var(--story-muted);">اختر الكلمة الصحيحة من الحديث لتُكمل الفراغ في كل جملة!</div>
                    </div>
                    <button type="button" class="candy-btn candy-soft sm" id="fbRefresh" title="جمل جديدة">🔄</button>
                </div>

                <div style="display:flex;flex-direction:column;gap:12px;">
                    ${questions.map((q, qIdx) => {
                        const isSolved = !!st.fbSolved[qIdx];
                        const lastWrong = st.fbWrongs[qIdx];
                        return `
                            <div class="hq-card" style="background:var(--surface-white);border-color:${isSolved ? 'var(--emerald-main)' : 'var(--sky-light)'};">
                                <div style="font-size:.76rem;font-weight:900;color:var(--sky-dark);margin-bottom:8px;">الجملة ${ctxApp.toAr(qIdx + 1)}</div>
                                <div class="fb-sentence">
                                    ${q.before ? `<span>... ${q.before}</span>` : ''}
                                    <span class="fb-blank ${isSolved ? 'solved' : ''}">${isSolved ? q.correct : '________'}</span>
                                    ${q.after ? `<span>${q.after} ...</span>` : ''}
                                </div>
                                <div class="fb-opts-grid">
                                    ${q.options.map(opt => {
                                        const isRight = isSolved && opt === q.correct;
                                        const isWrong = !isSolved && lastWrong === opt;
                                        return `<button type="button" class="fb-opt ${isRight ? 'right' : (isWrong ? 'wrong' : '')}" data-fbq="${qIdx}" data-fbw="${opt.replace(/"/g, '&quot;')}" ${isSolved ? 'disabled' : ''}>${opt}</button>`;
                                    }).join('')}
                                </div>
                            </div>
                        `;
                    }).join('')}
                </div>

                ${allDone ? `
                    <div class="hq-feedback ok" style="margin-top:12px;font-size:.9rem;">
                        ✨ ما شاء الله يا ${heroName}! أكملت جميع الفراغات ببراعة — اضغط التحديث لجمل جديدة!
                    </div>
                ` : ''}
            </div>
        `;

        document.getElementById('fbRefresh').onclick = () => {
            st.fbSeed++;
            st.fbSolved = {};
            st.fbWrongs = {};
            renderFillInBlankGame(el);
        };
        el.querySelectorAll('[data-fbq]').forEach(btn => {
            btn.onclick = () => {
                const qIdx = Number(btn.dataset.fbq);
                const opt = btn.dataset.fbw;
                if (opt === questions[qIdx].correct) {
                    st.fbSolved[qIdx] = true;
                    delete st.fbWrongs[qIdx];
                    ctxApp.addPoints(15);
                    if (Object.keys(st.fbSolved).length === questions.length) sfxSparkle(); else sfxCorrect();
                } else {
                    st.fbWrongs[qIdx] = opt;
                    sfxWrong();
                }
                renderFillInBlankGame(el);
            };
        });
    }

    /* ---------- MINI-GAME #4: WORD ORDER PUZZLE (Exact QuizTab.kt WordOrderPuzzleGame) ---------- */
    function renderWordPuzzle(el) {
        const { bookId, hadith, ctxApp } = st;
        const heroName = (ctxApp.progress.studentName || '').trim() || 'بطل السنة';
        const bp = ctxApp.progress.books[bookId] || {};
        const alreadySolved = (bp.puzzleSolved || []).includes(hadith.id);

        const rawWords = (hadith.words || []).map(w => w.t);
        const quoteStart = Math.max(0, rawWords.findIndex(w => w.includes('«')));
        const availLen = Math.max(1, rawWords.length - quoteStart);
        const offset = availLen > 10 ? ((st.puzzleSeed - 1) * 5) % Math.max(1, availLen - 6) : 0;
        const start = Math.min(Math.max(0, rawWords.length - 5), quoteStart + offset);
        const targetWords = rawWords.slice(start, start + Math.min(7, rawWords.length - start));

        const indexed = targetWords.map((w, idx) => ({ idx, w }));
        let scrambled = seededShuffle(indexed, hadith.id * 7919 + st.puzzleSeed * 31);
        if (scrambled.length > 1 && scrambled.every((it, i) => it.idx === i)) scrambled = scrambled.reverse();

        el.innerHTML = `
            <div class="toy-card" style="background:var(--teal-soft);border-color:var(--teal-border);">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:12px;">
                    <div>
                        <h3 style="margin:0;color:var(--teal-dark);font-size:1.05rem;">لعبة ترتيب كلمات الحديث</h3>
                        <div style="font-size:.82rem;color:var(--story-muted);">اضغط على الكلمات المبعثرة بالترتيب الصحيح لتبني جملة الحديث!</div>
                    </div>
                    <button type="button" class="candy-btn candy-soft sm" id="btnPuzReset" title="مقطع جديد">🔄</button>
                </div>

                <div style="background:var(--surface-white);border:2.5px solid ${st.puzzleSolvedNow ? 'var(--emerald-main)' : 'var(--teal-main)'};border-radius:20px;padding:14px;margin-bottom:12px;">
                    <div style="font-size:.76rem;font-weight:900;color:var(--teal-dark);margin-bottom:8px;">
                        الجملة التي جمعتها (${ctxApp.toAr(st.puzzleChosen.length)} / ${ctxApp.toAr(targetWords.length)}):
                    </div>
                    <div class="puzzle-bank">
                        ${st.puzzleChosen.length
                            ? st.puzzleChosen.map(i => `<span class="puzzle-chip placed">${targetWords[i]}</span>`).join('')
                            : `<span style="color:var(--story-muted);font-size:.84rem;">اضغط على أول كلمة صحيحة من البطاقات بالأسفل...</span>`}
                    </div>
                </div>

                <div class="puzzle-bank">
                    ${scrambled.filter(it => !st.puzzleChosen.includes(it.idx)).map(it => `
                        <button type="button" class="puzzle-chip ${st.puzzleWrong === it.idx ? 'wrong-shake' : ''}" data-pick="${it.idx}">${it.w}</button>
                    `).join('')}
                </div>

                ${st.puzzleWrong !== null && !st.puzzleSolvedNow ? `
                    <div style="margin-top:10px;color:var(--coral-dark);font-size:.84rem;font-weight:900;">قريبة يا بطل! فكّر في الكلمة التي تأتي التالية مباشرة في الحديث.</div>
                ` : ''}

                ${(st.puzzleSolvedNow || alreadySolved) ? `
                    <div class="hq-feedback ok" style="margin-top:12px;">
                        ✨ ${st.puzzleSolvedNow ? `رائع يا ${heroName}! رتّبت كلمات الحديث بدقة مذهلة (+٢٥ نقطة)!` : 'أتممت تحدي الترتيب لهذا الحديث من قبل — أحسنت!'}
                    </div>
                ` : ''}
            </div>
        `;

        el.querySelectorAll('[data-pick]').forEach(b => {
            b.onclick = () => {
                const origIdx = Number(b.dataset.pick);
                if (origIdx === st.puzzleChosen.length) {
                    st.puzzleWrong = null;
                    st.puzzleChosen.push(origIdx);
                    if (st.puzzleChosen.length === targetWords.length) {
                        st.puzzleSolvedNow = true;
                        sfxSparkle();
                        ctxApp.markMiniGameSolved(bookId, hadith.id, 'puzzleSolved', 25);
                    } else {
                        sfxCorrect();
                    }
                } else {
                    st.puzzleWrong = origIdx;
                    sfxWrong();
                }
                renderWordPuzzle(el);
            };
        });
        document.getElementById('btnPuzReset').onclick = () => {
            st.puzzleSeed++;
            st.puzzleChosen = [];
            st.puzzleWrong = null;
            st.puzzleSolvedNow = false;
            renderWordPuzzle(el);
        };
    }

    /* ---------- MINI-GAME #5: VOCAB MATCH (Exact QuizTab.kt VocabMatchGame) ---------- */
    function renderVocabMatch(el) {
        const { bookId, hadith, ctxApp } = st;
        const heroName = (ctxApp.progress.studentName || '').trim() || 'بطل السنة';
        const allHadiths = (ctxApp.data.datasets[bookId] && ctxApp.data.datasets[bookId].hadiths) || [];
        const bp = ctxApp.progress.books[bookId] || {};
        const alreadySolved = (bp.vocabSolved || []).includes(hadith.id);

        const pairs = (hadith.ghareeb || []).slice();
        if (pairs.length < 3) {
            const extras = allHadiths.filter(h => h.id !== hadith.id).flatMap(h => h.ghareeb || []);
            for (const ex of extras) {
                if (pairs.length >= 4) break;
                if (!pairs.some(p => p.w === ex.w)) pairs.push(ex);
            }
        }
        const finalPairs = pairs.slice(0, 4);
        const shuffledMeanings = seededShuffle(finalPairs.map((p, idx) => ({ idx, m: p.m })), hadith.id * 3571 + st.vocabSeed * 19);

        el.innerHTML = `
            <div class="toy-card" style="background:var(--violet-soft);border-color:var(--violet-border);">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:12px;">
                    <div>
                        <h3 style="margin:0;color:var(--violet-deep);font-size:1.05rem;">لعبة وصّل الكلمة بمعناها</h3>
                        <div style="font-size:.82rem;color:var(--story-muted);">اختر كلمة من العمود الأول، ثم اضغط على معناها الصحيح!</div>
                    </div>
                    <button type="button" class="candy-btn candy-soft sm" id="btnVocabReset" title="إعادة">🔄</button>
                </div>

                <div style="display:grid;grid-template-columns:.44fr .56fr;gap:10px;align-items:start;">
                    <div>
                        <div style="font-size:.78rem;font-weight:900;color:var(--violet-dark);text-align:center;margin-bottom:6px;">الكلمة</div>
                        ${finalPairs.map((p, i) => `
                            <button type="button" class="option-btn ${st.vocabMatched.has(i) ? 'correct' : (st.vocabSelWord === i ? 'selected' : '')}" style="text-align:center;" data-vw="${i}" ${st.vocabMatched.has(i) ? 'disabled' : ''}>${p.w}</button>
                        `).join('')}
                    </div>
                    <div>
                        <div style="font-size:.78rem;font-weight:900;color:var(--teal-dark);text-align:center;margin-bottom:6px;">المعنى</div>
                        ${shuffledMeanings.map(item => `
                            <button type="button" class="option-btn ${st.vocabMatched.has(item.idx) ? 'correct' : ''}" data-vm="${item.idx}" ${st.vocabMatched.has(item.idx) ? 'disabled' : ''}>${item.m}</button>
                        `).join('')}
                    </div>
                </div>

                ${st.vocabWrong ? `<div style="margin-top:10px;color:var(--coral-dark);font-size:.84rem;font-weight:900;">ليس هذا معناها — جرّب اختياراً آخر 💡</div>` : ''}

                ${(st.vocabSolvedNow || alreadySolved) ? `
                    <div class="hq-feedback ok" style="margin-top:12px;">
                        ✨ ${st.vocabSolvedNow ? `بطل يا ${heroName}! وصّلت جميع المعاني بنجاح (+٢٥ نقطة)!` : 'أتممت توصيل معاني هذا الحديث من قبل — أحسنت!'}
                    </div>
                ` : ''}
            </div>
        `;

        document.getElementById('btnVocabReset').onclick = () => {
            st.vocabSeed++;
            st.vocabSelWord = null;
            st.vocabMatched = new Set();
            st.vocabWrong = false;
            st.vocabSolvedNow = false;
            renderVocabMatch(el);
        };
        el.querySelectorAll('[data-vw]').forEach(b => {
            b.onclick = () => { st.vocabWrong = false; st.vocabSelWord = Number(b.dataset.vw); renderVocabMatch(el); };
        });
        el.querySelectorAll('[data-vm]').forEach(b => {
            b.onclick = () => {
                if (st.vocabSelWord === null) { ctxApp.showToast('اختر الكلمة أولاً ثم معناها 👆'); return; }
                const targetIdx = Number(b.dataset.vm);
                if (targetIdx === st.vocabSelWord) {
                    st.vocabMatched.add(targetIdx);
                    st.vocabSelWord = null;
                    st.vocabWrong = false;
                    if (st.vocabMatched.size === finalPairs.length) {
                        st.vocabSolvedNow = true;
                        sfxSparkle();
                        ctxApp.markMiniGameSolved(bookId, hadith.id, 'vocabSolved', 25);
                    } else {
                        sfxCorrect();
                    }
                } else {
                    st.vocabWrong = true;
                    sfxWrong();
                }
                renderVocabMatch(el);
            };
        });
    }

    function getState() { return st; }

    return { open, close, getState };
})();
