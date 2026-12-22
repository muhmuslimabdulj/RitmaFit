/**
 * RitmaFit — Komponen Grafik SVG Murni (Ring Konsentris, Tren Berat EMA/SMA, Kalori Mingguan, Segmented Bar).
 * Tanpa ketergantungan library chart eksternal.
 */

import { fromKg, formatShortDateId } from '../core/units.js';

/**
 * Multi-Ring Progress Card SVG (3 cincin konsentris khas gambar referensi).
 */
export function renderConcentricRingsSvg(rings = []) {
  // rings: [{ pct: 0..100, color: '#FF6A1A', track: 'rgba(...)' }] x 3 (outer, middle, inner)
  const size = 196;
  const cx = size / 2;
  const cy = size / 2;
  const radii = [82, 62, 42];
  const strokeW = 14;

  const circles = radii.map((r, i) => {
    const ring = rings[i] || { pct: 0, color: '#FF6A1A', track: 'rgba(255,255,255,0.06)' };
    const pct = Math.max(0, Math.min(100, Number(ring.pct) || 0));
    const circ = 2 * Math.PI * r;
    const offset = circ * (1 - pct / 100);
    return `
      <circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="${ring.track}" stroke-width="${strokeW}" />
      ${pct > 0 ? `<circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="${ring.color}" stroke-width="${strokeW}"
        stroke-linecap="round" stroke-dasharray="${circ.toFixed(2)}" stroke-dashoffset="${offset.toFixed(2)}"
        transform="rotate(-90 ${cx} ${cy})" class="ring-progress" />` : ''}
    `;
  }).join('');

  return `<svg class="rings-svg" viewBox="0 0 ${size} ${size}" aria-hidden="true">${circles}</svg>`;
}

/**
 * Segmented bar bergaya kartu "Fitness Test" dari referensi UI.
 */
export function renderSegmentedBar({ valueRatio = 0.5, segments = 12, labelLeft = '', labelRight = '' }) {
  const clamped = Math.max(0, Math.min(1, valueRatio));
  const activeIdx = Math.min(segments - 1, Math.floor(clamped * segments));
  const blocks = [];
  for (let i = 0; i < segments; i++) {
    let cls = 'seg-block';
    if (i <= activeIdx) {
      if (i < Math.floor(segments * 0.45)) cls += ' seg-orange';
      else if (i < Math.floor(segments * 0.78)) cls += ' seg-purple';
      else cls += ' seg-warn';
    }
    const marker = i === activeIdx ? '<span class="seg-marker"></span>' : '';
    blocks.push(`<div class="${cls}">${marker}</div>`);
  }
  return `
    <div class="seg-bar-wrap">
      <div class="seg-bar">${blocks.join('')}</div>
      ${labelLeft || labelRight ? `<div class="seg-labels"><span>${labelLeft}</span><span>${labelRight}</span></div>` : ''}
    </div>`;
}

/**
 * Grafik tren berat badan SVG interaktif: titik mentah, EMA-7 (oranye), EMA-14 (ungu), SMA-7 (putus-putus), dan garis target.
 */
