/**
 * Sunnah Kids Web App (PHP Edition for algohari.com)
 */
(function () {
    const STORAGE_KEY = 'sunnah_kids_algohari_v1';

    let appData = null;
    let currentTab = document.body.dataset.initialTab || 'study';
    let currentStageFilter = 0;
    let searchQuery = '';
    let activeStation = null; // { bookId, hadith, stab, audio, hideRatio, speechRec, spokenSet, quizIdx, quizScore }
    let playlistAudio = null;
    let playlistIndex = 0;

    const defaultProgress = () => ({
        activeBookId: 'mojam_sighar',
        studentName: '',
        avatar: 'boy',
        teacherMode: false,
        darkMode: false,
        points: 0,
        books: {
            mojam_sighar: { completed: [], recited: [], unlockedUpTo: 1 },
            nawawi_40: { completed: [], recited: [], unlockedUpTo: 1 }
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
            return Object.assign(defaultProgress(), parsed, {
                books: Object.assign(defaultProgress().books, parsed.books || {})
            });
        } catch {
            return defaultProgress();
        }
    }

    function saveProgress() {
        try { localStorage.setItem(STORAGE_KEY, JSON.stringify(progress)); } catch {}
        updateHeader();
    }

    function toAr(val) {
        return String(val).replace(/\d/g, d => '٠١٢٣٤٥٦٧٨٩'[d]);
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

    function showToast(msg) {
        const el = document.getElementById('toast');
        el.textContent = msg;
        el.hidden = false;
        clearTimeout(el._t);
        el._t = setTimeout(() => { el.hidden = true; }, 2800);
    }

    function isBookUnlocked(bookId) {
        if (bookId === 'mojam_sighar') return true;
        if (bookId === 'nawawi_40') {
            return progress.teacherMode || (progress.books.mojam_sighar.completed.length >= 28);
        }
        return false;
    }

    function isHadithUnlocked(bookId, hadithId) {
        if (progress.teacherMode) return true;
        const bp = progress.books[bookId] || { completed: [], unlockedUpTo: 1 };
        return hadithId <= bp.unlockedUpTo || bp.completed.includes(hadithId);
    }

    function markHadithDone(bookId, hadithId, isRecited) {
        const bp = progress.books[bookId];
        if (!bp) return;
        let gained = 0;
        if (!bp.completed.includes(hadithId)) {
            bp.completed.push(hadithId);
            gained += 50;
        }
        if (isRecited && !bp.recited.includes(hadithId)) {
            bp.recited.push(hadithId);
            gained += 30;
        }
        const ds = appData.datasets[bookId];
        const total = ds ? ds.hadiths.length : 28;
        if (hadithId + 1 > bp.unlockedUpTo && hadithId < total) {
            bp.unlockedUpTo = hadithId + 1;
        }
        if (gained > 0) progress.points += gained;
        saveProgress();
        renderStudy();
    }

    function addPoints(pts) {
        progress.points += pts;
        saveProgress();
    }

    function assetUrl(path) {
        if (!path) return '';
        return 'asset.php?f=' + encodeURIComponent(path.replace(/^assets\//, ''));
    }

    function updateHeader() {
        document.body.classList.toggle('dark', !!progress.darkMode);
        document.getElementById('hdrName').textContent = progress.studentName.trim() || 'بطل';
        document.getElementById('hdrPoints').textContent = `${toAr(progress.points)} نقطة`;
        document.getElementById('hdrAvatar').src = assetUrl(progress.avatar === 'girl' ? 'img/girl_guide.png' : 'img/boy_guide.png');
        const tBtn = document.getElementById('btnTeacherMode');
        tBtn.classList.toggle('active', !!progress.teacherMode);
        tBtn.textContent = progress.teacherMode ? '🎓' : '🔓';
        document.getElementById('btnTheme').textContent = progress.darkMode ? '☀️' : '🌙';
    }

    function switchTab(tab) {
        currentTab = tab;
        document.querySelectorAll('.tab-panel').forEach(p => { p.hidden = p.id !== `tab-${tab}`; });
        document.querySelectorAll('[data-tab]').forEach(b => { b.classList.toggle('active', b.dataset.tab === tab); });

        const ctx = { data: appData, progress, isBookUnlocked, toAr, addPoints, showToast };
        if (tab === 'study') renderStudy();
        else if (tab === 'quiz') window.SunnahMillionaire.render(document.getElementById('quizArenaRoot'), ctx);
        else if (tab === 'practice') renderPractice();
        else if (tab === 'coloring') window.SunnahColoring.render(document.getElementById('coloringRoot'), ctx);
        else if (tab === 'stories') renderStories();

        notifyEmbedHeight();
    }

    function renderStudy() {
        const bookId = isBookUnlocked(progress.activeBookId) ? progress.activeBookId : 'mojam_sighar';
        progress.activeBookId = bookId;
        const book = appData.books.find(b => b.id === bookId) || appData.books[0];
        const ds = appData.datasets[bookId];
        const bp = progress.books[bookId];
        const completedCount = bp.completed.length;
        const total = ds.hadiths.length;
        const pct = Math.round((completedCount / total) * 100);
        const nextId = Math.min(total, bp.unlockedUpTo || 1);

        document.getElementById('studyHero').innerHTML = `
            <div class="hero-main">
                <span class="hero-kicker">🌟 ${book.badgeLabel} • ${book.author}</span>
                <h2 class="hero-title">${book.title}</h2>
                <p class="hero-sub">${ds.meta.subtitle}</p>
                <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
                <div style="font-size:.85rem;margin-bottom:12px;">أتممت <strong>${toAr(completedCount)}</strong> من <strong>${toAr(total)}</strong> حديثاً (${toAr(pct)}%)</div>
                <div class="hero-actions">
                    <button class="btn btn-gold" id="btnContinueHadith">▶️ أكمل من الحديث ${toAr(nextId)}</button>
                    <button class="btn btn-outline" id="btnHeroCert" style="background:rgba(255,255,255,.18);color:#fff;border-color:rgba(255,255,255,.45);">🏅 شهادة الإتمام</button>
                </div>
            </div>
        `;
        document.getElementById('btnContinueHadith').onclick = () => {
            const h = ds.hadiths.find(x => x.id === nextId) || ds.hadiths[0];
            openStation(bookId, h);
        };
        document.getElementById('btnHeroCert').onclick = () => openCertModal(bookId);

        // Books Shelf
        const shelf = document.getElementById('booksShelf');
        shelf.innerHTML = appData.books.map(b => {
            const unlocked = b.isAvailable && isBookUnlocked(b.id);
            const isActive = b.id === bookId;
            let hint = b.id === 'mojam_sighar'
                ? 'مفتوح للبدء الآن'
                : b.id === 'nawawi_40'
                    ? (unlocked ? 'مفتوح الآن' : `يفتح بعد إتمام معجم الصغار (تبقى ${toAr(Math.max(1, 28 - progress.books.mojam_sighar.completed.length))})`)
                    : 'يفتح تباعاً • قريباً';
            return `
                <article class="book-card ${isActive ? 'active' : ''} ${!unlocked ? 'locked' : ''}" data-book="${b.id}">
                    <div class="book-cover-wrap">
                        <img src="${b.cover}" alt="${b.title}" class="book-cover" loading="lazy">
                        <span class="book-badge">${b.badgeLabel}</span>
                        ${!unlocked ? `<span class="book-lock-tag">🔒 مغلق</span>` : ''}
                    </div>
                    <div class="book-info">
                        <h3 class="book-title">${b.title}</h3>
                        <p class="book-author">${b.author}</p>
                        <div class="book-hint">${hint}</div>
                    </div>
                </article>
            `;
        }).join('');

        shelf.querySelectorAll('[data-book]').forEach(card => {
            card.onclick = () => {
                const bid = card.dataset.book;
                const b = appData.books.find(x => x.id === bid);
                if (!b.isAvailable) {
                    showToast(`كتاب «${b.title}» سيُفتح قريباً بعد إتمام المستويات السابقة 📚`);
                    return;
                }
                if (!isBookUnlocked(bid)) {
                    showToast('أتمم حفظ معجم الصغار أولاً أو فعّل وضع المعلم 🔓 من الأعلى');
                    return;
                }
                progress.activeBookId = bid;
                currentStageFilter = 0;
                saveProgress();
                renderStudy();
            };
        });

        // Stage pills
        const pills = document.getElementById('stagePills');
        pills.innerHTML = `<button class="stage-pill ${currentStageFilter === 0 ? 'active' : ''}" data-stage="0">الكل (${toAr(total)})</button>` +
            ds.meta.stages.map(s => `
                <button class="stage-pill ${currentStageFilter === s.id ? 'active' : ''}" data-stage="${s.id}">${s.title}</button>
            `).join('');
        pills.querySelectorAll('[data-stage]').forEach(btn => {
            btn.onclick = () => {
                currentStageFilter = Number(btn.dataset.stage);
                renderStudy();
            };
        });

        // Hadith cards
        const qNorm = normalizeArabic(searchQuery);
        const filtered = ds.hadiths.filter(h => {
            if (currentStageFilter && h.stage !== currentStageFilter) return false;
            if (qNorm) {
                const hay = normalizeArabic(h.title + ' ' + h.header + ' ' + (h.paragraphs || []).join(' '));
                return hay.includes(qNorm);
            }
            return true;
        });

        const grid = document.getElementById('hadithGrid');
        grid.innerHTML = filtered.map(h => {
            const unlocked = isHadithUnlocked(bookId, h.id);
            const done = bp.completed.includes(h.id);
            const recited = bp.recited.includes(h.id);
            return `
                <article class="hadith-card ${done ? 'done' : ''} ${!unlocked ? 'locked' : ''}" data-hid="${h.id}">
                    <img src="${assetUrl(h.poster)}" alt="${h.title}" class="hadith-thumb" loading="lazy">
                    <div class="hadith-meta">
                        <span class="hadith-num">${h.header}</span>
                        <h3 class="hadith-title">${h.title}</h3>
                        <div class="hadith-stars">
                            ${!unlocked ? '🔒 يُفتح بعد إتمام الحديث السابق' : (done ? '✅ مكتمل' : '⭐ متاح الآن')}
                            ${recited ? ' • 🎙️ مسمّع' : ''}
                        </div>
                    </div>
                </article>
            `;
        }).join('');

        grid.querySelectorAll('[data-hid]').forEach(card => {
            card.onclick = () => {
                const hid = Number(card.dataset.hid);
                if (!isHadithUnlocked(bookId, hid)) {
                    showToast('أتمم الحديث السابق أولاً أو فعّل وضع المعلم 🔓');
                    return;
                }
                const h = ds.hadiths.find(x => x.id === hid);
                openStation(bookId, h);
            };
        });
    }

    /* ================= HADITH INTERACTIVE STATION ================= */
    function openStation(bookId, hadith) {
        stopStationMedia();
        activeStation = {
            bookId,
            hadith,
            stab: 'listen',
            audio: new Audio(assetUrl(hadith.audio)),
            speed: 1,
            repeat: false,
            hideRatio: 0.35,
            speechRec: null,
            spokenSet: new Set(),
            quizIdx: 0,
            quizAnswered: false,
            quizPick: null,
            quizScore: 0,
            quizDone: false
        };

        document.getElementById('stationBadge').textContent = hadith.header;
        document.getElementById('stationTitle').textContent = hadith.title;
        document.getElementById('stationModal').hidden = false;
        renderStationTab('listen');
    }

    function stopStationMedia() {
        if (!activeStation) return;
        if (activeStation.audio) {
            activeStation.audio.pause();
            activeStation.audio.currentTime = 0;
        }
        if (activeStation.speechRec) {
            try { activeStation.speechRec.stop(); } catch {}
        }
    }

    function renderStationTab(stab) {
        activeStation.stab = stab;
        document.querySelectorAll('.stab').forEach(b => b.classList.toggle('active', b.dataset.stab === stab));
        const body = document.getElementById('stationBody');
        const h = activeStation.hadith;

        if (stab === 'listen') {
            const wordsByPara = {};
            (h.words || []).forEach((w, idx) => {
                if (!wordsByPara[w.p]) wordsByPara[w.p] = [];
                wordsByPara[w.p].push({ ...w, idx });
            });
            const paraKeys = Object.keys(wordsByPara).map(Number).sort((a, b) => a - b);

            body.innerHTML = `
                <div class="audio-bar">
                    <div class="audio-controls">
                        <button class="btn btn-gold btn-sm" id="stPlayBtn">▶️ تشغيل</button>
                        <button class="btn btn-sm btn-outline" id="stSpeedBtn">${toAr(activeStation.speed)}x</button>
                        <button class="btn btn-sm ${activeStation.repeat ? 'btn-coral' : 'btn-outline'}" id="stRepeatBtn">🔁 تكرار</button>
                    </div>
                    <div class="audio-progress">
                        <span id="stCurTime">٠:٠٠</span>
                        <input type="range" id="stSeek" min="0" max="100" value="0" step="0.1">
                        <span id="stDurTime">${formatSec(h.duration || 0)}</span>
                    </div>
                </div>
                <div class="hadith-text-card" id="karaokeBox">
                    ${paraKeys.length ? paraKeys.map(p => `
                        <p class="hadith-para">
                            ${wordsByPara[p].map(w => `<span class="k-word" data-widx="${w.idx}" data-s="${w.s}" data-e="${w.e}">${w.t}</span>`).join(' ')}
                        </p>
                    `).join('') : (h.paragraphs || []).map(p => `<p class="hadith-para">${p}</p>`).join('')}
                </div>
                <p style="font-size:.82rem;color:var(--ink-muted);margin-top:8px;">💡 اضغط على أي كلمة في الحديث لسماعها مباشرة من موضعها.</p>
            `;

            const audio = activeStation.audio;
            const playBtn = document.getElementById('stPlayBtn');
            const seek = document.getElementById('stSeek');
            const curLbl = document.getElementById('stCurTime');
            const durLbl = document.getElementById('stDurTime');
            const wordEls = Array.from(body.querySelectorAll('.k-word'));

            audio.playbackRate = activeStation.speed;
            audio.loop = activeStation.repeat;

            const syncHighlight = () => {
                const t = audio.currentTime;
                curLbl.textContent = formatSec(t);
                if (audio.duration) {
                    durLbl.textContent = formatSec(audio.duration);
                    seek.value = (t / audio.duration) * 100;
                }
                wordEls.forEach(el => {
                    const s = parseFloat(el.dataset.s);
                    const e = parseFloat(el.dataset.e);
                    const isActive = t >= s - 0.05 && t <= e + 0.08;
                    el.classList.toggle('active', isActive);
                    el.classList.toggle('spoken', t > e + 0.08);
                });
            };

            audio.ontimeupdate = syncHighlight;
            audio.onended = () => { playBtn.textContent = '▶️ تشغيل'; };

            playBtn.onclick = () => {
                if (audio.paused) { audio.play(); playBtn.textContent = '⏸️ إيقاف'; }
                else { audio.pause(); playBtn.textContent = '▶️ تشغيل'; }
            };
            document.getElementById('stSpeedBtn').onclick = () => {
                const speeds = [0.75, 1, 1.25];
                activeStation.speed = speeds[(speeds.indexOf(activeStation.speed) + 1) % speeds.length];
                audio.playbackRate = activeStation.speed;
                document.getElementById('stSpeedBtn').textContent = `${toAr(activeStation.speed)}x`;
            };
            document.getElementById('stRepeatBtn').onclick = () => {
                activeStation.repeat = !activeStation.repeat;
                audio.loop = activeStation.repeat;
                document.getElementById('stRepeatBtn').className = 'btn btn-sm ' + (activeStation.repeat ? 'btn-coral' : 'btn-outline');
            };
            seek.oninput = () => {
                if (audio.duration) audio.currentTime = (seek.value / 100) * audio.duration;
            };
            wordEls.forEach(el => {
                el.onclick = () => {
                    audio.currentTime = Math.max(0, parseFloat(el.dataset.s));
                    audio.play();
                    playBtn.textContent = '⏸️ إيقاف';
                };
            });
        } else if (stab === 'learn') {
            body.innerHTML = `
                ${h.poster ? `<img src="${assetUrl(h.poster)}" alt="${h.title}" class="poster-img">` : ''}
                ${h.meaning ? `<div class="info-card"><h3>💡 المعنى العام للحديث</h3><p style="margin:0;">${h.meaning}</p></div>` : ''}
                ${(h.ghareeb && h.ghareeb.length) ? `
                    <div class="info-card">
                        <h3>📖 معاني الكلمات</h3>
                        <div class="vocab-grid">
                            ${h.ghareeb.map(g => `<div class="vocab-item"><strong class="vocab-word">${g.w}</strong><span>${g.m}</span></div>`).join('')}
                        </div>
                    </div>
                ` : ''}
                ${(h.lessons && h.lessons.length) ? `
                    <div class="info-card">
                        <h3>🌟 فوائد الحديث</h3>
                        <ul class="lessons-list">${h.lessons.map(l => `<li>${l}</li>`).join('')}</ul>
                    </div>
                ` : ''}
                ${h.source ? `<div class="info-card"><h3>📚 تخريج الحديث</h3><p style="margin:0;">${h.source}</p></div>` : ''}
            `;
        } else if (stab === 'memorize') {
            const fullText = (h.paragraphs || []).join(' ');
            const tokens = fullText.split(/\s+/).filter(Boolean);
            const hideStep = activeStation.hideRatio;
            const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;

            body.innerHTML = `
                <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;justify-content:space-between;margin-bottom:12px;">
                    <div style="display:flex;gap:6px;flex-wrap:wrap;">
                        <button class="btn btn-sm ${hideStep === 0.35 ? 'btn-primary' : 'btn-outline'}" data-hide="0.35">إخفاء ٣٥٪</button>
                        <button class="btn btn-sm ${hideStep === 0.65 ? 'btn-primary' : 'btn-outline'}" data-hide="0.65">إخفاء ٦٥٪</button>
                        <button class="btn btn-sm ${hideStep === 1 ? 'btn-primary' : 'btn-outline'}" data-hide="1">إخفاء كامل</button>
                    </div>
                    <div style="display:flex;gap:8px;">
                        ${SpeechRecognition ? `<button class="btn btn-sm btn-coral" id="btnVoiceRecite">🎙️ تسميع صوتي مباشر</button>` : ''}
                        <button class="btn btn-sm btn-gold" id="btnMarkRecited">✅ أتممت الحفظ</button>
                    </div>
                </div>
                <div id="voiceStatus" style="font-size:.86rem;color:var(--teal-dark);margin-bottom:8px;">اضغط على الكلمات المخفية لكشفها، أو استخدم التسميع الصوتي المباشر.</div>
                <div class="hadith-text-card" id="memBox">
                    ${tokens.map((tok, i) => {
                        const shouldHide = hideStep === 1 || (hideStep >= 0.65 ? (i % 3 !== 0) : (i % 3 === 1));
                        const matched = activeStation.spokenSet.has(i);
                        return `<span class="k-word ${shouldHide && !matched ? 'hidden-word' : ''} ${matched ? 'revealed' : ''}" data-mtok="${i}">${tok}</span>`;
                    }).join(' ')}
                </div>
            `;

            body.querySelectorAll('[data-hide]').forEach(b => {
                b.onclick = () => {
                    activeStation.hideRatio = parseFloat(b.dataset.hide);
                    renderStationTab('memorize');
                };
            });

            body.querySelectorAll('[data-mtok]').forEach(el => {
                el.onclick = () => el.classList.toggle('revealed');
            });

            document.getElementById('btnMarkRecited').onclick = () => {
                markHadithDone(activeStation.bookId, h.id, true);
                showToast('ما شاء الله! تم تسجيل حفظك وتسميعك للحديث (+٨٠ نقطة) 🌟');
            };

            const voiceBtn = document.getElementById('btnVoiceRecite');
            if (voiceBtn && SpeechRecognition) {
                voiceBtn.onclick = () => {
                    if (activeStation.speechRec) {
                        try { activeStation.speechRec.stop(); } catch {}
                        activeStation.speechRec = null;
                        voiceBtn.textContent = '🎙️ تسميع صوتي مباشر';
                        return;
                    }
                    const rec = new SpeechRecognition();
                    rec.lang = 'ar-SA';
                    rec.continuous = true;
                    rec.interimResults = true;
                    activeStation.speechRec = rec;
                    voiceBtn.textContent = '⏹️ إيقاف الميكروفون';
                    document.getElementById('voiceStatus').textContent = '🎙️ أستمع إليك الآن... اقرأ الحديث بصوت واضح!';

                    const normTokens = tokens.map(normalizeArabic);
                    rec.onresult = (ev) => {
                        let transcript = '';
                        for (let i = 0; i < ev.results.length; i++) transcript += ' ' + ev.results[i][0].transcript;
                        const heard = new Set(normalizeArabic(transcript).split(' ').filter(Boolean));
                        let hits = 0;
                        normTokens.forEach((nt, idx) => {
                            if (nt && heard.has(nt)) {
                                activeStation.spokenSet.add(idx);
                                hits++;
                            }
                        });
                        const pct = Math.round((activeStation.spokenSet.size / Math.max(1, tokens.length)) * 100);
                        document.getElementById('voiceStatus').textContent = `🎙️ نسبة التطابق: ${toAr(pct)}%`;
                        body.querySelectorAll('[data-mtok]').forEach((el, idx) => {
                            if (activeStation.spokenSet.has(idx)) {
                                el.classList.remove('hidden-word');
                                el.classList.add('revealed');
                            }
                        });
                        if (pct >= 75) {
                            markHadithDone(activeStation.bookId, h.id, true);
                            showToast('ممتاز! نجحت في التسميع الصوتي للحديث 🎉');
                        }
                    };
                    rec.onerror = () => {
                        document.getElementById('voiceStatus').textContent = 'تأكد من السماح للميكروفون في المتصفح ثم حاول مجدداً.';
                        voiceBtn.textContent = '🎙️ تسميع صوتي مباشر';
                        activeStation.speechRec = null;
                    };
                    rec.start();
                };
            }
        } else if (stab === 'quiz') {
            const exs = h.exercises || [];
            if (!exs.length) {
                body.innerHTML = `<div class="info-card">لا توجد تمارين مضافة لهذا الحديث حالياً.</div>`;
                return;
            }
            if (activeStation.quizDone) {
                body.innerHTML = `
                    <div style="text-align:center;padding:24px;">
                        <div style="font-size:3rem;">🏆</div>
                        <h3>أحسنت يا بطل! أتممت تمارين الحديث</h3>
                        <p>نتيجتك: <strong>${toAr(activeStation.quizScore)} / ${toAr(exs.length)}</strong></p>
                        <button class="btn btn-primary" id="btnStQuizRetry">🔄 إعادة التمارين</button>
                    </div>
                `;
                document.getElementById('btnStQuizRetry').onclick = () => {
                    activeStation.quizIdx = 0;
                    activeStation.quizScore = 0;
                    activeStation.quizAnswered = false;
                    activeStation.quizPick = null;
                    activeStation.quizDone = false;
                    renderStationTab('quiz');
                };
                return;
            }

            const q = exs[activeStation.quizIdx];
            body.innerHTML = `
                <span class="station-badge">${q.badge || 'تمرين'} • ${toAr(activeStation.quizIdx + 1)} / ${toAr(exs.length)}</span>
                <h3 style="margin:10px 0;">${q.q}</h3>
                <div>
                    ${q.options.map((opt, i) => {
                        let cls = 'option-btn';
                        if (activeStation.quizAnswered) {
                            if (i === q.correct) cls += ' correct';
                            else if (i === activeStation.quizPick) cls += ' wrong';
                        }
                        return `<button class="${cls}" data-qopt="${i}" ${activeStation.quizAnswered ? 'disabled' : ''}>${opt}</button>`;
                    }).join('')}
                </div>
                ${activeStation.quizAnswered ? `
                    <div class="info-card" style="margin-top:14px;">
                        <strong>${activeStation.quizPick === q.correct ? '✅ أحسنت! إجابة صحيحة' : '💡 الإجابة الصحيحة:'}</strong>
                        <p style="margin:4px 0 0;">${q.feedback || ''}</p>
                    </div>
                    <button class="btn btn-primary" id="btnStQuizNext" style="margin-top:8px;">
                        ${activeStation.quizIdx + 1 < exs.length ? 'السؤال التالي ⬅️' : 'إنهاء وفتح الحديث التالي 🌟'}
                    </button>
                ` : ''}
            `;

            body.querySelectorAll('[data-qopt]').forEach(btn => {
                btn.onclick = () => {
                    const pick = Number(btn.dataset.qopt);
                    activeStation.quizPick = pick;
                    activeStation.quizAnswered = true;
                    if (pick === q.correct) {
                        activeStation.quizScore++;
                        addPoints(15);
                    }
                    renderStationTab('quiz');
                };
            });

            const nextBtn = document.getElementById('btnStQuizNext');
            if (nextBtn) {
                nextBtn.onclick = () => {
                    if (activeStation.quizIdx + 1 < exs.length) {
                        activeStation.quizIdx++;
                        activeStation.quizAnswered = false;
                        activeStation.quizPick = null;
                    } else {
                        activeStation.quizDone = true;
                        markHadithDone(activeStation.bookId, h.id, false);
                    }
                    renderStationTab('quiz');
                };
            }
        }
    }

    function formatSec(sec) {
        const s = Math.max(0, Math.floor(sec || 0));
        const m = Math.floor(s / 60);
        const r = s % 60;
        return `${toAr(m)}:${toAr(String(r).padStart(2, '0'))}`;
    }

    /* ================= PRACTICE TAB ================= */
    function renderPractice() {
        const root = document.getElementById('practiceRoot');
        root.innerHTML = `
            <div class="hero-card" style="background:linear-gradient(135deg,#10B981 0%,#00BFA5 55%,#0099FF 100%);">
                <div class="hero-main">
                    <span class="hero-kicker">#معجم_الصغار • خطة الوالدين والمعلّم</span>
                    <h2 class="hero-title">احفظ ولدك حديثاً واحداً كل يوم</h2>
                    <p class="hero-sub">٧ خطوات تربوية عملية لغرس محبة السنة النبوية في قلب طفلك كل يوم.</p>
                </div>
            </div>

            <div class="section-head"><h2>📋 خطوات الحفظ اليومية السبع</h2></div>
            ${appData.dailyMethodSteps.map(step => {
                const done = progress.checkedSteps.includes(step.id);
                return `
                    <div class="checklist-item ${done ? 'checked' : ''}" data-step="${step.id}">
                        <div class="check-box">${done ? '✓' : ''}</div>
                        <div>
                            <strong>${toAr(step.id)}. ${step.title}</strong>
                            <div style="font-size:.86rem;opacity:.88;">${step.desc}</div>
                        </div>
                    </div>
                `;
            }).join('')}

            <div class="section-head" style="margin-top:20px;"><h2>🌱 تطبيقي اليومي لأخلاق السنة</h2></div>
            ${appData.dailyDeeds.map(deed => {
                const done = progress.checkedDeeds.includes(deed.id);
                return `
                    <div class="checklist-item ${done ? 'checked' : ''}" data-deed="${deed.id}">
                        <div class="check-box">${done ? '✓' : ''}</div>
                        <div style="flex:1;">
                            <strong>${deed.title}</strong>
                            <span style="float:left;color:var(--amber-dark);font-size:.84rem;">+${toAr(deed.points)} نقطة</span>
                        </div>
                    </div>
                `;
            }).join('')}
        `;

        root.querySelectorAll('[data-step]').forEach(el => {
            el.onclick = () => {
                const id = Number(el.dataset.step);
                if (progress.checkedSteps.includes(id)) progress.checkedSteps = progress.checkedSteps.filter(x => x !== id);
                else progress.checkedSteps.push(id);
                saveProgress();
                renderPractice();
            };
        });
        root.querySelectorAll('[data-deed]').forEach(el => {
            el.onclick = () => {
                const id = Number(el.dataset.deed);
                const deed = appData.dailyDeeds.find(d => d.id === id);
                if (progress.checkedDeeds.includes(id)) {
                    progress.checkedDeeds = progress.checkedDeeds.filter(x => x !== id);
                } else {
                    progress.checkedDeeds.push(id);
                    addPoints(deed.points);
                    showToast(`بارك الله فيك! (+${toAr(deed.points)} نقطة) 🌟`);
                }
                saveProgress();
                renderPractice();
            };
        });
    }

    /* ================= STORIES / AUDIO PLAYLIST TAB ================= */
    function renderStories() {
        const bookId = isBookUnlocked(progress.activeBookId) ? progress.activeBookId : 'mojam_sighar';
        const ds = appData.datasets[bookId];
        const list = ds.hadiths || [];
        if (playlistIndex >= list.length) playlistIndex = 0;
        const cur = list[playlistIndex];

        const root = document.getElementById('storiesRoot');
        root.innerHTML = `
            <div class="hero-card" style="background:linear-gradient(135deg,#7C4DFF 0%,#0099FF 100%);">
                <div class="hero-main">
                    <span class="hero-kicker">🎧 إذاعة السنة النبوية — ${ds.meta.title}</span>
                    <h2 class="hero-title">${cur.header}: ${cur.title}</h2>
                    <p class="hero-sub">${(cur.paragraphs || [])[0] || ''}</p>
                    <div class="hero-actions">
                        <button class="btn btn-gold" id="plPrev">⏮️ السابق</button>
                        <button class="btn btn-primary" id="plPlay">${playlistAudio && !playlistAudio.paused ? '⏸️ إيقاف' : '▶️ استمع الآن'}</button>
                        <button class="btn btn-gold" id="plNext">⏭️ التالي</button>
                    </div>
                </div>
            </div>

            <div class="hadith-grid">
                ${list.map((h, i) => `
                    <article class="hadith-card ${i === playlistIndex ? 'done' : ''}" data-plidx="${i}">
                        <img src="${assetUrl(h.poster)}" alt="${h.title}" class="hadith-thumb" loading="lazy">
                        <div class="hadith-meta">
                            <span class="hadith-num">${h.header}</span>
                            <h3 class="hadith-title">${h.title}</h3>
                            <div class="hadith-stars">⏱️ ${formatSec(h.duration)}</div>
                        </div>
                    </article>
                `).join('')}
            </div>
        `;

        const playIdx = (i) => {
            playlistIndex = (i + list.length) % list.length;
            if (playlistAudio) playlistAudio.pause();
            playlistAudio = new Audio(assetUrl(list[playlistIndex].audio));
            playlistAudio.onended = () => playIdx(playlistIndex + 1);
            playlistAudio.play();
            renderStories();
        };

        document.getElementById('plPrev').onclick = () => playIdx(playlistIndex - 1);
        document.getElementById('plNext').onclick = () => playIdx(playlistIndex + 1);
        document.getElementById('plPlay').onclick = () => {
            if (!playlistAudio || playlistAudio.src.indexOf(encodeURIComponent(cur.audio.replace(/^assets\//, ''))) === -1) {
                playIdx(playlistIndex);
            } else if (playlistAudio.paused) {
                playlistAudio.play();
                renderStories();
            } else {
                playlistAudio.pause();
                renderStories();
            }
        };
        root.querySelectorAll('[data-plidx]').forEach(c => {
            c.onclick = () => playIdx(Number(c.dataset.plidx));
        });
    }

    /* ================= CERTIFICATE GENERATOR ================= */
    let certBookId = 'mojam_sighar';

    function openCertModal(bookId) {
        certBookId = bookId || progress.activeBookId || 'mojam_sighar';
        document.getElementById('certModal').hidden = false;
        drawCertificate();
    }

    function drawCertificate() {
        const canvas = document.getElementById('certCanvas');
        const ctx = canvas.getContext('2d');
        const isMojam = certBookId === 'mojam_sighar';
        document.getElementById('certBookMojam').className = 'btn btn-sm ' + (isMojam ? 'btn-primary' : 'btn-outline');
        document.getElementById('certBookNawawi').className = 'btn btn-sm ' + (!isMojam ? 'btn-primary' : 'btn-outline');

        const img = new Image();
        img.crossOrigin = 'anonymous';
        img.onload = () => {
            canvas.width = img.width;
            canvas.height = img.height;
            ctx.drawImage(img, 0, 0);

            const name = progress.studentName.trim() || 'البطل الصغير';
            const today = new Date().toLocaleDateString('ar-EG', { year: 'numeric', month: 'long', day: 'numeric' });

            ctx.textAlign = 'center';
            ctx.fillStyle = '#162B3A';
            ctx.font = `bold ${Math.round(canvas.width * 0.042)}px CairoCustom, Cairo, sans-serif`;
            const nameY = isMojam ? canvas.height * 0.315 : canvas.height * 0.455;
            ctx.fillText(name, canvas.width * 0.5, nameY);

            ctx.font = `bold ${Math.round(canvas.width * 0.022)}px CairoCustom, Cairo, sans-serif`;
            ctx.fillStyle = '#334E68';
            if (isMojam) {
                ctx.fillText(today, canvas.width * 0.28, canvas.height * 0.915);
            } else {
                ctx.fillText(today, canvas.width * 0.5, canvas.height * 0.86);
            }
        };
        img.src = isMojam ? 'asset.php?f=certificate_mojam.jpg' : 'asset.php?f=certificate_template.png';
    }

    /* ================= EMBED IFRAME AUTO-HEIGHT ================= */
    function notifyEmbedHeight() {
        if (!document.body.classList.contains('is-embed')) return;
        try {
            window.parent.postMessage({
                type: 'SUNNAH_KIDS_HEIGHT',
                height: document.documentElement.scrollHeight
            }, '*');
        } catch {}
    }

    /* ================= INIT & EVENTS ================= */
    async function init() {
        updateHeader();

        document.querySelectorAll('[data-tab]').forEach(btn => {
            btn.addEventListener('click', () => switchTab(btn.dataset.tab));
        });

        document.getElementById('hadithSearch').addEventListener('input', (e) => {
            searchQuery = e.target.value;
            renderStudy();
        });

        document.getElementById('btnTheme').onclick = () => {
            progress.darkMode = !progress.darkMode;
            saveProgress();
        };

        document.getElementById('btnTeacherMode').onclick = () => {
            progress.teacherMode = !progress.teacherMode;
            saveProgress();
            showToast(progress.teacherMode ? '🎓 تم تفعيل وضع المعلم — جميع الكتب والأحاديث مفتوحة للمراجعة' : '🔒 تم العودة لوضع الطالب التدرجي');
            switchTab(currentTab);
        };

        document.getElementById('closeStation').onclick = () => {
            stopStationMedia();
            document.getElementById('stationModal').hidden = true;
        };
        document.querySelectorAll('.stab').forEach(btn => {
            btn.onclick = () => renderStationTab(btn.dataset.stab);
        });

        // Profile modal
        document.getElementById('btnProfile').onclick = () => {
            document.getElementById('inputStudentName').value = progress.studentName;
            document.querySelectorAll('.avatar-option').forEach(b => b.classList.toggle('active', b.dataset.avatar === progress.avatar));
            document.getElementById('profileStats').innerHTML = `
                <div class="stat-box"><strong>${toAr(progress.books.mojam_sighar.completed.length)}/٢٨</strong><small>معجم الصغار</small></div>
                <div class="stat-box"><strong>${toAr(progress.books.nawawi_40.completed.length)}/٤٢</strong><small>الأربعون</small></div>
                <div class="stat-box"><strong>${toAr(progress.points)}</strong><small>النقاط</small></div>
            `;
            document.getElementById('profileModal').hidden = false;
        };
        document.getElementById('closeProfile').onclick = () => { document.getElementById('profileModal').hidden = true; };
        document.querySelectorAll('.avatar-option').forEach(b => {
            b.onclick = () => {
                progress.avatar = b.dataset.avatar;
                document.querySelectorAll('.avatar-option').forEach(x => x.classList.toggle('active', x === b));
            };
        });
        document.getElementById('saveProfileBtn').onclick = () => {
            progress.studentName = document.getElementById('inputStudentName').value.trim();
            saveProgress();
            document.getElementById('profileModal').hidden = true;
            showToast('تم حفظ بطاقة البطل بنجاح 🌟');
        };
        document.getElementById('openCertBtn').onclick = () => {
            document.getElementById('profileModal').hidden = true;
            openCertModal(progress.activeBookId);
        };

        // Certificate modal
        document.getElementById('closeCert').onclick = () => { document.getElementById('certModal').hidden = true; };
        document.getElementById('certBookMojam').onclick = () => { certBookId = 'mojam_sighar'; drawCertificate(); };
        document.getElementById('certBookNawawi').onclick = () => { certBookId = 'nawawi_40'; drawCertificate(); };
        document.getElementById('downloadCertBtn').onclick = () => {
            const canvas = document.getElementById('certCanvas');
            const a = document.createElement('a');
            a.download = `sunnah-certificate-${certBookId}.png`;
            a.href = canvas.toDataURL('image/png');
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
            if (initBook && isBookUnlocked(initBook)) {
                progress.activeBookId = initBook;
            }
            switchTab(currentTab);
            new ResizeObserver(notifyEmbedHeight).observe(document.body);
        } catch (err) {
            document.getElementById('loadingBox').innerHTML = `<p>تعذر تحميل البيانات. تأكد من تشغيل المشروع على خادم PHP.</p>`;
        }
    }

    init();
})();
