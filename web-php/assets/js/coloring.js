/**
 * Exact 1:1 Mirror of Android SunnahColoringScreen.kt ("مرسم السنة للتلوين")
 * - Real book cover switcher with sequential lock notice
 * - Illustrated gallery strip (m01..m28 & n01..n18)
 * - Gold Educational Idea & Benefit Card ("فائدة اللوحة والحديث")
 * - "أنهيت" celebration button + Bravo banner + "حفظ" PNG export
 * - Fast Scanline Flood Fill + Smooth Brush + Eraser + Crisp Multiply Outlines + 15-step Undo
 */
window.SunnahColoring = (function () {
    const PALETTE = [
        '#FF476F', '#EF4444', '#FF9800', '#FFD600', '#22C55E', '#00BFA5', '#38BDF8',
        '#2563EB', '#8B5CF6', '#EC4899', '#F6C6A5', '#D49A6A', '#8D5524', '#334155'
    ];

    const SIZE = 512;
    let state = {
        bookId: 'mojam_sighar',
        hadithId: 1,
        tool: 'fill', // 'fill' | 'brush' | 'eraser'
        color: '#FF476F',
        brushSize: 22,
        showBravo: false,
        lockedNotice: '',
        undoStack: [],
        drawing: false,
        lastPt: null,
        lineCanvas: null,
        colorCanvas: null,
        outlineMask: null,
    };

    function hexToRgba(hex) {
        const clean = hex.replace('#', '');
        const num = parseInt(clean, 16);
        return [(num >> 16) & 255, (num >> 8) & 255, num & 255, 255];
    }

    function render(container, ctxApp) {
        const { data, isBookUnlocked, bookUnlockHint, toAr } = ctxApp;
        const available = data.coloringAvailable || { mojam_sighar: [], nawawi_40: [] };
        const availBooks = (data.books || []).filter(b => b.isAvailable);

        if (!isBookUnlocked(state.bookId)) state.bookId = 'mojam_sighar';
        const ids = available[state.bookId] || [];
        if (!ids.includes(state.hadithId)) state.hadithId = ids[0] || 1;

        const dataset = data.datasets[state.bookId];
        const hadith = (dataset && dataset.hadiths || []).find(h => h.id === state.hadithId);
        const benefitText = hadith
            ? ((hadith.lessons && hadith.lessons[0]) || hadith.meaning || 'لوّن واستمتع بتعلّم هذا الحديث النبوي الشريف!')
            : '';

        container.innerHTML = `
            <!-- 1. Header + Share & Celebrate Pills -->
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
                <div>
                    <h2 style="margin:0;font-size:1.12rem;font-weight:900;color:var(--story-navy);">مرسم السنة للتلوين</h2>
                    <div style="font-size:.8rem;color:var(--story-muted);font-weight:700;">لوّن قصص الأحاديث باللمس أو الفرشاة وتعلّم فائدتها</div>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                    <button type="button" class="pill-stat" style="background:var(--violet-soft);border:1.5px solid var(--violet-main);color:var(--violet-dark);cursor:pointer;" id="btnColorToGallery">🖼️ حفظ في معرضي</button>
                    <button type="button" class="pill-stat" style="background:var(--sky-soft);border:1.5px solid var(--sky-accent);color:var(--sky-dark);cursor:pointer;" id="btnColorSave">⬇️ تحميل PNG</button>
                    <button type="button" class="pill-stat pill-stars" style="cursor:pointer;" id="btnColorBravo">✨ أنهيت</button>
                </div>
            </div>

            <!-- Book Switcher with Custom Book Covers -->
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:10px;">
                ${availBooks.map(book => {
                    const unlocked = isBookUnlocked(book.id);
                    const active = state.bookId === book.id && unlocked;
                    const cnt = (available[book.id] || []).length;
                    return `
                        <button type="button" class="book-chip ${active ? 'active' : ''} ${!unlocked ? 'locked' : ''}"
                                data-cbook="${book.id}" style="min-width:0;width:100%;--b-accent:${book.accent};--b-dark:${book.accentDark};">
                            <img src="${book.cover}" alt="${book.title}" class="book-chip-cover" style="width:38px;height:38px;border-radius:10px;">
                            <div style="min-width:0;flex:1;">
                                <div class="book-chip-title">${book.title}</div>
                                <div class="book-chip-sub">${unlocked ? `${toAr(cnt)} لوحة` : '🔒 مغلق مؤقتاً'}</div>
                            </div>
                        </button>
                    `;
                }).join('')}
            </div>

            ${state.lockedNotice ? `<div class="lock-banner">🔒 ${state.lockedNotice}</div>` : ''}

            <!-- 2. Illustrated Coloring Pages Gallery Strip -->
            <div class="coloring-gallery" id="coloringGallery">
                ${ids.map(id => {
                    const prefix = state.bookId === 'nawawi_40' ? 'n' : 'm';
                    const num = String(id).padStart(2, '0');
                    const h = (dataset && dataset.hadiths || []).find(item => item.id === id);
                    return `
                        <button type="button" class="c-thumb ${id === state.hadithId ? 'active' : ''}" data-cid="${id}">
                            <img src="asset.php?f=coloring/${prefix}${num}.webp" alt="لوحة ${id}" loading="lazy">
                            <div style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${toAr(id)}. ${h ? h.title : ''}</div>
                        </button>
                    `;
                }).join('')}
            </div>

            <!-- 3. Educational Idea & Benefit Card ("فائدة اللوحة والحديث") -->
            ${hadith ? `
                <div class="toy-card" style="background:var(--gold-soft);border-color:var(--gold-main);padding:12px;">
                    <div style="display:flex;align-items:center;gap:10px;">
                        <div style="width:38px;height:38px;border-radius:50%;background:var(--gold-main);color:#fff;display:flex;align-items:center;justify-content:center;font-size:1.1rem;flex-shrink:0;">💡</div>
                        <div style="flex:1;">
                            <div style="font-weight:900;font-size:.88rem;color:var(--story-navy);">${hadith.number_ar || ('حديث ' + toAr(hadith.id))}: ${hadith.title}</div>
                            <div style="font-size:.82rem;font-weight:800;color:var(--gold-deep);margin-top:2px;">${benefitText}</div>
                        </div>
                    </div>
                </div>
            ` : ''}

            <!-- Bravo Celebration Banner -->
            <div id="coloringBravoWrap" ${state.showBravo ? '' : 'hidden'}>
                <div class="toy-card" style="background:var(--emerald-soft);border-color:var(--emerald-main);padding:12px;">
                    <div style="display:flex;align-items:center;gap:8px;color:var(--emerald-dark);font-weight:900;font-size:.9rem;">
                        <span style="font-size:1.25rem;">✨</span>
                        <span>ما شاء الله! لوحة رائعة ومليئة بالألوان الجميلة يا فنان السنة!</span>
                    </div>
                </div>
            </div>

            <!-- 4. Desktop Split: Interactive Canvas + Palette Tools -->
            <div class="coloring-studio-grid">
                <div class="toy-card" style="background:#fff;border-color:var(--sky-accent);padding:10px;margin-bottom:0;">
                    <canvas id="coloringCanvas" width="${SIZE}" height="${SIZE}"></canvas>
                </div>

                <div class="toy-card" style="margin-bottom:0;">
                    <div style="font-weight:900;font-size:.9rem;color:var(--story-navy);margin-bottom:8px;">🎨 اختر ألوانك وأدوات الرسم</div>
                    <div class="palette-grid">
                        ${PALETTE.map(hex => `
                            <button type="button" class="swatch ${state.tool !== 'eraser' && state.color === hex ? 'active' : ''}" data-ccolor="${hex}" style="background:${hex};" aria-label="لون ${hex}"></button>
                        `).join('')}
                    </div>

                    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-top:12px;">
                        <div style="display:flex;gap:6px;flex-wrap:wrap;">
                            <button type="button" class="candy-btn sm ${state.tool === 'fill' ? 'candy-violet' : 'candy-soft'}" data-ctool="fill">🪣 تعبئة</button>
                            <button type="button" class="candy-btn sm ${state.tool === 'brush' ? 'candy-sky' : 'candy-soft'}" data-ctool="brush">🖌️ فرشاة</button>
                            <button type="button" class="candy-btn sm ${state.tool === 'eraser' ? 'candy-coral' : 'candy-soft'}" data-ctool="eraser">🧽 ممحاة</button>
                        </div>
                        <div style="display:flex;gap:6px;">
                            <button type="button" class="candy-btn sm candy-soft" id="btnColorUndo" title="تراجع">↩️</button>
                            <button type="button" class="candy-btn sm candy-soft" id="btnColorClear" title="مسح الكل">🗑️</button>
                        </div>
                    </div>

                    <div id="brushSizeRow" style="display:${state.tool === 'fill' ? 'none' : 'flex'};align-items:center;gap:8px;margin-top:10px;padding-top:10px;border-top:1px dashed var(--subtle-border);">
                        <span style="font-size:.8rem;font-weight:900;color:var(--story-muted);">حجم الفرشاة:</span>
                        ${[{ sz: 12, lbl: 'رفيع' }, { sz: 22, lbl: 'متوسط' }, { sz: 36, lbl: 'عريض' }].map(it => `
                            <button type="button" class="filter-pill ${state.brushSize === it.sz ? 'active' : ''}" data-csize="${it.sz}">${it.lbl}</button>
                        `).join('')}
                    </div>
                </div>
            </div>

            <!-- 5. MY ART GALLERY ("معرضي الفني" — Mujtahid-style Framed Kids Art Gallery) -->
            <div class="my-gallery-section" id="myGallerySection"></div>
        `;

        container.querySelectorAll('[data-cbook]').forEach(btn => {
            btn.onclick = () => {
                const target = btn.dataset.cbook;
                if (!isBookUnlocked(target)) {
                    const b = availBooks.find(x => x.id === target);
                    state.lockedNotice = `${b ? b.title : ''}: ${bookUnlockHint(target)}`;
                    render(container, ctxApp);
                    return;
                }
                state.lockedNotice = '';
                state.bookId = target;
                state.hadithId = (available[target] || [1])[0];
                state.showBravo = false;
                render(container, ctxApp);
            };
        });

        container.querySelectorAll('[data-cid]').forEach(btn => {
            btn.onclick = () => {
                state.hadithId = Number(btn.dataset.cid);
                state.showBravo = false;
                render(container, ctxApp);
            };
        });

        document.getElementById('btnColorBravo').onclick = () => {
            state.showBravo = true;
            const bw = document.getElementById('coloringBravoWrap');
            if (bw) bw.hidden = false;
            if (window.SunnahSFX) window.SunnahSFX.sparkle();
        };

        container.querySelectorAll('[data-ctool]').forEach(btn => {
            btn.onclick = () => {
                state.tool = btn.dataset.ctool;
                renderToolsUI(container);
            };
        });

        container.querySelectorAll('[data-ccolor]').forEach(btn => {
            btn.onclick = () => {
                state.color = btn.dataset.ccolor;
                if (state.tool === 'eraser') state.tool = 'fill';
                renderToolsUI(container);
            };
        });

        container.querySelectorAll('[data-csize]').forEach(btn => {
            btn.onclick = () => {
                state.brushSize = Number(btn.dataset.csize);
                renderToolsUI(container);
            };
        });

        setupCanvas(container, ctxApp);
    }

    function renderToolsUI(container) {
        container.querySelectorAll('[data-ctool]').forEach(b => {
            const t = b.dataset.ctool;
            const activeCls = t === 'fill' ? 'candy-violet' : (t === 'brush' ? 'candy-sky' : 'candy-coral');
            b.className = 'candy-btn sm ' + (t === state.tool ? activeCls : 'candy-soft');
        });
        container.querySelectorAll('[data-ccolor]').forEach(b => {
            b.classList.toggle('active', state.tool !== 'eraser' && b.dataset.ccolor === state.color);
        });
        container.querySelectorAll('[data-csize]').forEach(b => {
            b.classList.toggle('active', Number(b.dataset.csize) === state.brushSize);
        });
        const row = container.querySelector('#brushSizeRow');
        if (row) row.style.display = state.tool === 'fill' ? 'none' : 'flex';
    }

    function setupCanvas(container, ctxApp) {
        const display = container.querySelector('#coloringCanvas');
        if (!display) return;
        const dCtx = display.getContext('2d');

        state.lineCanvas = document.createElement('canvas');
        state.lineCanvas.width = SIZE;
        state.lineCanvas.height = SIZE;
        const lCtx = state.lineCanvas.getContext('2d', { willReadFrequently: true });

        state.colorCanvas = document.createElement('canvas');
        state.colorCanvas.width = SIZE;
        state.colorCanvas.height = SIZE;
        const cCtx = state.colorCanvas.getContext('2d', { willReadFrequently: true });
        cCtx.fillStyle = '#FFFFFF';
        cCtx.fillRect(0, 0, SIZE, SIZE);
        state.undoStack = [];
        state.outlineMask = null;

        const prefix = state.bookId === 'nawawi_40' ? 'n' : 'm';
        const num = String(state.hadithId).padStart(2, '0');
        const img = new Image();
        img.crossOrigin = 'anonymous';
        img.onload = () => {
            lCtx.fillStyle = '#FFFFFF';
            lCtx.fillRect(0, 0, SIZE, SIZE);
            const scale = Math.min(SIZE / img.width, SIZE / img.height);
            const w = img.width * scale;
            const h = img.height * scale;
            lCtx.drawImage(img, (SIZE - w) / 2, (SIZE - h) / 2, w, h);

            const px = lCtx.getImageData(0, 0, SIZE, SIZE).data;
            const mask = new Uint8Array(SIZE * SIZE);
            for (let i = 0; i < SIZE * SIZE; i++) {
                const lum = (px[i * 4] * 77 + px[i * 4 + 1] * 150 + px[i * 4 + 2] * 29) >> 8;
                if (lum < 170) mask[i] = 1;
            }
            state.outlineMask = mask;
            composite(dCtx);
        };
        img.src = `asset.php?f=coloring/${prefix}${num}.webp`;

        function pushUndo() {
            state.undoStack.push(cCtx.getImageData(0, 0, SIZE, SIZE));
            if (state.undoStack.length > 15) state.undoStack.shift();
        }

        function composite(targetCtx) {
            targetCtx.globalCompositeOperation = 'source-over';
            targetCtx.fillStyle = '#FFFFFF';
            targetCtx.fillRect(0, 0, SIZE, SIZE);
            targetCtx.drawImage(state.colorCanvas, 0, 0);
            targetCtx.globalCompositeOperation = 'multiply';
            targetCtx.drawImage(state.lineCanvas, 0, 0);
            targetCtx.globalCompositeOperation = 'source-over';
        }

        function getPt(e) {
            const rect = display.getBoundingClientRect();
            const x = Math.floor(((e.clientX - rect.left) / rect.width) * SIZE);
            const y = Math.floor(((e.clientY - rect.top) / rect.height) * SIZE);
            return { x: Math.max(0, Math.min(SIZE - 1, x)), y: Math.max(0, Math.min(SIZE - 1, y)) };
        }

        function floodFill(startX, startY, fillRgba) {
            if (!state.outlineMask) return;
            const idx0 = startY * SIZE + startX;
            if (state.outlineMask[idx0]) return;

            const imgData = cCtx.getImageData(0, 0, SIZE, SIZE);
            const d = imgData.data;
            const tr = d[idx0 * 4], tg = d[idx0 * 4 + 1], tb = d[idx0 * 4 + 2];
            if (Math.abs(tr - fillRgba[0]) < 8 && Math.abs(tg - fillRgba[1]) < 8 && Math.abs(tb - fillRgba[2]) < 8) return;

            pushUndo();
            const visited = new Uint8Array(SIZE * SIZE);
            const stack = [startX, startY];
            const mask = state.outlineMask;

            const matches = (i) => {
                if (mask[i] || visited[i]) return false;
                const p = i * 4;
                return Math.abs(d[p] - tr) <= 36 && Math.abs(d[p + 1] - tg) <= 36 && Math.abs(d[p + 2] - tb) <= 36;
            };

            while (stack.length) {
                const y = stack.pop();
                let x = stack.pop();
                const rowOffset = y * SIZE;
                while (x >= 0 && matches(rowOffset + x)) x--;
                x++;
                let spanAbove = false;
                let spanBelow = false;
                while (x < SIZE && matches(rowOffset + x)) {
                    const idx = rowOffset + x;
                    visited[idx] = 1;
                    const p = idx * 4;
                    d[p] = fillRgba[0];
                    d[p + 1] = fillRgba[1];
                    d[p + 2] = fillRgba[2];
                    d[p + 3] = 255;

                    if (y > 0) {
                        const up = matches(idx - SIZE);
                        if (!spanAbove && up) { stack.push(x, y - 1); spanAbove = true; }
                        else if (spanAbove && !up) spanAbove = false;
                    }
                    if (y < SIZE - 1) {
                        const dn = matches(idx + SIZE);
                        if (!spanBelow && dn) { stack.push(x, y + 1); spanBelow = true; }
                        else if (spanBelow && !dn) spanBelow = false;
                    }
                    x++;
                }
            }
            cCtx.putImageData(imgData, 0, 0);
            composite(dCtx);
        }

        display.onpointerdown = (e) => {
            display.setPointerCapture(e.pointerId);
            const pt = getPt(e);
            state.showBravo = false;
            const bw = document.getElementById('coloringBravoWrap');
            if (bw) bw.hidden = true;
            if (state.tool === 'fill') {
                floodFill(pt.x, pt.y, hexToRgba(state.color));
                return;
            }
            pushUndo();
            state.drawing = true;
            state.lastPt = pt;
            drawStroke(pt, pt);
        };

        display.onpointermove = (e) => {
            if (!state.drawing) return;
            const pt = getPt(e);
            drawStroke(state.lastPt, pt);
            state.lastPt = pt;
        };

        display.onpointerup = () => { state.drawing = false; state.lastPt = null; };
        display.onpointercancel = () => { state.drawing = false; state.lastPt = null; };

        function drawStroke(from, to) {
            cCtx.strokeStyle = state.tool === 'eraser' ? '#FFFFFF' : state.color;
            cCtx.lineWidth = state.brushSize;
            cCtx.lineCap = 'round';
            cCtx.lineJoin = 'round';
            cCtx.beginPath();
            cCtx.moveTo(from.x, from.y);
            cCtx.lineTo(to.x, to.y);
            cCtx.stroke();
            composite(dCtx);
        }

        container.querySelector('#btnColorUndo').onclick = () => {
            if (!state.undoStack.length) return;
            cCtx.putImageData(state.undoStack.pop(), 0, 0);
            composite(dCtx);
        };

        container.querySelector('#btnColorClear').onclick = () => {
            pushUndo();
            cCtx.fillStyle = '#FFFFFF';
            cCtx.fillRect(0, 0, SIZE, SIZE);
            composite(dCtx);
        };

        container.querySelector('#btnColorSave').onclick = () => {
            const link = document.createElement('a');
            link.download = `sunnah-coloring-${prefix}${num}.png`;
            link.href = display.toDataURL('image/png');
            link.click();
            ctxApp.showToast('تم تحميل لوحتك الملونة بنجاح! 🎨');
        };

        const toGalBtn = container.querySelector('#btnColorToGallery');
        if (toGalBtn) {
            toGalBtn.onclick = () => {
                try {
                    const ds = ctxApp.data.datasets[state.bookId];
                    const h = (ds && ds.hadiths || []).find(item => item.id === state.hadithId);
                    const dataUrl = display.toDataURL('image/jpeg', 0.78);
                    if (!Array.isArray(ctxApp.progress.myGallery)) ctxApp.progress.myGallery = [];
                    ctxApp.progress.myGallery.unshift({
                        id: Date.now(),
                        title: h ? `${h.number_ar || ('حديث ' + ctxApp.toAr(h.id))}: ${h.title}` : `لوحة ${ctxApp.toAr(state.hadithId)}`,
                        bookTitle: state.bookId === 'nawawi_40' ? 'الأربعون النووية' : 'معجم الصغار',
                        date: new Date().toLocaleDateString('ar-EG', { month: 'short', day: 'numeric' }),
                        dataUrl
                    });
                    if (ctxApp.progress.myGallery.length > 24) ctxApp.progress.myGallery = ctxApp.progress.myGallery.slice(0, 24);
                    ctxApp.addPoints(30);
                    ctxApp.saveProgress();
                    if (window.SunnahSFX) window.SunnahSFX.sparkle();
                    ctxApp.showToast('تم حفظ لوحتك في «معرضي الفني» (+٣٠ نقطة)! 🖼️✨');
                    renderMyGallery(container, ctxApp);
                } catch {
                    ctxApp.showToast('المساحة ممتلئة قليلاً — احذف لوحة قديمة أو حمّل الصورة كـ PNG');
                }
            };
        }

        renderMyGallery(container, ctxApp);
    }

    function renderMyGallery(container, ctxApp) {
        const host = container.querySelector('#myGallerySection');
        if (!host) return;
        const list = Array.isArray(ctxApp.progress.myGallery) ? ctxApp.progress.myGallery : [];

        host.innerHTML = `
            <div class="row-head" style="margin-top:18px;">
                <h2>🖼️ معرضي الفني (${ctxApp.toAr(list.length)} لوحة محفوظة)</h2>
                <span style="font-size:.78rem;color:var(--story-muted);font-weight:800;">تُحفظ لوحاتك تلقائياً على جهازك للرجوع إليها</span>
            </div>
            ${list.length ? `
                <div class="my-gallery-grid">
                    ${list.map(item => `
                        <div class="gallery-art-card">
                            <img src="${item.dataUrl}" alt="${item.title}" class="gallery-art-img" data-gview="${item.id}" loading="lazy">
                            <div class="gallery-art-meta">
                                <div class="gallery-art-title">${item.title}</div>
                                <div class="gallery-art-sub">${item.bookTitle} • ${item.date}</div>
                                <div class="gallery-art-btns">
                                    <button type="button" class="candy-btn candy-sky sm" data-gview="${item.id}" style="flex:1;min-height:32px;padding:4px 8px;">🔍 عرض</button>
                                    <button type="button" class="candy-btn candy-gold sm" data-gdl="${item.id}" style="min-height:32px;padding:4px 9px;" title="تحميل">⬇️</button>
                                    <button type="button" class="candy-btn candy-soft sm" data-gdel="${item.id}" style="min-height:32px;padding:4px 9px;" title="حذف">🗑️</button>
                                </div>
                            </div>
                        </div>
                    `).join('')}
                </div>
            ` : `
                <div class="toy-card" style="text-align:center;color:var(--story-muted);padding:20px;">
                    <div style="font-size:2rem;margin-bottom:4px;">🎨✨</div>
                    <strong>معرضك الفني ينتظر أول لوحة من إبداعك!</strong>
                    <div style="font-size:.82rem;margin-top:3px;">لوّن أي لوحة بالأعلى ثم اضغط «🖼️ حفظ في معرضي» لتظهر هنا في إطار جميل.</div>
                </div>
            `}
        `;

        host.querySelectorAll('[data-gview]').forEach(el => {
            el.onclick = () => {
                const it = list.find(x => String(x.id) === el.dataset.gview);
                if (it) ctxApp.openPoster(it.title, it.dataUrl);
            };
        });
        host.querySelectorAll('[data-gdl]').forEach(el => {
            el.onclick = () => {
                const it = list.find(x => String(x.id) === el.dataset.gdl);
                if (!it) return;
                const a = document.createElement('a');
                a.download = `my-sunnah-art-${it.id}.jpg`;
                a.href = it.dataUrl;
                a.click();
            };
        });
        host.querySelectorAll('[data-gdel]').forEach(el => {
            el.onclick = () => {
                ctxApp.progress.myGallery = list.filter(x => String(x.id) !== el.dataset.gdel);
                ctxApp.saveProgress();
                renderMyGallery(container, ctxApp);
                ctxApp.showToast('تم حذف اللوحة من المعرض');
            };
        });
        ctxApp.notifyEmbedHeight();
    }

    return { render };
})();
