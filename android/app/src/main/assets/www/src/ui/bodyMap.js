/**
 * RitmaFit — Diagram SVG Tubuh Interaktif (Depan / Belakang) untuk Peta Beban Otot 7 Hari.
 * Adaptasi estetis panel visual tubuh dari referensi UI secara jujur:
 * bukan scan 3D medis dan bukan estimasi lemak tubuh.
 */

function heatColor(pct, isSelected) {
  if (isSelected) return { fill: 'rgba(255, 106, 26, 0.9)', stroke: '#FFB07A', glow: 'url(#glowOrange)' };
  if (pct >= 70) return { fill: 'rgba(255, 106, 26, 0.78)', stroke: '#FF985C', glow: 'url(#glowOrange)' };
  if (pct >= 35) return { fill: 'rgba(139, 92, 246, 0.72)', stroke: '#C4B5FD', glow: 'url(#glowPurple)' };
  if (pct > 0) return { fill: 'rgba(124, 92, 255, 0.36)', stroke: '#8B74FF', glow: '' };
  return { fill: 'rgba(42, 46, 63, 0.75)', stroke: 'rgba(255,255,255,0.1)', glow: '' };
}

export function renderBodyMapSvg({ regions = {}, side = 'front', selectedMuscle = null }) {
  const m = (id) => {
    const pct = regions[id]?.pct || 0;
    const isSel = selectedMuscle === id;
    const c = heatColor(pct, isSel);
    return `data-muscle="${id}" class="bm-region ${isSel ? 'selected' : ''}" fill="${c.fill}" stroke="${c.stroke}" stroke-width="${isSel ? 1.8 : 1}"`;
  };

  const silhouette = side === 'front'
    ? `
      <!-- Kepala & leher -->
      <circle cx="100" cy="30" r="14" fill="#2A2E3F" stroke="rgba(255,255,255,0.16)" stroke-width="1"/>
      <rect x="94" y="43" width="12" height="9" rx="4" fill="#262A39"/>
      <!-- Bahu -->
      <path d="M68 58 Q74 49 86 52 L84 68 L64 68 Z" ${m('bahu')}/>
      <path d="M132 58 Q126 49 114 52 L116 68 L136 68 Z" ${m('bahu')}/>
      <!-- Dada -->
      <path d="M84 54 Q100 50 116 54 L118 76 Q100 81 82 76 Z" ${m('dada')}/>
      <!-- Core / Perut -->
      <rect x="83" y="79" width="34" height="39" rx="9" ${m('core')}/>
      <path d="M90 92 H110 M90 104 H110 M100 82 V115" stroke="rgba(11,12,16,0.35)" stroke-width="1.3" stroke-linecap="round" pointer-events="none"/>
      <!-- Lengan kiri & kanan -->
      <path d="M63 70 L76 70 L71 106 L58 106 Z" ${m('lengan')}/>
      <path d="M137 70 L124 70 L129 106 L142 106 Z" ${m('lengan')}/>
      <path d="M58 109 L69 109 L64 139 L55 137 Z" ${m('lengan')}/>
      <path d="M142 109 L131 109 L136 139 L145 137 Z" ${m('lengan')}/>
      <circle cx="58" cy="144" r="5" fill="#252836"/>
      <circle cx="142" cy="144" r="5" fill="#252836"/>
      <!-- Pinggul bawah tipis -->
      <path d="M82 120 L118 120 L114 132 L86 132 Z" fill="#25293A" stroke="rgba(255,255,255,0.08)" stroke-width="0.8"/>
      <!-- Paha -->
      <path d="M80 132 L98 132 L95 186 L78 184 Z" ${m('paha')}/>
      <path d="M120 132 L102 132 L105 186 L122 184 Z" ${m('paha')}/>
      <!-- Lutut -->
      <circle cx="86" cy="191" r="6" fill="#232737"/>
      <circle cx="114" cy="191" r="6" fill="#232737"/>
      <!-- Betis -->
      <path d="M78 199 L94 199 L91 240 L81 240 Z" ${m('betis')}/>
      <path d="M122 199 L106 199 L109 240 L119 240 Z" ${m('betis')}/>
      <!-- Kaki -->
      <ellipse cx="83" cy="246" rx="8" ry="4" fill="#252836"/>
      <ellipse cx="117" cy="246" rx="8" ry="4" fill="#252836"/>
    `
    : `
      <!-- Kepala & leher belakang -->
      <circle cx="100" cy="30" r="14" fill="#2A2E3F" stroke="rgba(255,255,255,0.16)" stroke-width="1"/>
      <rect x="94" y="43" width="12" height="9" rx="4" fill="#262A39"/>
      <!-- Bahu belakang -->
      <path d="M68 58 Q74 49 86 52 L84 68 L64 68 Z" ${m('bahu')}/>
      <path d="M132 58 Q126 49 114 52 L116 68 L136 68 Z" ${m('bahu')}/>
      <!-- Punggung atas & bawah -->
      <path d="M84 53 Q100 49 116 53 L121 76 L113 114 L87 114 L79 76 Z" ${m('punggung')}/>
      <path d="M100 58 V110" stroke="rgba(11,12,16,0.38)" stroke-width="1.5" stroke-linecap="round" pointer-events="none"/>
      <!-- Lengan belakang -->
      <path d="M63 70 L76 70 L71 106 L58 106 Z" ${m('lengan')}/>
      <path d="M137 70 L124 70 L129 106 L142 106 Z" ${m('lengan')}/>
      <path d="M58 109 L69 109 L64 139 L55 137 Z" ${m('lengan')}/>
      <path d="M142 109 L131 109 L136 139 L145 137 Z" ${m('lengan')}/>
      <circle cx="58" cy="144" r="5" fill="#252836"/>
      <circle cx="142" cy="144" r="5" fill="#252836"/>
      <!-- Glute / Pinggul -->
      <path d="M81 117 L119 117 L122 141 Q109 148 100 142 Q91 148 78 141 Z" ${m('glute')}/>
      <path d="M100 119 V141" stroke="rgba(11,12,16,0.4)" stroke-width="1.4" pointer-events="none"/>
      <!-- Paha belakang / hamstring -->
      <path d="M79 145 L97 144 L95 186 L78 184 Z" ${m('paha')}/>
      <path d="M121 145 L103 144 L105 186 L122 184 Z" ${m('paha')}/>
      <!-- Belakang lutut -->
      <circle cx="86" cy="191" r="5.5" fill="#232737"/>
      <circle cx="114" cy="191" r="5.5" fill="#232737"/>
      <!-- Betis belakang -->
      <path d="M77 199 L95 199 L91 240 L81 240 Z" ${m('betis')}/>
      <path d="M123 199 L105 199 L109 240 L119 240 Z" ${m('betis')}/>
      <!-- Kaki -->
      <ellipse cx="83" cy="246" rx="8" ry="4" fill="#252836"/>
      <ellipse cx="117" cy="246" rx="8" ry="4" fill="#252836"/>
    `;

  return `
  <svg class="bodymap-svg" viewBox="0 0 200 272" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Peta beban otot ${side === 'front' ? 'depan' : 'belakang'}">
    <defs>
      <radialGradient id="bmSpotlight" cx="50%" cy="46%" r="50%">
        <stop offset="0%" stop-color="rgba(124, 92, 255, 0.34)"/>
        <stop offset="65%" stop-color="rgba(124, 92, 255, 0.06)"/>
        <stop offset="100%" stop-color="rgba(11, 12, 16, 0)"/>
      </radialGradient>
    </defs>
    <!-- Spotlight radial khas referensi -->
    <ellipse cx="100" cy="132" rx="86" ry="118" fill="url(#bmSpotlight)"/>
    <!-- Cincin lantai referensi -->
    <ellipse cx="100" cy="248" rx="76" ry="16" fill="none" stroke="rgba(255, 122, 47, 0.36)" stroke-width="1"/>
    <ellipse cx="100" cy="248" rx="54" ry="10" fill="none" stroke="rgba(124, 92, 255, 0.22)" stroke-width="0.9" stroke-dasharray="3 3"/>
    <circle cx="100" cy="264" r="3" fill="#FF6A1A"/>
    ${silhouette}
  </svg>`;
}
