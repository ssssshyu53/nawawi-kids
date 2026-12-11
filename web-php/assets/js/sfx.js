/**
 * Cheerful Storybook Sound Effects Engine (Web Audio API)
 * Mirrors Android SoundEffects.kt (correct chime, gentle wrong buzz, sparkle fanfare)
 */
window.SunnahSFX = (function () {
    let audioCtx = null;

    function ctx() {
        try {
            const C = window.AudioContext || window.webkitAudioContext;
            if (!C) return null;
            if (!audioCtx) audioCtx = new C();
            if (audioCtx.state === 'suspended') audioCtx.resume().catch(() => {});
            return audioCtx;
        } catch {
            return null;
        }
    }

    function playTone(freq, startOffset, duration, type = 'sine', gainPeak = 0.14) {
        const c = ctx();
        if (!c) return;
        const now = c.currentTime + startOffset;
        const osc = c.createOscillator();
        const gain = c.createGain();
        osc.type = type;
        osc.frequency.setValueAtTime(freq, now);
        gain.gain.setValueAtTime(0.0001, now);
        gain.gain.exponentialRampToValueAtTime(gainPeak, now + 0.018);
        gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);
        osc.connect(gain);
        gain.connect(c.destination);
        osc.start(now);
        osc.stop(now + duration + 0.02);
    }

    return {
        correct() {
            playTone(587.33, 0.0, 0.14, 'triangle', 0.14); // D5
            playTone(880.0, 0.09, 0.22, 'triangle', 0.16); // A5
        },
        wrong() {
            playTone(250, 0.0, 0.16, 'sawtooth', 0.07);
            playTone(210, 0.12, 0.20, 'sawtooth', 0.07);
        },
        sparkle() {
            [523.25, 659.25, 783.99, 1046.5].forEach((f, i) => {
                playTone(f, i * 0.08, 0.24, 'triangle', 0.13);
            });
        },
        tap() {
            playTone(620, 0.0, 0.05, 'sine', 0.06);
        }
    };
})();
