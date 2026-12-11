/**
 * Exact 1:1 4-Slide Interactive Onboarding Tour
 * Mirrors Android OnboardingScreen.kt (Welcome, Listen & Understand, Voice & Games, Hero Profile Setup)
 */
window.SunnahOnboarding = (function () {
    let page = 0;
    let draftName = '';
    let draftAge = '';
    let draftAvatar = 'boy';

    function open(ctxApp) {
        page = 0;
        draftName = ctxApp.progress.studentName || '';
        draftAge = ctxApp.progress.studentAge ? String(ctxApp.progress.studentAge) : '';
        draftAvatar = ctxApp.progress.avatar || 'boy';

        const overlay = document.getElementById('onboardingOverlay');
        if (!overlay) return;
        overlay.hidden = false;
        document.body.classList.add('in-onboarding');
        render(ctxApp);
    }

    function close() {
        const overlay = document.getElementById('onboardingOverlay');
        if (overlay) overlay.hidden = true;
        document.body.classList.remove('in-onboarding');
    }

    function normalizeDigits(raw) {
        return String(raw || '')
            .replace(/[٠-٩]/g, d => String('٠١٢٣٤٥٦٧٨٩'.indexOf(d)))
            .replace(/[۰-۹]/g, d => String('۰۱۲۳۴۵۶۷۸۹'.indexOf(d)))
            .replace(/[^0-9]/g, '')
            .slice(0, 3);
    }

    function renderSlideHtml() {
        if (page === 0) {
            return `
                <div class="ob-slide ob-center">
                    <div class="ob-app-icon-frame">
                        <img src="asset.php?f=covers/icon.png" alt="أيقونة تطبيق السنة النبوية للأطفال">
                    </div>
                    <h1 class="ob-title">مرحباً بك في عالم<br>السنة النبوية للأطفال!</h1>
                    <p class="ob-desc">تطبيق جامع ومتدرّج لحفظ وفهم أحاديث النبي ﷺ بالصوت والصور والألعاب التفاعلية، مع رفيقيك عمر ومريم.</p>

                    <div class="ob-curriculum-card">
                        <div class="ob-curr-head">
                            <span class="ob-curr-icon">📖</span>
                            <div style="text-align:right;flex:1;">
                                <div class="ob-curr-title">منهج السنة المتدرّج للأبطال</div>
                                <div class="ob-curr-sub">نبدأ بالأحاديث القصيرة ثم نرتقي خطوة بخطوة</div>
                            </div>
                        </div>
                        <div class="ob-curr-grid">
                            <div class="ob-step-chip" style="background:var(--emerald-soft);border-color:rgba(14,135,60,.35);">
                                <span class="ob-step-num" style="background:var(--emerald-dark);">١</span>
                                <div>
                                    <div style="font-weight:900;font-size:.86rem;color:var(--story-navy);">معجم الصغار</div>
                                    <div style="font-size:.74rem;font-weight:800;color:var(--emerald-dark);">٢٨ حديثاً قصيراً</div>
                                </div>
                            </div>
                            <div class="ob-step-chip" style="background:var(--teal-soft);border-color:rgba(0,122,107,.35);">
                                <span class="ob-step-num" style="background:var(--teal-dark);">٢</span>
                                <div>
                                    <div style="font-weight:900;font-size:.86rem;color:var(--story-navy);">الأربعون النووية</div>
                                    <div style="font-size:.74rem;font-weight:800;color:var(--teal-dark);">٤٢ حديثاً جامعاً</div>
                                </div>
                            </div>
                        </div>
                        <div class="ob-upcoming-strip">
                            ومسارات قادمة: عمدة الأحكام • رياض الصالحين • جوامع الأخبار
                        </div>
                    </div>
                </div>
            `;
        }

        if (page === 1) {
            return `
                <div class="ob-slide">
                    <div class="ob-hero-banner" style="background:linear-gradient(120deg,var(--teal-dark),var(--teal-main));">
                        <img src="asset.php?f=img/boy_guide.png" alt="عمر" class="ob-banner-avatar">
                        <div>
                            <div style="font-size:.78rem;font-weight:800;color:var(--gold-light);">ادرس، استمع، وطبّق كل يوم</div>
                            <div style="font-size:1.15rem;font-weight:900;color:#fff;margin-top:2px;">استمع للحديث وافهم معناه بسهولة</div>
                        </div>
                    </div>

                    <div class="ob-feature-card" style="border-color:rgba(0,122,107,.28);">
                        <span class="ob-feat-icon" style="background:var(--teal-soft);color:var(--teal-dark);">🎧</span>
                        <div>
                            <div class="ob-feat-title">استماع متزامن كلمة بكلمة وواحة صوتية</div>
                            <div class="ob-feat-desc">استمع لتلاوة أحاديث معجم الصغار والأربعين النووية مع تلوين كل كلمة لحظة نطقها، أو شغّل واحة الاستماع المتواصل.</div>
                        </div>
                    </div>

                    <div class="ob-feature-card" style="border-color:rgba(217,119,6,.28);">
                        <span class="ob-feat-icon" style="background:var(--gold-soft);color:var(--gold-dark);">💡</span>
                        <div>
                            <div class="ob-feat-title">بوسترات مصورة ومعاني الكلمات</div>
                            <div class="ob-feat-desc">لكل حديث بطاقة مصورة جميلة مع شرح مبسّط ومعاني المفردات وفوائد عملية سهلة الحفظ.</div>
                        </div>
                    </div>

                    <div class="ob-feature-card" style="border-color:rgba(14,135,60,.28);">
                        <span class="ob-feat-icon" style="background:var(--emerald-soft);color:var(--emerald-dark);">📅</span>
                        <div>
                            <div class="ob-feat-title">خطة «حفّظ ولدك حديثاً كل يوم»</div>
                            <div class="ob-feat-desc">٧ خطوات عملية يومية للوالدين والطفل: القراءة، التكرار، المراجعة غيباً، وتطبيق أخلاق الحديث.</div>
                        </div>
                    </div>
                </div>
            `;
        }

        if (page === 2) {
            return `
                <div class="ob-slide">
                    <div class="ob-hero-banner" style="background:linear-gradient(120deg,var(--violet-dark),var(--coral-main));">
                        <img src="asset.php?f=img/girl_guide.png" alt="مريم" class="ob-banner-avatar">
                        <div>
                            <div style="font-size:.78rem;font-weight:800;color:var(--gold-light);">سمّع، تسابق، ولوّن!</div>
                            <div style="font-size:1.15rem;font-weight:900;color:#fff;margin-top:2px;">تسميع ذكي، مسابقات، وشهادات باسمك!</div>
                        </div>
                    </div>

                    <div class="ob-feature-card" style="border-color:rgba(100,34,216,.28);">
                        <span class="ob-feat-icon" style="background:var(--violet-soft);color:var(--violet-dark);">🎙️</span>
                        <div>
                            <div class="ob-feat-title">التسميع الفوري بصوتك</div>
                            <div class="ob-feat-desc">اقرأ الحديث غيباً بصوتك لتظهر الكلمات تلقائياً واحدة تلو الأخرى، ويساعدك التطبيق فوراً إذا نسيت كلمة.</div>
                        </div>
                    </div>

                    <div class="ob-feature-card" style="border-color:rgba(216,27,74,.28);">
                        <span class="ob-feat-icon" style="background:var(--coral-soft);color:var(--coral-dark);">🎨</span>
                        <div>
                            <div class="ob-feat-title">مسابقة «من سيربح مليون حسنة؟» والتلوين</div>
                            <div class="ob-feat-desc">تحدَّ نفسك بأكثر من ١٧٠ سؤالاً ممتعاً وألعاب ترتيب الكلمات، واستمتع بمرسم السنة للتلوين الحر.</div>
                        </div>
                    </div>

                    <div class="ob-feature-card" style="border-color:rgba(217,119,6,.28);">
                        <span class="ob-feat-icon" style="background:var(--gold-soft);color:var(--gold-dark);">🏆</span>
                        <div>
                            <div class="ob-feat-title">شهادتا إتمام فاخرتان باسمك</div>
                            <div class="ob-feat-desc">اجمع النجوم والنقاط واحصل على شهادة معجم الصغار وشهادة الأربعين النووية باسمك جاهزة للمشاركة.</div>
                        </div>
                    </div>
                </div>
            `;
        }

        return `
            <div class="ob-slide ob-center">
                <h2 class="ob-title" style="font-size:1.45rem;">جهّز بطاقة البطل</h2>
                <p class="ob-desc">اختر رفيقك المفضل واكتب اسمك وعمرك ليظهر في رحلتك وشهاداتك (يمكنك التعديل لاحقاً في أي وقت).</p>

                <div class="avatar-picker" style="width:100%;margin:10px 0 14px;">
                    <button type="button" class="avatar-choice ${draftAvatar === 'boy' ? 'active' : ''}" data-obavatar="boy">
                        <img src="asset.php?f=img/boy_guide.png" alt="عمر">
                        <span>عمر ${draftAvatar === 'boy' ? '✓' : ''}</span>
                    </button>
                    <button type="button" class="avatar-choice ${draftAvatar === 'girl' ? 'active' : ''}" data-obavatar="girl">
                        <img src="asset.php?f=img/girl_guide.png" alt="مريم">
                        <span>مريم ${draftAvatar === 'girl' ? '✓' : ''}</span>
                    </button>
                </div>

                <div class="toy-card" style="width:100%;text-align:right;">
                    <label style="display:block;font-size:.82rem;font-weight:800;color:var(--story-muted);margin-bottom:5px;" for="obNameInput">اسم البطل (يظهر في الرحلة والشهادات)</label>
                    <input type="text" id="obNameInput" class="search-input" style="width:100%;padding:11px 14px;font-size:.96rem;margin-bottom:12px;"
                           placeholder="مثال: أيمن أو سارة" maxlength="40" value="${draftName.replace(/"/g, '&quot;')}">

                    <label style="display:block;font-size:.82rem;font-weight:800;color:var(--story-muted);margin-bottom:5px;" for="obAgeInput">العمر بالسنوات (اختياري ومفتوح)</label>
                    <input type="text" inputmode="numeric" id="obAgeInput" class="search-input" style="width:100%;padding:11px 14px;font-size:.96rem;"
                           placeholder="اكتب عمرك هنا" maxlength="3" value="${draftAge}">
                </div>
            </div>
        `;
    }

    function render(ctxApp) {
        const overlay = document.getElementById('onboardingOverlay');
        if (!overlay) return;
        const isLast = page === 3;

        overlay.innerHTML = `
            <div class="ob-shell">
                <div class="ob-top-row">
                    <span class="ob-brand-pill">✨ السنة النبوية للأطفال</span>
                    <button type="button" class="ob-skip-btn" id="obSkipBtn">تخطّي</button>
                </div>

                <div class="ob-stage">${renderSlideHtml()}</div>

                <div class="ob-bottom-dock">
                    <div class="ob-dots">
                        ${[0, 1, 2, 3].map(i => `<button type="button" class="ob-dot ${i === page ? 'active' : ''}" data-obdot="${i}" aria-label="الشريحة ${i + 1}"></button>`).join('')}
                    </div>
                    <div class="ob-actions">
                        ${page > 0 ? `<button type="button" class="candy-btn candy-soft" id="obPrevBtn">→ السابق</button>` : ''}
                        <button type="button" class="candy-btn ${isLast ? 'candy-emerald' : 'candy-gold'}" style="flex:1;" id="obNextBtn">
                            ${isLast ? '🚀 ابدأ رحلة السنة!' : 'التالي ←'}
                        </button>
                    </div>
                </div>
            </div>
        `;

        document.getElementById('obSkipBtn').onclick = () => {
            ctxApp.progress.onboardingDone = true;
            ctxApp.saveProgress();
            close();
        };

        overlay.querySelectorAll('[data-obdot]').forEach(dot => {
            dot.onclick = () => { page = Number(dot.dataset.obdot); render(ctxApp); };
        });

        const prevBtn = document.getElementById('obPrevBtn');
        if (prevBtn) prevBtn.onclick = () => { page = Math.max(0, page - 1); render(ctxApp); };

        overlay.querySelectorAll('[data-obavatar]').forEach(btn => {
            btn.onclick = () => { draftAvatar = btn.dataset.obavatar; render(ctxApp); };
        });

        const nameInp = document.getElementById('obNameInput');
        if (nameInp) nameInp.oninput = (e) => { draftName = e.target.value.slice(0, 40); };
        const ageInp = document.getElementById('obAgeInput');
        if (ageInp) ageInp.oninput = (e) => { draftAge = normalizeDigits(e.target.value); e.target.value = draftAge; };

        document.getElementById('obNextBtn').onclick = () => {
            if (!isLast) {
                page++;
                render(ctxApp);
            } else {
                const parsedAge = parseInt(normalizeDigits(draftAge), 10);
                ctxApp.progress.studentName = draftName.trim();
                ctxApp.progress.studentAge = (parsedAge >= 1 && parsedAge <= 120) ? parsedAge : null;
                ctxApp.progress.avatar = draftAvatar;
                ctxApp.progress.onboardingDone = true;
                ctxApp.saveProgress();
                if (window.SunnahSFX) window.SunnahSFX.sparkle();
                close();
                ctxApp.refreshCurrentView();
            }
        };
    }

    return { open, close };
})();
