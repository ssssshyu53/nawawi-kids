# نسخة الويب (PHP) لدمج التطبيق في موقع الشيخ أحمد الجوهري (`algohari.com`)

هذه النسخة تعمل مباشرةً على أي استضافة **PHP 7.4 أو PHP 8.x** بدون قواعد بيانات أو Composer، وتشمل جميع مميزات التطبيق:
- **معجم الصغار (٢٨ حديثاً)** و**الأربعين النووية (٤٢ حديثاً)** بتدرّج فتح الكتب والأحاديث.
- الاستماع الصوتي المتزامن كلمة بكلمة مع التشكيل الكامل.
- التسميع الصوتي المباشر + الإخفاء التدريجي + التمارين التفاعلية.
- مسابقة **من سيربح مليون حسنة؟** (١٥ مستوى، ٤ وسائل مساعدة، التجميع بالنقاط) + اختبار مقدمة معجم الصغار.
- **مرسم السنة للتلوين** (٢٨ لوحة لمعجم الصغار + ١٨ لوحة للأربعين النووية) بتقنية التعبئة باللمس والفرشاة وحفظ اللوحة.
- إصدار وتحميل **شهادة إتمام معجم الصغار** و**شهادة الأربعين النووية** باسم الطفل.

---

## طريقة الرفع على `algohari.com`

1. بعد عمل Push على GitHub، افتح تبويب **Actions** أو **Releases** وحمّل ملف **`SunnahKids-PHP-algohari.zip`** (يحتوي تلقائياً على ملفات الـ PHP وكل الصوتيات والصور ولوحات التلوين والخطوط).
2. من لوحة التحكم (cPanel / File Manager)، أنشئ مجلداً باسم `sunnah-kids` داخل `public_html` وفك ضغط الملف داخله.
3. سيصبح التطبيق متاحاً مباشرة على الرابط:
   `https://algohari.com/sunnah-kids/`

---

## طريقة الدمج داخل أي صفحة في موقع `algohari.com` (Embed)

أضف الكود التالي داخل أي صفحة أو مقال في الموقع (أو داخل قالب WordPress / HTML Block):

```html
<iframe
  id="sunnahKidsFrame"
  src="https://algohari.com/sunnah-kids/?embed=1"
  style="width:100%; min-height:850px; border:0; border-radius:20px; overflow:hidden;"
  allow="microphone"
  loading="lazy">
</iframe>
<script>
window.addEventListener('message', function(e) {
  if (e.data && e.data.type === 'SUNNAH_KIDS_HEIGHT') {
    var f = document.getElementById('sunnahKidsFrame');
    if (f) f.style.height = Math.max(850, e.data.height + 24) + 'px';
  }
});
</script>
```

> **ملاحظة:** يمكنك فتح تبويب معيّن مباشرةً عبر الرابط، مثل:
> - `?embed=1&tab=coloring` لفتح مرسم التلوين مباشرة
> - `?embed=1&tab=quiz` لفتح مسابقة من سيربح مليون حسنة مباشرة
> - `?embed=1&tab=stories` لفتح إذاعة الأحاديث مباشرة
