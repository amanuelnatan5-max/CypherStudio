(() => {
  'use strict';
  if (window.__p365V24) return;
  window.__p365V24 = true;

  const $p = (id) => document.getElementById(id);
  const esc = (value) => String(value == null ? '' : value).replace(/[&<>"']/g, (ch) => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch]));
  const s = data.settings;
  if (s.musicEnabled === undefined) s.musicEnabled = true;
  if (s.musicVolume === undefined) s.musicVolume = 0.16;
  if (s.coachEnabled === undefined) s.coachEnabled = true;
  if (s.coachVolume === undefined) s.coachVolume = 0.88;
  if (s.coachRate === undefined) s.coachRate = 0.94;
  if (s.coachVoiceURI === undefined) s.coachVoiceURI = '';
  if (!data.achievements) data.achievements = {};
  saveData();

  const css = [
    '.workout-window{width:min(1380px,96vw)!important;max-height:96vh!important;padding:22px!important;background:radial-gradient(900px 450px at 65% 0%,rgba(181,229,45,.07),transparent 60%),linear-gradient(145deg,#121711,#090c09)!important;border-color:rgba(181,229,45,.24)!important}',
    '.p365-session-head{display:flex;justify-content:space-between;align-items:center;gap:14px;margin-bottom:13px}',
    '.p365-session-head .eyebrow{font-size:10px}.p365-session-clock{font-size:11px;color:var(--accent);font-weight:850;letter-spacing:.08em;font-variant-numeric:tabular-nums}',
    '.p365-stage-grid{display:grid;grid-template-columns:minmax(0,1.35fr) minmax(310px,.65fr);gap:14px;align-items:stretch}',
    '.p365-demo-card,.p365-control-card,.p365-next-card{border:1px solid var(--line);border-radius:17px;background:linear-gradient(145deg,#141a12,#0c100b);overflow:hidden}',
    '.p365-demo-card{min-height:470px;position:relative;display:flex;flex-direction:column}',
    '.p365-demo-header{display:flex;justify-content:space-between;align-items:center;padding:16px 18px 8px;gap:12px}',
    '.p365-demo-kicker{font-size:9px;font-weight:850;letter-spacing:.18em;color:var(--accent)}',
    '.p365-live-pill{font-size:9px;color:#c3d4b4;border:1px solid rgba(181,229,45,.2);padding:5px 9px;border-radius:99px;display:flex;align-items:center;gap:7px}',
    '.p365-live-dot{width:6px;height:6px;background:var(--accent);border-radius:50%;box-shadow:0 0 12px rgba(181,229,45,.7);animation:p365-pulse 1.5s ease-in-out infinite}',
    '.p365-demo-canvas{position:relative;flex:1;min-height:340px;display:grid;place-items:center;overflow:hidden;background:radial-gradient(ellipse at 50% 82%,rgba(181,229,45,.12),transparent 46%),radial-gradient(ellipse at 50% 45%,rgba(185,206,163,.06),transparent 55%)}',
    '.p365-demo-canvas:before{content:"";position:absolute;width:70%;height:1px;bottom:13%;background:linear-gradient(90deg,transparent,rgba(181,229,45,.4),transparent);box-shadow:0 0 22px rgba(181,229,45,.18)}',
    '.p365-demo-canvas:after{content:"";position:absolute;width:56%;height:34%;bottom:2%;background:radial-gradient(ellipse,rgba(181,229,45,.11),transparent 70%);pointer-events:none}',
    '.p365-demo-svg{width:min(88%,690px);height:auto;max-height:390px;position:relative;z-index:1;overflow:visible;filter:drop-shadow(0 18px 25px rgba(0,0,0,.25))}',
    '.p365-person-line{fill:none;stroke:#dce5d4;stroke-width:19;stroke-linecap:round;stroke-linejoin:round}',
    '.p365-person-fine{fill:none;stroke:#9eae94;stroke-width:7;stroke-linecap:round;stroke-linejoin:round}',
    '.p365-person-muscle{fill:none;stroke:#b5e52d;stroke-width:8;stroke-linecap:round;stroke-linejoin:round;filter:drop-shadow(0 0 8px rgba(181,229,45,.65))}',
    '.p365-joint{fill:#b5e52d;stroke:#18200e;stroke-width:3}',
    '.p365-head{fill:#dce5d4;stroke:#b5e52d;stroke-width:3}',
    '.p365-pose{transform-box:fill-box;transform-origin:center;animation-duration:2.8s;animation-timing-function:cubic-bezier(.45,0,.55,1);animation-iteration-count:infinite}',
    '.p365-pose-a{animation-name:p365-pose-a}.p365-pose-b{animation-name:p365-pose-b}',
    '@keyframes p365-pose-a{0%,42%,100%{opacity:1}48%,92%{opacity:0}}@keyframes p365-pose-b{0%,42%,100%{opacity:0}48%,92%{opacity:1}}',
    '.p365-motion-label{position:absolute;left:18px;bottom:17px;z-index:2;font-size:9px;letter-spacing:.14em;color:#9aa68e;font-weight:800;text-transform:uppercase}',
    '.p365-demo-footer{display:flex;justify-content:space-between;gap:12px;padding:13px 18px;border-top:1px solid rgba(255,255,255,.055);font-size:10px;color:var(--muted)}',
    '.p365-demo-footer strong{color:#e7eddf;font-weight:750}',
    '.p365-right-stack{display:grid;grid-template-rows:1fr auto;gap:12px;min-height:470px}',
    '.p365-control-card{padding:20px;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center}',
    '.p365-current-name{font-size:clamp(24px,2.5vw,36px);font-weight:850;letter-spacing:-.05em;margin:10px 0 4px;text-align:center}',
    '.p365-current-meta{color:var(--muted);font-size:11px;text-align:center}',
    '.p365-set-chip{margin-top:15px;border:1px solid rgba(181,229,45,.34);background:rgba(181,229,45,.075);color:#d9f29a;border-radius:99px;padding:7px 13px;font-size:10px;font-weight:850;letter-spacing:.08em}',
    '.p365-timer-ring{--ring-fill:100%;width:210px;height:210px;border-radius:50%;margin:20px auto 15px;padding:11px;background:conic-gradient(var(--accent) var(--ring-fill),rgba(255,255,255,.08) 0);box-shadow:0 0 34px rgba(181,229,45,.07)}',
    '.p365-timer-core{height:100%;width:100%;border-radius:50%;background:radial-gradient(circle at 50% 25%,#1c2418,#0b0e0a 70%);display:flex;flex-direction:column;align-items:center;justify-content:center;border:1px solid rgba(255,255,255,.06)}',
    '.p365-timer-core #set-timer-value{font-size:clamp(48px,5.7vw,68px);font-weight:900;letter-spacing:-.075em;font-variant-numeric:tabular-nums;color:var(--accent);line-height:1}',
    '.p365-timer-caption{font-size:9px;color:var(--muted);letter-spacing:.16em;font-weight:850;margin-top:7px}',
    '.p365-timer-bar{width:100%;height:5px;border-radius:99px;background:#242b20;overflow:hidden;margin:3px 0 14px}.p365-timer-bar i{display:block;width:100%;height:100%;background:linear-gradient(90deg,#8ebd24,#d4f16a);transition:width .2s linear}',
    '.p365-progress-note{display:flex;justify-content:space-between;width:100%;gap:10px;color:var(--muted);font-size:10px;margin-top:4px}',
    '.p365-next-card{padding:15px 17px;display:grid;grid-template-columns:44px 1fr auto;align-items:center;gap:12px;min-height:92px}',
    '.p365-next-icon{width:42px;height:42px;border-radius:12px;background:rgba(181,229,45,.1);display:grid;place-items:center;color:var(--accent);font-size:18px;font-weight:850}',
    '.p365-next-kicker{font-size:8px;color:var(--accent);letter-spacing:.15em;font-weight:850}.p365-next-name{font-size:13px;font-weight:800;margin-top:4px}.p365-next-sub{font-size:9px;color:var(--muted);margin-top:3px}',
    '.p365-next-time{font-size:11px;color:#d6e0ce;font-weight:800;font-variant-numeric:tabular-nums}',
    '.p365-session-footer{display:flex;justify-content:space-between;gap:15px;align-items:center;margin-top:13px;padding:11px 14px;border:1px solid rgba(255,255,255,.055);border-radius:12px;background:rgba(255,255,255,.018)}',
    '.p365-footer-copy{font-size:10px;color:var(--muted)}.p365-footer-copy strong{color:#e5ecd9}.p365-audio-state{display:flex;align-items:center;gap:7px;font-size:9px;color:#cbd7bc;white-space:nowrap}',
    '.p365-wave{display:flex;align-items:center;gap:2px;height:15px}.p365-wave i{width:2px;height:5px;border-radius:2px;background:var(--accent);animation:p365-wave .7s ease-in-out infinite alternate}.p365-wave i:nth-child(2){animation-delay:.15s}.p365-wave i:nth-child(3){animation-delay:.3s}.p365-wave i:nth-child(4){animation-delay:.45s}.p365-wave.off i{animation-play-state:paused;height:3px;opacity:.45}',
    '@keyframes p365-wave{to{height:14px}}@keyframes p365-pulse{50%{opacity:.4;transform:scale(.8)}}',
    '.p365-audio-settings{grid-column:1/-1}.p365-audio-grid{display:grid;grid-template-columns:1fr 1fr;gap:5px 22px}.p365-audio-settings .setting-row{padding:12px 0}.p365-audio-settings input[type=range]{accent-color:var(--accent);width:175px}.p365-audio-settings select{min-width:190px;max-width:250px}',
    '.p365-audio-help{font-size:10px;color:var(--muted);line-height:1.55;margin-top:7px}',
    '.p365-achievement{position:fixed;inset:0;z-index:120;background:rgba(3,6,3,.82);backdrop-filter:blur(14px);display:grid;place-items:center;padding:20px;opacity:0;pointer-events:none;transition:opacity .3s ease}',
    '.p365-achievement.show{opacity:1;pointer-events:auto}.p365-achievement-card{width:min(460px,94vw);position:relative;overflow:hidden;text-align:center;padding:34px 28px 28px;border:1px solid rgba(181,229,45,.45);border-radius:24px;background:radial-gradient(circle at 50% 4%,rgba(181,229,45,.18),transparent 55%),linear-gradient(145deg,#171f12,#090d08);box-shadow:0 25px 100px rgba(0,0,0,.55);transform:translateY(18px) scale(.96);transition:transform .42s cubic-bezier(.2,.8,.2,1)}',
    '.p365-achievement.show .p365-achievement-card{transform:translateY(0) scale(1)}.p365-achievement-icon{font-size:54px;color:var(--accent);filter:drop-shadow(0 0 22px rgba(181,229,45,.5));animation:p365-trophy .8s ease both}',
    '@keyframes p365-trophy{0%{transform:scale(.4) rotate(-25deg);opacity:0}60%{transform:scale(1.18) rotate(8deg)}100%{transform:scale(1) rotate(0);opacity:1}}',
    '.p365-achievement-kicker{font-size:9px;color:var(--accent);font-weight:900;letter-spacing:.2em;margin-top:14px}.p365-achievement-title{font-size:30px;letter-spacing:-.05em;font-weight:900;margin:8px 0}.p365-achievement-desc{font-size:12px;color:var(--muted);line-height:1.6}.p365-achievement-card .btn{margin-top:22px;min-width:130px}',
    '.p365-confetti{position:absolute;width:7px;height:16px;border-radius:3px;background:var(--accent);top:-18px;left:var(--x);opacity:0;animation:p365-confetti 1.9s ease-out var(--delay) both;transform:rotate(var(--rotate))}',
    '@keyframes p365-confetti{0%{opacity:0;translate:0 0;rotate:0}10%{opacity:1}100%{opacity:0;translate:var(--drift) 410px;rotate:650deg}}',
    '@media(max-width:980px){.p365-stage-grid{grid-template-columns:1fr}.p365-right-stack{grid-template-columns:1fr 1fr;grid-template-rows:auto;min-height:unset}.p365-demo-card{min-height:390px}.p365-control-card{min-height:390px}}',
    '@media(max-width:680px){.workout-window{padding:14px!important;max-height:98vh!important}.p365-right-stack{grid-template-columns:1fr}.p365-demo-card{min-height:330px}.p365-control-card{min-height:unset}.p365-timer-ring{width:170px;height:170px}.p365-audio-grid{grid-template-columns:1fr}.p365-session-footer{align-items:flex-start;flex-direction:column}}',
    '@media(prefers-reduced-motion:reduce){.p365-pose,.p365-live-dot,.p365-wave i,.p365-confetti,.p365-achievement-icon{animation:none!important}.p365-pose-b{display:none}.p365-achievement-card{transition:none!important}}',
    'body.reduce-motion .p365-pose,body.reduce-motion .p365-live-dot,body.reduce-motion .p365-wave i,body.reduce-motion .p365-confetti,body.reduce-motion .p365-achievement-icon{animation:none!important}body.reduce-motion .p365-pose-b{display:none}'
  ].join('');
  const style = document.createElement('style');
  style.id = 'p365-v24-style';
  style.textContent = css;
  document.head.appendChild(style);

  let p365MusicCtx = null, p365MusicGain = null, p365MusicTimer = null, p365MusicNext = 0, p365MusicBeat = 0;
  let p365MusicPaused = false, p365VoiceKey = '', p365AchievementTimer = null;
  let p365VoiceList = [];
  const p365Progression = [
    [130.81,164.81,196.00,261.63],
    [110.00,138.59,164.81,220.00],
    [87.31,110.00,130.81,174.61],
    [98.00,123.47,146.83,196.00]
  ];
  function p365AudioReady() {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return false;
    if (!p365MusicCtx) {
      p365MusicCtx = new Ctx();
      p365MusicGain = p365MusicCtx.createGain();
      p365MusicGain.gain.value = 0;
      p365MusicGain.connect(p365MusicCtx.destination);
    }
    if (p365MusicCtx.state === 'suspended') p365MusicCtx.resume();
    return true;
  }
  function p365Note(freq, when, duration, volume, type, endFreq) {
    if (!p365MusicCtx || !p365MusicGain) return;
    const osc = p365MusicCtx.createOscillator();
    const gain = p365MusicCtx.createGain();
    osc.type = type || 'sine';
    osc.frequency.setValueAtTime(freq, when);
    if (endFreq) osc.frequency.exponentialRampToValueAtTime(Math.max(1,endFreq), when + Math.min(.22,duration*.5));
    gain.gain.setValueAtTime(.0001, when);
    gain.gain.exponentialRampToValueAtTime(Math.max(.0002,volume), when + .035);
    gain.gain.exponentialRampToValueAtTime(.0001, when + duration);
    osc.connect(gain); gain.connect(p365MusicGain);
    osc.start(when); osc.stop(when + duration + .03);
  }
  function p365MusicStep() {
    if (!p365MusicCtx || !p365MusicGain || !activeSession || !workoutWindowActive) return;
    const beatSeconds = 60 / 86;
    const now = p365MusicCtx.currentTime;
    if (p365MusicNext < now + .04) p365MusicNext = now + .08;
    while (p365MusicNext < now + .30) {
      const t = p365MusicNext;
      const beat = p365MusicBeat % 16;
      const chord = p365Progression[Math.floor(p365MusicBeat / 16) % p365Progression.length];
      if (beat % 4 === 0) {
        chord.forEach((hz, i) => p365Note(hz, t, 2.65, .0065 - i*.0007, 'sine'));
        p365Note(chord[0] / 2, t, .42, .032, 'triangle', chord[0] / 3.2);
      }
      if (beat % 4 === 2) p365Note(74 + (beat%8)*3, t, .18, .021, 'sine', 36);
      if (beat % 2 === 0) {
        const melody = [392.00,493.88,587.33,493.88,440.00,523.25,659.25,523.25];
        p365Note(melody[(p365MusicBeat/2|0)%melody.length], t, .52, .018, 'triangle');
      }
      p365MusicNext += beatSeconds;
      p365MusicBeat++;
    }
  }
  function p365StartMusic() {
    if (!s.musicEnabled || !activeSession || !workoutWindowActive || p365MusicTimer) return;
    if (!p365AudioReady()) return;
    p365MusicPaused = false;
    const vol = Math.max(0,Math.min(.32,Number(s.musicVolume)));
    p365MusicGain.gain.cancelScheduledValues(p365MusicCtx.currentTime);
    p365MusicGain.gain.setTargetAtTime(vol,p365MusicCtx.currentTime,.35);
    p365MusicNext = p365MusicCtx.currentTime + .08;
    p365MusicTimer = setInterval(p365MusicStep,90);
    p365MusicStep();
    p365UpdateAudioStatus();
  }
  function p365StopMusic() {
    if (p365MusicTimer) clearInterval(p365MusicTimer);
    p365MusicTimer = null;
    if (p365MusicCtx && p365MusicGain) p365MusicGain.gain.setTargetAtTime(0,p365MusicCtx.currentTime,.18);
    p365MusicPaused = true;
    p365UpdateAudioStatus();
  }
  function p365VoiceCandidates() {
    if (!window.speechSynthesis) return [];
    p365VoiceList = window.speechSynthesis.getVoices().filter(v => /^en[-_]/i.test(v.lang));
    return p365VoiceList;
  }
  function p365PreferredVoice() {
    const voices = p365VoiceCandidates();
    if (s.coachVoiceURI) {
      const chosen = voices.find(v => v.voiceURI === s.coachVoiceURI);
      if (chosen) return chosen;
    }
    const maleHint = /(david|guy|mark|james|daniel|george|christopher|ryan|oliver|aaron|male)/i;
    return voices.find(v => maleHint.test(v.name)) || voices.find(v => /en-US/i.test(v.lang)) || voices[0] || null;
  }
  function p365Speak(text) {
    if (!s.coachEnabled || !window.speechSynthesis || !text || !workoutWindowActive) return;
    try {
      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance(text);
      const voice = p365PreferredVoice();
      if (voice) utterance.voice = voice;
      utterance.rate = Math.max(.82,Math.min(1.02,Number(s.coachRate)||.94));
      utterance.pitch = .91;
      utterance.volume = Math.max(0,Math.min(1,Number(s.coachVolume)||.88));
      utterance.lang = voice ? voice.lang : 'en-US';
      window.speechSynthesis.speak(utterance);
    } catch (e) {}
  }
  function p365AnnouncePhase() {
    if (!activeSession) return;
    const ss = activeSession;
    let key = ss.phase + ':' + ss.index + ':' + ss.setsDone;
    if (key === p365VoiceKey) return;
    p365VoiceKey = key;
    if (ss.phase === 'warmup') p365Speak("Alright, let's get moving. One set at a time.");
    else if (ss.phase === 'exercise') {
      const ex = exerciseBank[ss.items[ss.index]];
      p365Speak("Up next, " + ex.name + ". Set " + (ss.setsDone+1) + " of " + Number(s.sets) + ". Let's go.");
    } else if (ss.phase === 'rest') {
      p365Speak(ss.restKind === 'transition' ? "Good work. Get ready for the next movement." : "Set complete. Take your rest. Breathe and reset.");
    } else if (ss.phase === 'cooldown') p365Speak("That's the work done. Ease into your cool-down.");
    else if (ss.phase === 'done') p365Speak("Session complete. Nice work today.");
  }
  function p365MotionKind(name) {
    const n = String(name).toLowerCase();
    if (/push|diamond|close.grip|plank/.test(n)) return 'floor';
    if (/bridge|reverse.crunch|leg.raise/.test(n)) return 'core';
    if (/wrist|hammer|grip|self.resisted|curl/.test(n)) return 'arms';
    if (/calf/.test(n)) return 'calf';
    if (/lunge/.test(n)) return 'lunge';
    if (/calf/.test(n)) return 'calf';
    return 'squat';
  }
  function p365FocusLabel(name) {
    const n = String(name).toLowerCase();
    if (/calf/.test(n)) return 'CALVES';
    if (/squat|lunge|bulgarian|bridge/.test(n)) return 'LOWER BODY';
    if (/wrist|hammer|grip/.test(n)) return 'FOREARMS';
    if (/curl/.test(n)) return 'ARMS';
    if (/crunch|leg.raise|plank/.test(n)) return 'CORE';
    if (/push|diamond|close.grip/.test(n)) return 'CHEST & ARMS';
    return 'FULL MOVEMENT';
  }
  function p365Figure(kind) {
    const standA =
      '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="322" cy="54" r="25"/><path class="p365-person-line" d="M322 86 C298 118 300 150 314 194"/><path class="p365-person-fine" d="M309 105 L268 164 L245 207 M335 105 L378 151 L410 183"/><path class="p365-person-line" d="M314 194 L284 265 L277 346 M314 194 L353 263 L372 345"/><path class="p365-person-fine" d="M277 346 L245 352 M372 345 L400 352"/><path class="p365-person-muscle" d="M314 194 L284 265 M314 194 L353 263"/><circle class="p365-joint" cx="284" cy="265" r="9"/><circle class="p365-joint" cx="353" cy="263" r="9"/></g>';
    const standB =
      '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="322" cy="94" r="25"/><path class="p365-person-line" d="M322 126 C297 149 300 170 316 210"/><path class="p365-person-fine" d="M307 145 L247 165 L222 195 M338 145 L394 165 L421 194"/><path class="p365-person-line" d="M316 210 L260 248 L280 314 L274 354 M316 210 L367 248 L345 312 L372 353"/><path class="p365-person-muscle" d="M316 210 L260 248 L280 314 M316 210 L367 248 L345 312"/><circle class="p365-joint" cx="260" cy="248" r="9"/><circle class="p365-joint" cx="367" cy="248" r="9"/></g>';
    const armA =
      '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="322" cy="54" r="25"/><path class="p365-person-line" d="M322 86 L322 218"/><path class="p365-person-line" d="M322 115 L255 171 L233 237 M322 115 L389 171 L412 237"/><path class="p365-person-fine" d="M322 218 L288 300 L283 354 M322 218 L355 300 L360 354"/><path class="p365-person-muscle" d="M255 171 L233 237 M389 171 L412 237"/><circle class="p365-joint" cx="255" cy="171" r="9"/><circle class="p365-joint" cx="389" cy="171" r="9"/></g>';
    const armB =
      '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="322" cy="54" r="25"/><path class="p365-person-line" d="M322 86 L322 218"/><path class="p365-person-line" d="M322 115 L255 171 L278 126 M322 115 L389 171 L366 126"/><path class="p365-person-fine" d="M322 218 L288 300 L283 354 M322 218 L355 300 L360 354"/><path class="p365-person-muscle" d="M255 171 L278 126 M389 171 L366 126"/><circle class="p365-joint" cx="255" cy="171" r="9"/><circle class="p365-joint" cx="389" cy="171" r="9"/></g>';
    const floorA =
      '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="92" cy="187" r="22"/><path class="p365-person-line" d="M118 199 L211 220 L324 224 L440 229"/><path class="p365-person-line" d="M150 208 L175 279 L231 281 M164 211 L187 268 L239 268"/><path class="p365-person-fine" d="M324 224 L385 245 L442 249"/><path class="p365-person-muscle" d="M211 220 L324 224"/><circle class="p365-joint" cx="324" cy="224" r="9"/></g>';
    const floorB =
      '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="95" cy="192" r="22"/><path class="p365-person-line" d="M120 202 L211 242 L324 242 L440 247"/><path class="p365-person-line" d="M150 210 L175 282 L231 282 M164 212 L187 270 L239 270"/><path class="p365-person-fine" d="M324 242 L385 256 L442 260"/><path class="p365-person-muscle" d="M211 242 L324 242"/><circle class="p365-joint" cx="324" cy="242" r="9"/></g>';
    const coreA =
      '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="100" cy="270" r="22"/><path class="p365-person-line" d="M125 270 L248 270 L327 270"/><path class="p365-person-line" d="M327 270 L401 245 L470 245 M327 270 L401 289 L470 289"/><path class="p365-person-fine" d="M180 270 L172 333 L220 345"/><path class="p365-person-muscle" d="M185 270 L300 270"/><circle class="p365-joint" cx="327" cy="270" r="9"/></g>';
    const coreB =
      '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="125" cy="224" r="22"/><path class="p365-person-line" d="M150 230 Q220 270 286 262 L327 270"/><path class="p365-person-line" d="M327 270 L401 245 L470 245 M327 270 L401 289 L470 289"/><path class="p365-person-fine" d="M195 253 L185 333 L230 345"/><path class="p365-person-muscle" d="M180 250 Q234 265 300 268"/><circle class="p365-joint" cx="327" cy="270" r="9"/></g>';
    const lungeA =
      '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="322" cy="54" r="25"/><path class="p365-person-line" d="M322 86 L322 194"/><path class="p365-person-fine" d="M307 108 L260 160 L235 201 M337 108 L384 160 L409 201"/><path class="p365-person-line" d="M322 194 L278 266 L220 340 M322 194 L365 263 L390 343"/><path class="p365-person-muscle" d="M322 194 L278 266 L220 340 M322 194 L365 263 L390 343"/><circle class="p365-joint" cx="278" cy="266" r="9"/><circle class="p365-joint" cx="365" cy="263" r="9"/></g>';
    const lungeB =
      '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="322" cy="76" r="25"/><path class="p365-person-line" d="M322 108 L322 218"/><path class="p365-person-fine" d="M307 130 L260 182 L235 223 M337 130 L384 182 L409 223"/><path class="p365-person-line" d="M322 218 L277 272 L221 276 L220 340 M322 218 L365 267 L390 343"/><path class="p365-person-muscle" d="M322 218 L277 272 L221 276 L220 340 M322 218 L365 267 L390 343"/><circle class="p365-joint" cx="277" cy="272" r="9"/><circle class="p365-joint" cx="365" cy="267" r="9"/></g>';
    const calfA =
      '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="322" cy="54" r="25"/><path class="p365-person-line" d="M322 86 L322 194"/><path class="p365-person-fine" d="M307 108 L268 160 L245 205 M337 108 L376 160 L400 205"/><path class="p365-person-line" d="M322 194 L287 266 L278 346 M322 194 L354 266 L368 346"/><path class="p365-person-muscle" d="M287 266 L278 346 M354 266 L368 346"/><circle class="p365-joint" cx="287" cy="266" r="9"/><circle class="p365-joint" cx="354" cy="266" r="9"/></g>';
    const calfB =
      '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="322" cy="54" r="25"/><path class="p365-person-line" d="M322 86 L322 194"/><path class="p365-person-fine" d="M307 108 L268 160 L245 205 M337 108 L376 160 L400 205"/><path class="p365-person-line" d="M322 194 L287 260 L278 326 M322 194 L354 260 L368 326"/><path class="p365-person-fine" d="M278 326 L258 350 M368 326 L388 350"/><path class="p365-person-muscle" d="M287 260 L278 326 M354 260 L368 326"/><circle class="p365-joint" cx="287" cy="260" r="9"/><circle class="p365-joint" cx="354" cy="260" r="9"/></g>';
    let poses = kind === 'floor' ? floorA + floorB : kind === 'core' ? coreA + coreB : kind === 'arms' ? armA + armB : kind === 'lunge' ? lungeA + lungeB : kind === 'calf' ? calfA + calfB : standA + standB;
    return '<svg class="p365-demo-svg" viewBox="0 0 640 390" role="img" aria-label="Animated exercise movement demonstration"><defs><linearGradient id="p365-person-gradient" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#f2f6eb"/><stop offset="1" stop-color="#aebc9f"/></linearGradient></defs><ellipse cx="322" cy="354" rx="170" ry="13" fill="rgba(181,229,45,.09)"/>' + poses + '</svg>';
  }
  const p365OldFigure = p365Figure;
  const p365OldMotionKind = p365MotionKind;
  p365MotionKind = function(name) {
    const n = String(name).toLowerCase();
    if (/bridge/.test(n)) return 'bridge';
    if (/leg.raise/.test(n)) return 'legraise';
    if (/reverse.crunch/.test(n)) return 'crunch';
    return p365OldMotionKind(name);
  };
  p365Figure = function(kind) {
    if (!['bridge','legraise','crunch'].includes(kind)) return p365OldFigure(kind);
    let a = '', b = '';
    if (kind === 'bridge') {
      a = '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="85" cy="276" r="22"/><path class="p365-person-line" d="M111 280 L230 280 L285 280 L355 250 L425 250"/><path class="p365-person-line" d="M132 282 L142 325 L185 333 M170 282 L179 325 L215 333"/><path class="p365-person-muscle" d="M230 280 L285 280"/></g>';
      b = '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="85" cy="276" r="22"/><path class="p365-person-line" d="M111 280 Q190 198 285 216 L355 250 L425 250"/><path class="p365-person-line" d="M132 282 L142 325 L185 333 M170 282 L179 325 L215 333"/><path class="p365-person-muscle" d="M170 251 Q225 213 285 216"/></g>';
    } else if (kind === 'legraise') {
      a = '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="85" cy="278" r="22"/><path class="p365-person-line" d="M111 280 L250 280 L310 280 L405 280 L495 280"/><path class="p365-person-fine" d="M145 282 L145 330 L185 338"/><path class="p365-person-muscle" d="M310 280 L405 280 L495 280"/></g>';
      b = '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="85" cy="278" r="22"/><path class="p365-person-line" d="M111 280 L250 280 L310 280 L380 190 L425 105"/><path class="p365-person-fine" d="M145 282 L145 330 L185 338"/><path class="p365-person-muscle" d="M310 280 L380 190 L425 105"/></g>';
    } else {
      a = '<g class="p365-pose p365-pose-a"><circle class="p365-head" cx="92" cy="278" r="22"/><path class="p365-person-line" d="M118 280 L245 280 L310 280 L405 280 L485 280"/><path class="p365-person-fine" d="M148 282 L148 330 L190 338"/><path class="p365-person-muscle" d="M165 280 L295 280"/></g>';
      b = '<g class="p365-pose p365-pose-b"><circle class="p365-head" cx="115" cy="208" r="22"/><path class="p365-person-line" d="M138 222 Q208 278 310 280 L405 280 L485 280"/><path class="p365-person-fine" d="M148 282 L148 330 L190 338"/><path class="p365-person-muscle" d="M170 242 Q230 280 295 280"/></g>';
    }
    return '<svg class="p365-demo-svg" viewBox="0 0 640 390" role="img" aria-label="Animated exercise movement demonstration"><ellipse cx="322" cy="354" rx="210" ry="13" fill="rgba(181,229,45,.09)"/>' + a + b + '</svg>';
  };

  function p365RenderExercise() {
    const ss = activeSession;
    const ex = exerciseBank[ss.items[ss.index]];
    const sets = Number(s.sets);
    const progress = ((ss.index + (ss.setsDone / sets)) / ss.items.length) * 100;
    const next = ss.index < ss.items.length - 1 ? exerciseBank[ss.items[ss.index+1]] : null;
    const kind = p365MotionKind(ex.name);
    const label = p365FocusLabel(ex.name);
    const target = ex.target || (ss.currentValue + ' ' + ex.unit);
    const nextTitle = next ? next.name : 'Cool-down';
    const nextMeta = next ? ('Next · ' + next.target + ' · ' + fmt(next.time)) : 'One minute to finish';
    const w = $p('workout-window');
    w.innerHTML =
      '<div class="p365-session-head"><div><div class="eyebrow">PROJECT 365 · YOUR SESSION</div><div class="small-note">' + esc(prettyDate(ss.date)) + '</div></div><div class="p365-session-clock" id="workout-clock">30-MIN TARGET · 30:00 LEFT</div></div>' +
      '<div class="step-label">EXERCISE ' + (ss.index+1) + ' OF ' + ss.items.length + ' · ' + esc(ex.category.toUpperCase()) + '</div>' +
      '<div class="workout-progress"><div style="width:' + progress + '%"></div></div>' +
      '<div class="p365-stage-grid">' +
        '<section class="p365-demo-card">' +
          '<div class="p365-demo-header"><div><div class="p365-demo-kicker">MOVEMENT DEMONSTRATION</div><div class="p365-current-name">' + esc(ex.name) + '</div><div class="p365-current-meta">' + esc(label) + ' · LOOPING GUIDE</div></div><div class="p365-live-pill"><i class="p365-live-dot"></i> DEMO ACTIVE</div></div>' +
          '<div class="p365-demo-canvas" data-motion="' + kind + '">' + p365Figure(kind) + '<div class="p365-motion-label">ANIMATED MOVEMENT GUIDE</div></div>' +
          '<div class="p365-demo-footer"><span><strong>' + esc(ex.category) + '</strong></span><span>Illustrative movement · no form scoring</span></div>' +
        '</section>' +
        '<div class="p365-right-stack">' +
          '<section class="p365-control-card">' +
            '<div class="step-label">AUTOMATIC WORK SET</div>' +
            '<div class="p365-current-name" style="font-size:20px;margin-top:5px">Set ' + (ss.setsDone+1) + ' of ' + sets + '</div>' +
            '<div class="p365-current-meta">' + esc(target) + '</div>' +
            '<div class="p365-set-chip">SET TIMER · HANDS-FREE</div>' +
            '<div class="p365-timer-ring" id="p365-timer-ring"><div class="p365-timer-core"><div id="set-timer-value">' + fmt(ss.workRemaining) + '</div><div class="p365-timer-caption">TIME REMAINING</div></div></div>' +
            '<div class="p365-timer-bar"><i id="work-timer-fill"></i></div>' +
            '<div class="p365-progress-note"><span>SESSION PROGRESS</span><strong>' + Math.round(progress) + '%</strong></div>' +
            '<div class="set-indicators" style="margin-top:14px">' + Array.from({length:sets},(_,i)=>'<span class="' + (i<ss.setsDone?'done':'') + '"></span>').join('') + '</div>' +
          '</section>' +
          '<section class="p365-next-card"><div class="p365-next-icon">→</div><div><div class="p365-next-kicker">UP NEXT</div><div class="p365-next-name">' + esc(nextTitle) + '</div><div class="p365-next-sub">' + esc(nextMeta) + '</div></div><div class="p365-next-time">' + (next ? '00:20' : '01:00') + '</div></section>' +
        '</div>' +
      '</div>' +
      '<div class="p365-session-footer"><div class="p365-footer-copy"><strong>Keep your focus on the movement.</strong> Sets and rest transitions advance automatically.</div><div class="p365-audio-state" id="p365-audio-state"><span class="p365-wave"><i></i><i></i><i></i><i></i></span><span>Music & coach cues</span></div></div>';
    startWorkTimer();
    p365UpdateAudioStatus();
  }

  const originalRenderWorkout = renderWorkout;
  renderWorkout = function() {
    if (activeSession && activeSession.phase === 'exercise') p365RenderExercise();
    else originalRenderWorkout();
    p365AnnouncePhase();
  };

  const originalSyncWorkoutWindowActivity = syncWorkoutWindowActivity;
  syncWorkoutWindowActivity = function() {
    originalSyncWorkoutWindowActivity();
    if (activeSession && workoutWindowActive) p365StartMusic();
    else {
      p365StopMusic();
      if (window.speechSynthesis) window.speechSynthesis.cancel();
    }
  };

  const originalOpenWorkout = openWorkout;
  openWorkout = function(date) {
    p365VoiceKey = '';
    originalOpenWorkout(date);
    if (activeSession && workoutWindowActive) {
      p365StartMusic();
      p365AnnouncePhase();
    }
  };

  const originalCloseWorkout = closeWorkout;
  closeWorkout = function() {
    p365StopMusic();
    p365VoiceKey = '';
    if (window.speechSynthesis) window.speechSynthesis.cancel();
    originalCloseWorkout();
  };

  function p365UpdateAudioStatus() {
    const el = $p('p365-audio-state');
    if (!el) return;
    const playing = !!p365MusicTimer;
    el.innerHTML = '<span class="p365-wave ' + (playing?'':'off') + '"><i></i><i></i><i></i><i></i></span><span>' + (playing?'Original music playing':'Audio ready') + '</span>';
  }

  function p365VoiceSelectMarkup() {
    const voices = p365VoiceCandidates();
    const options = voices.map(v => '<option value="' + esc(v.voiceURI) + '">' + esc(v.name) + ' · ' + esc(v.lang) + '</option>').join('');
    return options || '<option value="">Windows default voice</option>';
  }
  function p365RenderAudioPanel() {
    const panel = $p('p365-audio-settings');
    if (!panel) return;
    const music = $p('p365-music-enabled'), coach = $p('p365-coach-enabled');
    const mv = $p('p365-music-volume'), vv = $p('p365-coach-volume'), voice = $p('p365-coach-voice');
    if (music) music.checked = !!s.musicEnabled;
    if (coach) coach.checked = !!s.coachEnabled;
    if (mv) { mv.value = String(Math.round(Number(s.musicVolume)*100)); $p('p365-music-value').textContent = mv.value + '%'; }
    if (vv) { vv.value = String(Math.round(Number(s.coachVolume)*100)); $p('p365-coach-value').textContent = vv.value + '%'; }
    if (voice) {
      const current = s.coachVoiceURI || '';
      voice.innerHTML = p365VoiceSelectMarkup();
      voice.value = current;
    }
    p365UpdateAudioStatus();
  }
  function p365AddAudioPanel() {
    if ($p('p365-audio-settings')) return;
    const view = $p('view-settings');
    if (!view) return;
    const panel = document.createElement('section');
    panel.className = 'panel content-card p365-audio-settings';
    panel.id = 'p365-audio-settings';
    panel.innerHTML =
      '<div class="panel-head"><div><div class="panel-title">Workout soundtrack & coach</div><div class="panel-sub">Original background music and short, friendly session cues.</div></div><span class="tag">V2.4 AUDIO</span></div>' +
      '<div class="p365-audio-grid">' +
        '<div class="setting-row"><div><div class="setting-title">Motivational music</div><div class="setting-desc">Original instrumental loop during your workout. Pauses when you leave the app.</div></div><label class="switch"><input id="p365-music-enabled" type="checkbox"><span class="slider"></span></label></div>' +
        '<div class="setting-row"><div><div class="setting-title">Male-style coach cues</div><div class="setting-desc">Brief, relaxed encouragement at workout and exercise transitions. Never reads the whole screen.</div></div><label class="switch"><input id="p365-coach-enabled" type="checkbox"><span class="slider"></span></label></div>' +
        '<div class="setting-row"><div><div class="setting-title">Music volume</div><div class="setting-desc">Kept underneath the spoken cues and timer sounds.</div></div><div><input id="p365-music-volume" type="range" min="0" max="32" step="1"><output id="p365-music-value">16%</output></div></div>' +
        '<div class="setting-row"><div><div class="setting-title">Coach volume</div><div class="setting-desc">Natural, unhurried delivery.</div></div><div><input id="p365-coach-volume" type="range" min="0" max="100" step="5"><output id="p365-coach-value">88%</output></div></div>' +
        '<div class="setting-row"><div><div class="setting-title">English voice</div><div class="setting-desc">Prefers an available male-sounding English voice on Windows.</div></div><div class="setting-control"><select id="p365-coach-voice"></select></div></div>' +
        '<div class="setting-row"><div><div class="setting-title">Preview coach</div><div class="setting-desc">Hear one sample line before you start recording.</div></div><button class="btn small" id="p365-test-coach">Preview voice</button></div>' +
      '</div><div class="p365-audio-help">Voice choices depend on the English speech voices installed on this PC. The music is generated by PROJECT 365 and is not copied from another app.</div>';
    const grid = view.querySelector('.settings-grid');
    if (grid) grid.appendChild(panel);
    else view.appendChild(panel);
    $p('p365-music-enabled').addEventListener('change', (e) => {
      s.musicEnabled = e.target.checked; saveData();
      if (s.musicEnabled && activeSession && workoutWindowActive) p365StartMusic(); else p365StopMusic();
    });
    $p('p365-coach-enabled').addEventListener('change', (e) => {
      s.coachEnabled = e.target.checked; saveData();
      if (!s.coachEnabled && window.speechSynthesis) window.speechSynthesis.cancel();
    });
    $p('p365-music-volume').addEventListener('input', (e) => {
      s.musicVolume = Number(e.target.value)/100;
      $p('p365-music-value').textContent = e.target.value + '%';
      if (p365MusicGain && p365MusicCtx) p365MusicGain.gain.setTargetAtTime(s.musicEnabled && workoutWindowActive ? s.musicVolume : 0,p365MusicCtx.currentTime,.15);
      saveData();
    });
    $p('p365-coach-volume').addEventListener('input', (e) => {
      s.coachVolume = Number(e.target.value)/100;
      $p('p365-coach-value').textContent = e.target.value + '%';
      saveData();
    });
    $p('p365-coach-voice').addEventListener('change', (e) => {
      s.coachVoiceURI = e.target.value; saveData();
    });
    $p('p365-test-coach').addEventListener('click', () => {
      prepareAudio();
      if (window.speechSynthesis) {
        const old = activeSession;
        if (!old) {
          const utterance = new SpeechSynthesisUtterance("Good to have you here. Let's get to work.");
          const voice = p365PreferredVoice();
          if (voice) utterance.voice = voice;
          utterance.rate = .94; utterance.pitch = .91; utterance.volume = Number(s.coachVolume);
          window.speechSynthesis.cancel(); window.speechSynthesis.speak(utterance);
        } else p365Speak("Good to have you here. Let's get to work.");
      }
    });
    p365RenderAudioPanel();
  }
  const originalRenderSettings = renderSettings;
  renderSettings = function() {
    originalRenderSettings();
    p365AddAudioPanel();
    p365RenderAudioPanel();
  };
  p365AddAudioPanel();
  if (window.speechSynthesis) {
    p365VoiceCandidates();
    window.speechSynthesis.onvoiceschanged = p365RenderAudioPanel;
  }

  const p365Awards = [
    {id:'first',count:1,title:'First Session',desc:'You showed up and got the first session done.',icon:'✦'},
    {id:'week',count:7,title:'Seven Sessions',desc:'Seven sessions completed. Consistency is taking shape.',icon:'🏅'},
    {id:'month',count:30,title:'Thirty Sessions',desc:'Thirty completed sessions. The routine is becoming real.',icon:'⚡'},
    {id:'century',count:100,title:'Century Club',desc:'One hundred sessions logged. That is serious commitment.',icon:'🏆'},
    {id:'year',count:261,title:'Project 365 Finisher',desc:'You completed the full scheduled training year.',icon:'✧'}
  ];
  function p365ShowAchievement(award) {
    let overlay = $p('p365-achievement');
    if (!overlay) {
      overlay = document.createElement('div');
      overlay.className = 'p365-achievement';
      overlay.id = 'p365-achievement';
      document.body.appendChild(overlay);
    }
    const confetti = Array.from({length:22},(_,i) =>
      '<i class="p365-confetti" style="--x:'+(4+(i*37)%92)+'%;--delay:'+((i%8)*.055)+'s;--rotate:'+(i*29%110)+'deg;--drift:'+((i%2?1:-1)*(18+(i*17)%90))+'px"></i>'
    ).join('');
    overlay.innerHTML = '<div class="p365-achievement-card">'+confetti+
      '<div class="p365-achievement-icon">'+award.icon+'</div><div class="p365-achievement-kicker">ACHIEVEMENT UNLOCKED</div>'+
      '<div class="p365-achievement-title">'+esc(award.title)+'</div><div class="p365-achievement-desc">'+esc(award.desc)+'</div>'+
      '<button class="btn primary" id="p365-achievement-close">Continue</button></div>';
    requestAnimationFrame(() => overlay.classList.add('show'));
    $p('p365-achievement-close').addEventListener('click', () => overlay.classList.remove('show'));
    clearTimeout(p365AchievementTimer);
    p365AchievementTimer = setTimeout(() => overlay.classList.remove('show'), 5200);
  }
  const originalSaveSession = saveSession;
  saveSession = function() {
    originalSaveSession();
    const count = countCompletedWorkouts();
    const fresh = p365Awards.filter(a => count >= a.count && !data.achievements[a.id]);
    if (!fresh.length) return;
    fresh.forEach(a => { data.achievements[a.id] = new Date().toISOString(); });
    saveData();
    const award = fresh[fresh.length-1];
    if (s.coachEnabled && workoutWindowActive) p365Speak('Session complete. Nice work today.');
    if (s.sound) playChime('finish');
    setTimeout(() => {
      p365ShowAchievement(award);
      if (s.coachEnabled && window.speechSynthesis) {
        const utterance = new SpeechSynthesisUtterance("Achievement unlocked. " + award.title + ".");
        const voice = p365PreferredVoice();
        if (voice) utterance.voice = voice;
        utterance.rate = .92; utterance.pitch = .9; utterance.volume = Number(s.coachVolume);
        window.speechSynthesis.cancel(); window.speechSynthesis.speak(utterance);
      }
    }, 450);
  };
  const originalRenderProgress = renderProgress;
  renderProgress = function() {
    originalRenderProgress();
    const host = $p('view-progress');
    if (!host || $p('p365-achievement-shelf')) return;
    const shelf = document.createElement('section');
    shelf.className = 'panel content-card';
    shelf.id = 'p365-achievement-shelf';
    shelf.style.marginTop = '15px';
    shelf.innerHTML = '<div class="panel-head"><div><div class="panel-title">Milestones</div><div class="panel-sub">Earned by completing scheduled training sessions.</div></div></div>'+
      '<div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:10px">'+
      p365Awards.map(a => {
        const earned = !!data.achievements[a.id];
        return '<div style="padding:14px;border-radius:13px;border:1px solid '+(earned?'rgba(181,229,45,.3)':'var(--line)')+';background:'+(earned?'rgba(181,229,45,.07)':'rgba(255,255,255,.02)')+'"><div style="font-size:24px;color:'+(earned?'var(--accent)':'var(--muted)')+'">'+a.icon+'</div><div style="font-size:11px;font-weight:850;margin-top:7px">'+esc(a.title)+'</div><div style="font-size:9px;color:var(--muted);margin-top:4px">'+(earned?'UNLOCKED':'LOCKED · '+a.count+' sessions')+'</div></div>';
      }).join('')+'</div>';
    host.appendChild(shelf);
  };
  if (view === 'progress') renderProgress();
  p365UpdateAudioStatus();
})();