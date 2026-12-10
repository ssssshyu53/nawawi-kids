/**
 * Coloring Studio (مرسم السنة للتلوين) — Tap-to-Fill Flood Fill + Brush + Eraser + Undo + PNG Download
 */
window.SunnahColoring = (function () {
    const PALETTE = [
        '#FF3B30', '#FF9500', '#FFCC00', '#34C759', '#00BFA5', '#0099FF', '#5856D6',
        '#AF52DE', '#FF2D55', '#A26B46', '#F4C29F', '#FFE0BD', '#8E8E93', '#222222'
    ];

    const SIZE = 560;
    let state = {
        bookId: 'mojam_sighar',
        hadithId: 1,
        tool: 'fill', // 'fill' | 'brush' | 'eraser'
        color: '#00BFA5',
        brushSize: 14,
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
        const { data, isBookUnlocked, toAr, showToast } = ctxApp;
        const available = data.coloringAvailable || { mojam_sighar: [], nawawi_40: [] };

        if (!isBookUnlocked(state.bookId)) {
            state.bookId = 'mojam_sighar';
        }
        const ids = available[state.bookId] || [];
        if (!ids.includes(state.hadithId)) {
            state.hadithId = ids[0] || 1;
        }

        const dataset = data.datasets[state.bookId];
        const hadith = (dataset && dataset.hadiths || []).find(h => h.id === state.hadithId);
        const benefitText = hadith
            ? (hadith.lessons && hadith.lessons.length ? hadith.lessons.join(' • ') : hadith.meaning || hadith.title)
            : '';

        const mojamCount = (available.mojam_sighar || []).length;
        const nawawiCount = (available.nawawi_40 || []).length;
        const nawawiUnlocked = isBookUnlocked('nawawi_40');

        container.innerHTML = `
            <div class="section-head">
                <h2>🎨 مرسم السنة للتلوين</h2>
                <span class="section-sub">اختر لوحة حديث ولوّنها باللمس أو الفرشاة وتعلّم فائدتها</span>
            </div>

            <div class="stage-pills" style="margin-bottom:12px;">
                <button class="stage-pill ${state.bookId === 'mojam_sighar' ? 'active' : ''}" data-cbook="mojam_sighar">
                    📘 معجم الصغار (${toAr(mojamCount)} لوحة)
                </button>
                <button class="stage-pill ${state.bookId === 'nawawi_40' ? 'active' : ''}" data-cbook="nawawi_40">
                    ${nawawiUnlocked ? '📕' : '🔒'} الأربعون النووية (${toAr(nawawiCount)} لوحة)
                </button>
            </div>

            <div class="coloring-gallery" id="coloringGallery">
                ${ids.map(id => {
                    const prefix = state.bookId === 'nawawi_40' ? 'n' : 'm';
                    const num = String(id).padStart(2, '0');
                    const h = (dataset && dataset.hadiths || []).find(item => item.id === id);
                    return `
                        <button class="c-thumb ${id === state.hadithId ? 'active' : ''}" data-cid="${id}">
                            <img src="asset.php?f=coloring/${prefix}${num}.webp" alt="لوحة ${id}" loading="lazy">
                            <div>حديث ${toAr(id)}</div>
                            <small style="display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${h ? h.title : ''}</small>
                        </button>
                    `;
                }).join('')}
            </div>

            <div class="coloring-layout">
                <div>
                    <div class="canvas-stage">
                        <canvas id="coloringCanvas" width="${SIZE}" height="${SIZE}"></canvas>
                    </div>
                    ${hadith ? `
                        <div class="info-card" style="margin-top:12px;">
                            <h3>💡 فائدة اللوحة والحديث: ${hadith.title}</h3>
                            <p style="margin:0;">${benefitText}</p>
                        </div>
                    ` : ''}
                </div>

                <div class="coloring-panel">
                    <h3 style="margin:0 0 10px;">أدوات التلوين</h3>
                    <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin-bottom:14px;">
                        <button class="btn btn-sm ${state.tool === 'fill' ? 'btn-primary' : 'btn-outline'}" data-ctool="fill">🪣 تعبئة</button>
                        <button class="btn btn-sm ${state.tool === 'brush' ? 'btn-primary' : 'btn-outline'}" data-ctool="brush">🖌️ فرشاة</button>
                        <button class="btn btn-sm ${state.tool === 'eraser' ? 'btn-primary' : 'btn-outline'}" data-ctool="eraser">🧽 ممحاة</button>
                    </div>

                    <div style="font-size:.86rem;color:var(--ink-muted);">الألوان الزاهية</div>
                    <div class="palette-grid">
                        ${PALETTE.map(hex => `
                            <button class="swatch ${state.color === hex ? 'active' : ''}" data-ccolor="${hex}" style="background:${hex};" aria-label="لون ${hex}"></button>
                        `).join('')}
                    </div>

                    <div style="font-size:.86rem;color:var(--ink-muted);margin-bottom:6px;">حجم الفرشاة</div>
                    <div style="display:flex;gap:8px;margin-bottom:16px;">
                        ${[8, 14, 24].map((sz, idx) => `
                            <button class="btn btn-sm ${state.brushSize === sz ? 'btn-gold' : 'btn-outline'}" data-csize="${sz}">
                                ${idx === 0 ? 'رفيع' : idx === 1 ? 'متوسط' : 'عريض'}
                            </button>
                        `).join('')}
                    </div>

                    <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
                        <button class="btn btn-sm btn-outline" id="btnColorUndo">↩️ تراجع</button>
                        <button class="btn btn-sm btn-outline" id="btnColorClear">🗑️ مسح</button>
                    </div>
                    <button class="btn btn-primary" id="btnColorSave" style="width:100%;margin-top:10px;">⬇️ حفظ اللوحة الملونة (PNG)</button>
                </div>
            </div>
        `;

        container.querySelectorAll('[data-cbook]').forEach(btn => {
            btn.addEventListener('click', () => {
                const target = btn.dataset.cbook;
                if (!isBookUnlocked(target)) {
                    showToast('يفتح تلوين الأربعين النووية بعد إتمام معجم الصغار أو تفعيل وضع المعلم 🔓');
                    return;
                }
                state.bookId = target;
                state.hadithId = (available[target] || [1])[0];
                render(container, ctxApp);
            });
        });

        container.querySelectorAll('[data-cid]').forEach(btn => {
            btn.addEventListener('click', () => {
                state.hadithId = Number(btn.dataset.cid);
                render(container, ctxApp);
            });
        });

        container.querySelectorAll('[data-ctool]').forEach(btn => {
            btn.addEventListener('click', () => {
                state.tool = btn.dataset.ctool;
                renderToolsUI(container);
            });
        });

        container.querySelectorAll('[data-ccolor]').forEach(btn => {
            btn.addEventListener('click', () => {
                state.color = btn.dataset.ccolor;
                if (state.tool === 'eraser') state.tool = 'fill';
                renderToolsUI(container);
            });
        });

        container.querySelectorAll('[data-csize]').forEach(btn => {
            btn.addEventListener('click', () => {
                state.brushSize = Number(btn.dataset.csize);
                renderToolsUI(container);
            });
        });

        setupCanvas(container, ctxApp);
    }

    function renderToolsUI(container) {
        container.querySelectorAll('[data-ctool]').forEach(b => {
            b.className = 'btn btn-sm ' + (b.dataset.ctool === state.tool ? 'btn-primary' : 'btn-outline');
        });
        container.querySelectorAll('[data-ccolor]').forEach(b => {
            b.classList.toggle('active', b.dataset.ccolor === state.color);
        });
        container.querySelectorAll('[data-csize]').forEach(b => {
            b.className = 'btn btn-sm ' + (Number(b.dataset.csize) === state.brushSize ? 'btn-gold' : 'btn-outline');
        });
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

            // Build watertight black-outline mask (lum < 170)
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
            if (Math.abs(tr - fillRgba[0]) < 8 && Math.abs(tg - fillRgba[1]) < 8 && Math.abs(tb - fillRgba[2]) < 8) {
                return;
            }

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
                let rowOffset = y * SIZE;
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
            ctxApp.showToast('تم حفظ لوحتك الملونة بنجاح! 🎨');
        };
    }

    return { render };
})();
