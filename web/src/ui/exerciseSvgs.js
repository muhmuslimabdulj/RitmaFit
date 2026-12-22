/**
 * RitmaFit — Ilustrasi SVG Vektor Animasi Offline untuk ke-20 gerakan inti.
 * Dirancang adaptif dark mode dengan aksen oranye (#FF6A1A) dan ungu (#7C5CFF).
 */

const FRAME = (body, cls = '') => `
<svg class="ex-svg ${cls}" viewBox="0 0 120 120" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
  <ellipse cx="60" cy="102" rx="34" ry="5" fill="rgba(124,92,255,0.14)"/>
  <line x1="18" y1="102" x2="102" y2="102" stroke="rgba(255,255,255,0.1)" stroke-width="1.5" stroke-linecap="round"/>
  ${body}
</svg>`;

const S = {
  body: '#E8EAF3',
  dim: '#6E748D',
  orange: '#FF7A2F',
  purple: '#9B7BFF',
};

const POSES = {
  'jump-rope': () => FRAME(`
    <g class="anim-hop">
      <circle cx="60" cy="28" r="8" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="60" y1="36" x2="60" y2="66" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M60 44 L44 56 M60 44 L76 56" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M60 66 L50 86 L46 96 M60 66 L70 86 L74 96" stroke="${S.body}" stroke-width="3.4" stroke-linecap="round" stroke-linejoin="round"/>
    </g>
    <path class="anim-rope" d="M40 56 C22 104 98 104 80 56" stroke="${S.purple}" stroke-width="2.2" stroke-dasharray="4 3" fill="none"/>
  `),

  'jogging-lari': () => FRAME(`
    <g class="anim-run">
      <circle cx="64" cy="28" r="8" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="62" y1="36" x2="56" y2="66" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M60 44 L76 52 L84 44" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M60 44 L46 52 L40 60" stroke="${S.dim}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M56 66 L74 78 L70 98" stroke="${S.orange}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M56 66 L44 82 L30 90" stroke="${S.body}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
    </g>
    <path d="M22 48 H34 M18 60 H28" stroke="${S.purple}" stroke-width="2" stroke-linecap="round" opacity="0.7"/>
  `),

  'brisk-walk': () => FRAME(`
    <g class="anim-sway">
      <circle cx="60" cy="28" r="8" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="60" y1="36" x2="58" y2="67" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M59 44 L73 58" stroke="${S.purple}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M59 44 L45 58" stroke="${S.dim}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M58 67 L72 98" stroke="${S.orange}" stroke-width="3.4" stroke-linecap="round"/>
      <path d="M58 67 L44 98" stroke="${S.body}" stroke-width="3.4" stroke-linecap="round"/>
    </g>
  `),

  'high-knees': () => FRAME(`
    <g class="anim-hop">
      <circle cx="58" cy="26" r="8" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="58" y1="34" x2="58" y2="65" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M58 43 L74 52 L74 41" stroke="${S.purple}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M58 43 L44 54" stroke="${S.dim}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M58 65 L78 65 L78 88" stroke="${S.orange}" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M58 65 L52 98" stroke="${S.body}" stroke-width="3.4" stroke-linecap="round"/>
    </g>
    <path d="M78 58 L78 48" stroke="${S.orange}" stroke-width="2" stroke-linecap="round"/>
    <path d="M74 52 L78 47 L82 52" stroke="${S.orange}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
  `),

  'jumping-jacks': () => FRAME(`
    <g class="anim-pulse-scale">
      <circle cx="60" cy="29" r="8" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="60" y1="37" x2="60" y2="66" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M60 44 L36 24 M60 44 L84 24" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M60 66 L38 98 M60 66 L82 98" stroke="${S.purple}" stroke-width="3.4" stroke-linecap="round"/>
    </g>
    <path d="M30 40 C30 28 38 20 46 20 M90 40 C90 28 82 20 74 20" stroke="rgba(255,122,47,0.35)" stroke-width="1.6" stroke-dasharray="3 3"/>
  `),

  'shadow-boxing': () => FRAME(`
    <g class="anim-punch">
      <circle cx="52" cy="29" r="8" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="52" y1="37" x2="50" y2="67" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M52 44 L88 42" stroke="${S.orange}" stroke-width="3.6" stroke-linecap="round"/>
      <circle cx="91" cy="42" r="4" fill="${S.orange}"/>
      <path d="M52 45 L62 48 L58 36" stroke="${S.purple}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M50 67 L38 98 M50 67 L68 98" stroke="${S.body}" stroke-width="3.4" stroke-linecap="round"/>
    </g>
  `),

  'mountain-climbers': () => FRAME(`
    <g class="anim-shift">
      <circle cx="88" cy="60" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="82" y1="64" x2="40" y2="74" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <line x1="80" y1="66" x2="82" y2="100" stroke="${S.purple}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M40 74 L60 80 L50 100" stroke="${S.orange}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M40 74 L22 100" stroke="${S.dim}" stroke-width="3.4" stroke-linecap="round"/>
    </g>
  `),

  'burpee-low-impact': () => FRAME(`
    <g class="anim-breathe">
      <circle cx="60" cy="30" r="7.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="60" y1="38" x2="54" y2="68" stroke="${S.body}" stroke-width="3.5" stroke-linecap="round"/>
      <path d="M58 45 L44 24 M58 45 L74 24" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M54 68 L68 82 L64 100 M54 68 L40 84 L46 100" stroke="${S.purple}" stroke-width="3.4" stroke-linecap="round" stroke-linejoin="round"/>
    </g>
    <path d="M90 88 V36" stroke="rgba(255,122,47,0.45)" stroke-width="2" stroke-dasharray="3 3"/>
    <path d="M86 42 L90 34 L94 42" stroke="${S.orange}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
  `),

  'tummy-trimmer': () => FRAME(`
    <g class="anim-roll">
      <circle cx="72" cy="54" r="7" stroke="${S.body}" stroke-width="3"/>
      <path d="M68 60 Q50 56 38 78" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round" fill="none"/>
      <path d="M62 60 L88 94" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <circle cx="88" cy="95" r="5" stroke="${S.purple}" stroke-width="2.5" fill="#14161E"/>
      <path d="M38 78 L42 98 L22 98" stroke="${S.dim}" stroke-width="3.4" stroke-linecap="round" stroke-linejoin="round"/>
    </g>
    <path d="M82 86 H96" stroke="${S.orange}" stroke-width="2" stroke-linecap="round"/>
  `),

  'push-up': () => FRAME(`
    <g class="anim-dip">
      <circle cx="92" cy="64" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="85" y1="68" x2="26" y2="86" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M80 70 L84 85 L80 100" stroke="${S.orange}" stroke-width="3.3" stroke-linecap="round" stroke-linejoin="round"/>
      <line x1="26" y1="86" x2="22" y2="100" stroke="${S.purple}" stroke-width="3.3" stroke-linecap="round"/>
    </g>
    <path d="M56 48 V60" stroke="${S.orange}" stroke-width="2" stroke-linecap="round"/>
    <path d="M52 56 L56 61 L60 56" stroke="${S.orange}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
  `),

  'incline-knee-push-up': () => FRAME(`
    <rect x="76" y="76" width="26" height="26" rx="4" fill="rgba(124,92,255,0.16)" stroke="${S.purple}" stroke-width="1.6"/>
    <g class="anim-dip">
      <circle cx="88" cy="44" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="83" y1="49" x2="34" y2="82" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <line x1="78" y1="54" x2="84" y2="76" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M34 82 L26 98 L40 98" stroke="${S.dim}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
    </g>
  `),

  'bodyweight-squat': () => FRAME(`
    <g class="anim-dip">
      <circle cx="62" cy="34" r="7.5" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="60" y1="42" x2="46" y2="68" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <line x1="58" y1="48" x2="84" y2="48" stroke="${S.purple}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M46 68 L70 74 L60 100" stroke="${S.orange}" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round"/>
    </g>
  `),

  'reverse-lunge': () => FRAME(`
    <g class="anim-dip">
      <circle cx="60" cy="30" r="7.5" stroke="${S.body}" stroke-width="3.2"/>
      <line x1="60" y1="38" x2="60" y2="66" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <path d="M60 46 L48 56 M60 46 L72 56" stroke="${S.dim}" stroke-width="3" stroke-linecap="round"/>
      <path d="M60 66 L80 68 L80 100" stroke="${S.orange}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M60 66 L44 86 L28 96" stroke="${S.purple}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
    </g>
  `),

  'glute-bridge': () => FRAME(`
    <g class="anim-hip">
      <circle cx="28" cy="90" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="34" y1="92" x2="66" y2="64" stroke="${S.orange}" stroke-width="3.8" stroke-linecap="round"/>
      <line x1="66" y1="64" x2="88" y2="72" stroke="${S.purple}" stroke-width="3.6" stroke-linecap="round"/>
      <line x1="88" y1="72" x2="90" y2="100" stroke="${S.body}" stroke-width="3.5" stroke-linecap="round"/>
      <line x1="38" y1="96" x2="72" y2="96" stroke="${S.dim}" stroke-width="2.6" stroke-linecap="round"/>
    </g>
  `),

  plank: () => FRAME(`
    <g class="anim-breathe">
      <circle cx="92" cy="70" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="86" y1="74" x2="26" y2="86" stroke="${S.orange}" stroke-width="3.8" stroke-linecap="round"/>
      <path d="M82 76 L80 96 L94 96" stroke="${S.purple}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
      <line x1="26" y1="86" x2="24" y2="100" stroke="${S.body}" stroke-width="3.3" stroke-linecap="round"/>
    </g>
    <line x1="32" y1="68" x2="80" y2="68" stroke="rgba(124,92,255,0.3)" stroke-width="1.4" stroke-dasharray="3 3"/>
  `),

  'side-plank': () => FRAME(`
    <g class="anim-breathe">
      <circle cx="88" cy="52" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="82" y1="56" x2="28" y2="96" stroke="${S.orange}" stroke-width="3.8" stroke-linecap="round"/>
      <line x1="78" y1="62" x2="78" y2="98" stroke="${S.purple}" stroke-width="3.3" stroke-linecap="round"/>
      <line x1="76" y1="60" x2="68" y2="30" stroke="${S.body}" stroke-width="3" stroke-linecap="round"/>
    </g>
  `),

  'dead-bug': () => FRAME(`
    <g class="anim-shift">
      <circle cx="32" cy="88" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="38" y1="90" x2="78" y2="90" stroke="${S.body}" stroke-width="3.8" stroke-linecap="round"/>
      <line x1="48" y1="88" x2="48" y2="54" stroke="${S.purple}" stroke-width="3.2" stroke-linecap="round"/>
      <line x1="52" y1="88" x2="76" y2="72" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <path d="M78 90 L78 64 L96 64" stroke="${S.purple}" stroke-width="3.4" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M78 90 L102 84" stroke="${S.orange}" stroke-width="3.4" stroke-linecap="round"/>
    </g>
  `),

  'superman-hold': () => FRAME(`
    <g class="anim-breathe">
      <circle cx="82" cy="70" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <path d="M22 72 Q60 98 96 66" stroke="${S.orange}" stroke-width="3.8" stroke-linecap="round" fill="none"/>
      <path d="M78 74 L98 62" stroke="${S.purple}" stroke-width="3" stroke-linecap="round"/>
      <path d="M22 72 L16 68" stroke="${S.body}" stroke-width="3" stroke-linecap="round"/>
    </g>
  `),

  'cat-cow': () => FRAME(`
    <g class="anim-arch">
      <circle cx="86" cy="60" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <path d="M80 66 Q58 46 38 66" stroke="${S.purple}" stroke-width="3.8" stroke-linecap="round" fill="none"/>
      <line x1="78" y1="68" x2="80" y2="100" stroke="${S.body}" stroke-width="3.2" stroke-linecap="round"/>
      <line x1="38" y1="66" x2="38" y2="100" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <line x1="38" y1="98" x2="22" y2="98" stroke="${S.dim}" stroke-width="3" stroke-linecap="round"/>
    </g>
  `),

  'worlds-greatest-stretch': () => FRAME(`
    <g class="anim-sway">
      <circle cx="72" cy="48" r="6.5" stroke="${S.body}" stroke-width="3"/>
      <line x1="68" y1="54" x2="46" y2="74" stroke="${S.body}" stroke-width="3.6" stroke-linecap="round"/>
      <line x1="66" y1="56" x2="66" y2="26" stroke="${S.orange}" stroke-width="3.2" stroke-linecap="round"/>
      <line x1="66" y1="56" x2="76" y2="98" stroke="${S.dim}" stroke-width="3" stroke-linecap="round"/>
      <path d="M46 74 L84 74 L84 100" stroke="${S.purple}" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M46 74 L22 98" stroke="${S.body}" stroke-width="3.4" stroke-linecap="round"/>
    </g>
  `),
};

export function getExerciseSvg(exerciseId, extraClass = '') {
  const fn = POSES[exerciseId];
  if (fn) return fn().replace('class="ex-svg "', `class="ex-svg ${extraClass}" `);
  return FRAME(`<circle cx="60" cy="54" r="22" stroke="${S.purple}" stroke-width="3"/>`).replace('class="ex-svg "', `class="ex-svg ${extraClass}" `);
}