export function renderWeightTrendChartSvg({
  points = [],
  unit = 'kg',
  shortGoalKg = null,
  longGoalKg = null,
  showSma = true,
  selectedIdx = null,
}) {
  if (!points || points.length === 0) {
    return `<div class="chart-empty">Belum ada data berat untuk ditampilkan. Catat timbangan pertama Anda.</div>`;
  }

  const w = 360;
  const h = 210;
  const padL = 42;
  const padR = 14;
  const padT = 18;
  const padB = 30;
  const innerW = w - padL - padR;
  const innerH = h - padT - padB;

  const values = [];
  for (const p of points) {
    values.push(fromKg(p.weightKg, unit), fromKg(p.ema7, unit), fromKg(p.ema14, unit));
  }
  if (Number.isFinite(shortGoalKg) && points.length >= 3) {
    const g = fromKg(shortGoalKg, unit);
    const minData = Math.min(...values);
    const maxData = Math.max(...values);
    if (Math.abs(g - minData) <= (unit === 'lb' ? 14 : 6.5) || Math.abs(g - maxData) <= (unit === 'lb' ? 14 : 6.5)) {
      values.push(g);
    }
  }

  let minV = Math.min(...values);
  let maxV = Math.max(...values);
  const margin = Math.max(unit === 'lb' ? 1.0 : 0.45, (maxV - minV) * 0.14);
  minV -= margin;
  maxV += margin;
  const spanV = Math.max(0.5, maxV - minV);

  const xOf = (idx) => (points.length === 1 ? padL + innerW / 2 : padL + (idx / (points.length - 1)) * innerW);
  const yOf = (val) => padT + ((maxV - val) / spanV) * innerH;

  const makePath = (getter) =>
    points.map((p, i) => `${i === 0 ? 'M' : 'L'}${xOf(i).toFixed(1)},${yOf(fromKg(getter(p), unit)).toFixed(1)}`).join(' ');

  // Horizontal gridlines (4)
  const grids = [];
  for (let i = 0; i <= 3; i++) {
    const val = minV + (spanV * i) / 3;
    const y = yOf(val);
    grids.push(`
      <line x1="${padL}" y1="${y.toFixed(1)}" x2="${w - padR}" y2="${y.toFixed(1)}" stroke="rgba(255,255,255,0.06)" stroke-width="1"/>
      <text x="${padL - 6}" y="${(y + 3.5).toFixed(1)}" text-anchor="end" fill="#6F768C" font-size="9.5">${val.toFixed(1)}</text>
    `);
  }

  // Goal line (shortGoalKg)
  let goalLines = '';
  for (const [gk, lbl, col] of [[shortGoalKg, 'Target 1', 'rgba(255,106,26,0.45)'], [longGoalKg, 'Target 2', 'rgba(124,92,255,0.45)']]) {
    if (!Number.isFinite(gk)) continue;
    const gv = fromKg(gk, unit);
    if (gv >= minV && gv <= maxV) {
      const gy = yOf(gv);
      goalLines += `
        <line x1="${padL}" y1="${gy.toFixed(1)}" x2="${w - padR}" y2="${gy.toFixed(1)}" stroke="${col}" stroke-width="1" stroke-dasharray="4 3"/>
        <text x="${w - padR}" y="${(gy - 4).toFixed(1)}" text-anchor="end" fill="${col}" font-size="8.5">${lbl}: ${gv.toFixed(1)}</text>
      `;
    }
  }

  // Area fill under EMA-7
  const ema7Path = makePath((p) => p.ema7);
  const ema14Path = makePath((p) => p.ema14);
  const sma7Path = showSma ? makePath((p) => p.sma7) : '';
  const areaPath = `${ema7Path} L${xOf(points.length - 1).toFixed(1)},${(padT + innerH).toFixed(1)} L${xOf(0).toFixed(1)},${(padT + innerH).toFixed(1)} Z`;

  // X-axis labels (maks 4)
  const labelIndices = points.length <= 4
    ? points.map((_, i) => i)
    : [0, Math.floor((points.length - 1) / 3), Math.floor(((points.length - 1) * 2) / 3), points.length - 1];
  const xLabels = labelIndices.map((idx) => {
    const anchor = idx === 0 ? 'start' : idx === points.length - 1 ? 'end' : 'middle';
    return `<text x="${xOf(idx).toFixed(1)}" y="${h - 8}" text-anchor="${anchor}" fill="#7A8198" font-size="9.5">${formatShortDateId(points[idx].dateKey)}</text>`;
  }).join('');

  // Raw dots + hit targets
  const dots = points.map((p, i) => {
    const cx = xOf(i);
    const cy = yOf(fromKg(p.weightKg, unit));
    const isNoise = Boolean(p.noise?.isNoise);
    const isSel = selectedIdx === i;
    return `
      <circle cx="${cx.toFixed(1)}" cy="${cy.toFixed(1)}" r="${isSel ? 5.2 : isNoise ? 4 : 2.8}"
        fill="${isNoise ? '#FFB020' : '#E6E9F4'}" stroke="${isNoise ? '#FF6A1A' : '#0B0C10'}" stroke-width="${isSel ? 2 : 1.2}"/>
      <circle cx="${cx.toFixed(1)}" cy="${cy.toFixed(1)}" r="12" fill="transparent" class="chart-hit" data-idx="${i}" style="cursor:pointer"/>
    `;
  }).join('');

  const selGuide = selectedIdx !== null && points[selectedIdx]
    ? `<line x1="${xOf(selectedIdx).toFixed(1)}" y1="${padT}" x2="${xOf(selectedIdx).toFixed(1)}" y2="${padT + innerH}" stroke="rgba(255,255,255,0.22)" stroke-width="1" stroke-dasharray="2 2"/>`
    : '';

  return `
  <svg class="trend-chart-svg" viewBox="0 0 ${w} ${h}" role="img" aria-label="Grafik tren berat badan EMA 7 dan 14 hari">
    <defs>
      <linearGradient id="emaAreaGrad" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="rgba(255, 106, 26, 0.24)"/>
        <stop offset="100%" stop-color="rgba(255, 106, 26, 0)"/>
      </linearGradient>
    </defs>
    ${grids.join('')}
    ${goalLines}
    <path d="${areaPath}" fill="url(#emaAreaGrad)"/>
    ${showSma ? `<path d="${sma7Path}" fill="none" stroke="rgba(255,255,255,0.34)" stroke-width="1.2" stroke-dasharray="3 3"/>` : ''}
    <path d="${ema14Path}" fill="none" stroke="#9B7BFF" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="${ema7Path}" fill="none" stroke="#FF7A2F" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/>
    ${selGuide}
    ${dots}
    ${xLabels}
  </svg>`;
}

/**
 * Grafik batang kalori mingguan (4 minggu terakhir).
 */
export function renderWeeklyBurnChartSvg(weeks = []) {
  if (!weeks || weeks.length === 0) return '';
  const w = 340;
  const h = 136;
  const padL = 12;
  const padR = 12;
  const padT = 22;
  const padB = 28;
  const maxVal = Math.max(400, ...weeks.map((wk) => wk.kcal));
  const barGap = 14;
  const count = weeks.length;
  const barW = (w - padL - padR - barGap * (count - 1)) / count;

  const bars = weeks.map((wk, i) => {
    const x = padL + i * (barW + barGap);
    const barH = Math.max(6, (wk.kcal / maxVal) * (h - padT - padB));
    const y = h - padB - barH;
    const isCurrent = i === count - 1;
    return `
      <rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${barW.toFixed(1)}" height="${barH.toFixed(1)}"
        rx="8" fill="${isCurrent ? '#FF6A1A' : '#3C3665'}" opacity="${isCurrent ? '1' : '0.9'}"/>
      <text x="${(x + barW / 2).toFixed(1)}" y="${(y - 6).toFixed(1)}" text-anchor="middle"
        fill="${isCurrent ? '#FFB07A' : '#9CA3B8'}" font-size="10" font-weight="600">${Math.round(wk.kcal)}</text>
      <text x="${(x + barW / 2).toFixed(1)}" y="${h - 10}" text-anchor="middle"
        fill="#7E859C" font-size="9.5">${wk.label}</text>
    `;
  }).join('');

  return `<svg class="bar-chart-svg" viewBox="0 0 ${w} ${h}" role="img" aria-label="Grafik kalori terbakar per minggu">${bars}</svg>`;
}
