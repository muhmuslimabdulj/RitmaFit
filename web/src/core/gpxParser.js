/**
 * RitmaFit — Parser & Generator GPX, TCX, dan CSV (tanpa library eksternal, berjalan di browser & Node).
 * Menghitung jarak Haversine, elevasi naik/turun, pace, durasi, dan estimasi kalori MET.
 */

import { estimateRunCalories } from './metEngine.js';
import { toLocalDateKey, formatPace } from './units.js';

const EARTH_RADIUS_M = 6371000;

/**
 * Hitung jarak permukaan bumi antara dua titik GPS dengan rumus Haversine (meter).
 */
export function haversineDistanceM(lat1, lon1, lat2, lon2) {
  const toRad = (deg) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const rLat1 = toRad(lat1);
  const rLat2 = toRad(lat2);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(rLat1) * Math.cos(rLat2) * Math.sin(dLon / 2) ** 2;
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0, 1 - a)));
  return EARTH_RADIUS_M * c;
}

function escapeXml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

function decodeXmlEntities(str) {
  return String(str ?? '')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&apos;/g, "'")
    .replace(/&amp;/g, '&');
}

function extractTagText(block, tagName) {
  const re = new RegExp(`<${tagName}(?:\\s[^>]*)?>([\\s\\S]*?)<\\/${tagName}>`, 'i');
  const m = re.exec(block);
  return m ? decodeXmlEntities(m[1].trim()) : null;
}

function extractAttr(tagStr, attrName) {
  const re = new RegExp(`${attrName}\\s*=\\s*["']([^"']+)["']`, 'i');
  const m = re.exec(tagStr);
  return m ? m[1].trim() : null;
}

/**
 * Hitung ringkasan trackpoints (jarak, elevasi, durasi, pace, kalori estimasi).
 */
export function summarizeTrackpoints(trackpoints = [], weightKg = 70, fallbackDurationSec = 0) {
  let distanceM = 0;
  let elevationGainM = 0;
  let elevationLossM = 0;
  let firstTime = null;
  let lastTime = null;

  for (let i = 0; i < trackpoints.length; i++) {
    const pt = trackpoints[i];
    if (pt.timeMs && Number.isFinite(pt.timeMs)) {
      if (firstTime === null || pt.timeMs < firstTime) firstTime = pt.timeMs;
      if (lastTime === null || pt.timeMs > lastTime) lastTime = pt.timeMs;
    }
    if (i > 0) {
      const prev = trackpoints[i - 1];
      const segDist = haversineDistanceM(prev.lat, prev.lon, pt.lat, pt.lon);
      // Filter lompatan GPS ekstrem tunggal (> 200 m antar titik berurutan hanya diabaikan jika NaN/negatif)
      if (Number.isFinite(segDist) && segDist >= 0 && segDist < 5000) {
        distanceM += segDist;
      }
      if (Number.isFinite(prev.ele) && Number.isFinite(pt.ele)) {
        const dEle = pt.ele - prev.ele;
        // Deadband kecil 0.8 m untuk meredam jitter barometrik/GPS
        if (dEle >= 0.8) elevationGainM += dEle;
        else if (dEle <= -0.8) elevationLossM += Math.abs(dEle);
      }
    }
  }

  const distanceKm = Number((distanceM / 1000).toFixed(3));
  const rawDur =
    firstTime !== null && lastTime !== null && lastTime > firstTime
      ? Math.round((lastTime - firstTime) / 1000)
      : Math.round(fallbackDurationSec || 0);
  // Jika GPX tidak memiliki timestamp sama sekali, estimasi kasar 6:30/km untuk pratinjau
  const durationSec = rawDur > 0 ? rawDur : distanceKm > 0 ? Math.round(distanceKm * 390) : 0;
  const durationEstimated = rawDur <= 0 && distanceKm > 0;

  const cal = estimateRunCalories({
    distanceKm,
    durationSec,
    weightKg,
    elevationGainM,
  });

  // Downsample trackpoints untuk penyimpanan lokal hemat ruang (maks 250 titik utk peta mini/ekspor)
  const storedPoints = downsamplePoints(trackpoints, 250).map((p) => ({
    lat: Number(p.lat.toFixed(6)),
    lon: Number(p.lon.toFixed(6)),
    ...(Number.isFinite(p.ele) ? { ele: Number(p.ele.toFixed(1)) } : {}),
    ...(p.time ? { time: p.time } : {}),
  }));

  return {
    distanceKm,
    durationSec,
    durationEstimated,
    elevationGainM: Math.round(elevationGainM),
    elevationLossM: Math.round(elevationLossM),
    paceLabel: formatPace(durationSec, distanceKm, 'km'),
    avgSpeedKmh: durationSec > 0 ? Number((distanceKm / (durationSec / 3600)).toFixed(2)) : 0,
    kcal: cal.kcal,
    avgMet: cal.metUsed,
    startTimeIso: firstTime !== null ? new Date(firstTime).toISOString() : null,
    pointCount: trackpoints.length,
    trackpoints: storedPoints,
  };
}

export function downsamplePoints(points = [], maxPoints = 250) {
  if (!points || points.length <= maxPoints) return points || [];
  const out = [];
  const step = (points.length - 1) / (maxPoints - 1);
  for (let i = 0; i < maxPoints; i++) {
    out.push(points[Math.round(i * step)]);
  }
  return out;
}

/**
 * Validasi dasar XML & parsing GPX string menjadi objek sesi siap simpan.
 * Mengembalikan { ok: true, data } atau { ok: false, errorCode, message }.
 */
export function parseGpx(xmlString, { weightKg = 70 } = {}) {
  const raw = String(xmlString || '').trim();
  if (!raw) {
    return { ok: false, errorCode: 'empty', message: 'File GPX kosong.' };
  }
  if (!raw.includes('<gpx') && !raw.includes('<trkpt') && !raw.includes('<rtept')) {
    return {
      ok: false,
      errorCode: 'invalid_format',
      message: 'Format file bukan GPX yang valid (tag <gpx> atau <trkpt> tidak ditemukan).',
    };
  }
  if (raw.includes('<!ENTITY') || (raw.includes('<trkpt') && !raw.includes('lat='))) {
    return {
      ok: false,
      errorCode: 'corrupt_xml',
      message: 'Struktur GPX korup atau atribut koordinat tidak lengkap.',
    };
  }

  // Ambil nama trek jika tersedia
  const name = extractTagText(raw, 'name') || 'Lari / Jalan GPX';
  const typeTag = (extractTagText(raw, 'type') || '').toLowerCase();

  // Tangkap pasangan tag <trkpt ...>...</trkpt> maupun self-closing <trkpt .../>
  const ptRegex = /<(trkpt|rtept)\b([^>]*?)(?:\/>|>([\s\S]*?)<\/\1>)/gi;
  const trackpoints = [];
  let match;
  while ((match = ptRegex.exec(raw)) !== null) {
    const attrs = match[2] || '';
    const body = match[3] || '';
    const lat = Number(extractAttr(attrs, 'lat'));
    const lon = Number(extractAttr(attrs, 'lon'));
    if (!Number.isFinite(lat) || !Number.isFinite(lon)) continue;
    if (lat < -90 || lat > 90 || lon < -180 || lon > 180) continue;

    const eleStr = extractTagText(body, 'ele');
    const ele = eleStr !== null && eleStr !== '' ? Number(eleStr) : NaN;
    const timeStr = extractTagText(body, 'time');
    const timeMs = timeStr ? Date.parse(timeStr) : NaN;

    trackpoints.push({
      lat,
      lon,
      ele: Number.isFinite(ele) ? ele : undefined,
      time: Number.isFinite(timeMs) ? new Date(timeMs).toISOString() : undefined,
      timeMs: Number.isFinite(timeMs) ? timeMs : undefined,
    });
  }

  if (trackpoints.length === 0) {
    return {
      ok: false,
      errorCode: 'no_points',
      message: 'Tidak ada titik koordinat GPS valid di dalam file GPX ini.',
    };
  }

  const summary = summarizeTrackpoints(trackpoints, weightKg);
  const startIso = summary.startTimeIso || new Date().toISOString();
  const isWalk = typeTag.includes('walk') || typeTag.includes('jalan') || (summary.avgSpeedKmh > 0 && summary.avgSpeedKmh < 6.4);

  return {
    ok: true,
    format: 'gpx',
    data: {
      title: name,
      type: 'run',
      category: 'kardio',
      exerciseId: isWalk ? 'brisk-walk' : 'jogging-lari',
      dateKey: toLocalDateKey(startIso),
      timestamp: startIso,
      distanceKm: summary.distanceKm,
      durationSec: summary.durationSec,
      durationEstimated: summary.durationEstimated,
      elevationGainM: summary.elevationGainM,
      elevationLossM: summary.elevationLossM,
      paceLabel: summary.paceLabel,
      avgSpeedKmh: summary.avgSpeedKmh,
      kcal: summary.kcal,
      avgMet: summary.avgMet,
      weightKgUsed: weightKg,
      pointCount: summary.pointCount,
      trackpoints: summary.trackpoints,
      notes: `Impor GPX (${summary.pointCount} titik GPS${summary.durationEstimated ? ', durasi estimasi' : ''})`,
      source: 'import_gpx',
    },
  };
}

/**
 * Parser TCX (Garmin TrainingCenterDatabase XML) dasar menjadi objek sesi.
 */
export function parseTcx(xmlString, { weightKg = 70 } = {}) {
  const raw = String(xmlString || '').trim();
  if (!raw) {
    return { ok: false, errorCode: 'empty', message: 'File TCX kosong.' };
  }
  if (!raw.includes('<TrainingCenterDatabase') && !raw.includes('<Trackpoint') && !raw.includes('<Activity')) {
    return {
      ok: false,
      errorCode: 'invalid_format',
      message: 'Format file bukan TCX yang valid.',
    };
  }

  const activityMatch = /<Activity\b([^>]*)>/i.exec(raw);
  const sport = activityMatch ? (extractAttr(activityMatch[1], 'Sport') || 'Running') : 'Running';
  const idTag = extractTagText(raw, 'Id');
  const lapTotalTime = Number(extractTagText(raw, 'TotalTimeSeconds')) || 0;
  const lapDistanceM = Number(extractTagText(raw, 'DistanceMeters')) || 0;
  const lapCalories = Number(extractTagText(raw, 'Calories')) || 0;

  const tpRegex = /<Trackpoint\b[^>]*>([\s\S]*?)<\/Trackpoint>/gi;
  const trackpoints = [];
  let tpMatch;
  while ((tpMatch = tpRegex.exec(raw)) !== null) {
    const body = tpMatch[1];
    const latStr = extractTagText(body, 'LatitudeDegrees');
    const lonStr = extractTagText(body, 'LongitudeDegrees');
    const altStr = extractTagText(body, 'AltitudeMeters');
    const timeStr = extractTagText(body, 'Time');
    if (latStr !== null && lonStr !== null) {
      const lat = Number(latStr);
      const lon = Number(lonStr);
      if (Number.isFinite(lat) && Number.isFinite(lon) && lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
        const ele = altStr !== null ? Number(altStr) : NaN;
        const timeMs = timeStr ? Date.parse(timeStr) : NaN;
        trackpoints.push({
          lat,
          lon,
          ele: Number.isFinite(ele) ? ele : undefined,
          time: Number.isFinite(timeMs) ? new Date(timeMs).toISOString() : undefined,
          timeMs: Number.isFinite(timeMs) ? timeMs : undefined,
        });
      }
    }
  }

  if (trackpoints.length === 0 && lapTotalTime <= 0 && lapDistanceM <= 0) {
    return {
      ok: false,
      errorCode: 'no_points',
      message: 'File TCX tidak memiliki trackpoint maupun ringkasan durasi/jarak yang valid.',
    };
  }

  let summary;
  if (trackpoints.length >= 2) {
    summary = summarizeTrackpoints(trackpoints, weightKg, lapTotalTime);
    if (summary.distanceKm < 0.01 && lapDistanceM > 0) {
      summary.distanceKm = Number((lapDistanceM / 1000).toFixed(3));
    }
  } else {
    const distanceKm = Number((lapDistanceM / 1000).toFixed(3));
    const durationSec = Math.round(lapTotalTime);
    const cal = estimateRunCalories({ distanceKm, durationSec, weightKg });
    summary = {
      distanceKm,
      durationSec,
      durationEstimated: false,
      elevationGainM: 0,
      elevationLossM: 0,
      paceLabel: formatPace(durationSec, distanceKm, 'km'),
      avgSpeedKmh: durationSec > 0 ? Number((distanceKm / (durationSec / 3600)).toFixed(2)) : 0,
      kcal: cal.kcal,
      avgMet: cal.metUsed,
      startTimeIso: idTag && Number.isFinite(Date.parse(idTag)) ? new Date(Date.parse(idTag)).toISOString() : null,
      pointCount: trackpoints.length,
      trackpoints,
    };
  }

  const startIso = summary.startTimeIso || (idTag && Number.isFinite(Date.parse(idTag)) ? new Date(Date.parse(idTag)).toISOString() : new Date().toISOString());
  const isWalk = /walk/i.test(sport);
  const title = isWalk ? 'Jalan Cepat TCX' : /biking|cycl/i.test(sport) ? 'Bersepeda TCX' : 'Lari / Jogging TCX';

  return {
    ok: true,
    format: 'tcx',
    data: {
      title,
      type: summary.distanceKm > 0 ? 'run' : 'workout',
      category: 'kardio',
      exerciseId: isWalk ? 'brisk-walk' : 'jogging-lari',
      dateKey: toLocalDateKey(startIso),
      timestamp: startIso,
      distanceKm: summary.distanceKm,
      durationSec: summary.durationSec,
      durationEstimated: summary.durationEstimated,
      elevationGainM: summary.elevationGainM,
      elevationLossM: summary.elevationLossM,
      paceLabel: summary.paceLabel,
      avgSpeedKmh: summary.avgSpeedKmh,
      kcal: summary.kcal,
      avgMet: summary.avgMet,
      hrOverrideKcal: lapCalories > 0 ? Math.round(lapCalories) : null,
      weightKgUsed: weightKg,
      pointCount: summary.pointCount,
      trackpoints: summary.trackpoints,
      notes: `Impor TCX (${sport}${lapCalories > 0 ? `, kalori file ${Math.round(lapCalories)} kkal` : ''})`,
      source: 'import_tcx',
    },
  };
}

/**
 * Generator GPX 1.1 XML valid dari sebuah sesi.
 */
export function generateGpx(workout) {
  const name = escapeXml(workout?.title || 'Sesi RitmaFit');
  const startIso = workout?.timestamp || new Date().toISOString();
  const points = Array.isArray(workout?.trackpoints) ? workout.trackpoints : [];

  const trkpts = points
    .filter((p) => Number.isFinite(p?.lat) && Number.isFinite(p?.lon))
    .map((p) => {
      const eleTag = Number.isFinite(p.ele) ? `\n        <ele>${Number(p.ele).toFixed(1)}</ele>` : '';
      const timeTag = p.time ? `\n        <time>${escapeXml(p.time)}</time>` : '';
      return `      <trkpt lat="${Number(p.lat).toFixed(6)}" lon="${Number(p.lon).toFixed(6)}">${eleTag}${timeTag}\n      </trkpt>`;
    })
    .join('\n');

  return `<?xml version="1.0" encoding="UTF-8"?>
<gpx version="1.1" creator="RitmaFit Offline PWA" xmlns="http://www.topografix.com/GPX/1/1">
  <metadata>
    <name>${name}</name>
    <time>${escapeXml(startIso)}</time>
  </metadata>
  <trk>
    <name>${name}</name>
    <type>${escapeXml(workout?.category || 'running')}</type>
    <trkseg>
${trkpts}
    </trkseg>
  </trk>
</gpx>`;
}

/**
 * Generator TCX XML valid dari sebuah sesi.
 */
export function generateTcx(workout) {
  const startIso = workout?.timestamp || new Date().toISOString();
  const totalSec = Math.max(1, Math.round(Number(workout?.durationSec) || 60));
  const totalDistM = Math.max(0, Math.round((Number(workout?.distanceKm) || 0) * 1000));
  const kcal = Math.max(0, Math.round(Number(workout?.kcal) || 0));
  const sport = /walk|jalan/i.test(workout?.title || '') ? 'Walking' : workout?.type === 'run' ? 'Running' : 'Other';

  const points = Array.isArray(workout?.trackpoints) ? workout.trackpoints : [];
  let cumDist = 0;
  const tps = points
    .filter((p) => Number.isFinite(p?.lat) && Number.isFinite(p?.lon))
    .map((p, idx, arr) => {
      if (idx > 0) {
        cumDist += haversineDistanceM(arr[idx - 1].lat, arr[idx - 1].lon, p.lat, p.lon);
      }
      const timeIso = p.time || new Date(Date.parse(startIso) + Math.round((idx / Math.max(1, arr.length - 1)) * totalSec * 1000)).toISOString();
      const altTag = Number.isFinite(p.ele) ? `\n            <AltitudeMeters>${Number(p.ele).toFixed(1)}</AltitudeMeters>` : '';
      return `          <Trackpoint>
            <Time>${escapeXml(timeIso)}</Time>
            <Position>
              <LatitudeDegrees>${Number(p.lat).toFixed(6)}</LatitudeDegrees>
              <LongitudeDegrees>${Number(p.lon).toFixed(6)}</LongitudeDegrees>
            </Position>${altTag}
            <DistanceMeters>${cumDist.toFixed(1)}</DistanceMeters>
          </Trackpoint>`;
    })
    .join('\n');

  const trackBlock = tps
    ? `\n        <Track>\n${tps}\n        </Track>`
    : '';

  return `<?xml version="1.0" encoding="UTF-8"?>
<TrainingCenterDatabase xmlns="http://www.garmin.com/xmlschemas/TrainingCenterDatabase/v2">
  <Activities>
    <Activity Sport="${sport}">
      <Id>${escapeXml(startIso)}</Id>
      <Lap StartTime="${escapeXml(startIso)}">
        <TotalTimeSeconds>${totalSec}</TotalTimeSeconds>
        <DistanceMeters>${totalDistM}</DistanceMeters>
        <Calories>${kcal}</Calories>
        <Intensity>Active</Intensity>
        <TriggerMethod>Manual</TriggerMethod>${trackBlock}
      </Lap>
      <Notes>${escapeXml(workout?.notes || workout?.title || 'Diekspor dari RitmaFit')}</Notes>
    </Activity>
  </Activities>
</TrainingCenterDatabase>`;
}

/**
 * Helper CSV RFC 4180 + UTF-8 BOM agar karakter Indonesia & angka rapi di Excel/Sheets.
 */
function csvCell(val) {
  const s = String(val ?? '');
  if (/[",\r\n]/.test(s)) {
    return `"${s.replace(/"/g, '""')}"`;
  }
  return s;
}

export function rowsToCsv(headers, rows) {
  const lines = [headers.map(csvCell).join(',')];
  for (const row of rows) {
    lines.push(row.map(csvCell).join(','));
  }
  return `\uFEFF${lines.join('\r\n')}`;
}

export function exportWeightsCsv(weightPoints = [], profileName = 'Pengguna') {
  const headers = [
    'profil',
    'tanggal',
    'berat_kg',
    'ema_7_hari_kg',
    'ema_14_hari_kg',
    'sma_7_hari_kg',
    'delta_hari_kg',
    'sudah_bab',
    'baru_bak',
    'tinggi_garam_karbo',
    'fluktuasi_terdeteksi',
    'catatan',
  ];
  const rows = weightPoints.map((p) => [
    profileName,
    p.dateKey,
    Number(p.weightKg).toFixed(2),
    Number(p.ema7 ?? p.weightKg).toFixed(2),
    Number(p.ema14 ?? p.weightKg).toFixed(2),
    Number(p.sma7 ?? p.weightKg).toFixed(2),
    Number(p.noise?.deltaFromPrevKg ?? 0).toFixed(2),
    p.bowelMovement ? 'Ya' : 'Tidak',
    p.urinated ? 'Ya' : 'Tidak',
    p.highSaltCarb ? 'Ya' : 'Tidak',
    p.noise?.isNoise ? p.noise.label : 'Normal',
    p.note || '',
  ]);
  return rowsToCsv(headers, rows);
}

export function exportWorkoutsCsv(workouts = [], profileName = 'Pengguna') {
  const headers = [
    'profil',
    'tanggal',
    'judul',
    'kategori',
    'tipe',
    'durasi_detik',
    'jarak_km',
    'elevasi_naik_m',
    'kalori_kkal',
    'met_rata_rata',
    'berat_aktif_kg',
    'rpe',
    'sumber',
    'catatan',
  ];
  const rows = [...workouts]
    .sort((a, b) => String(b.dateKey).localeCompare(String(a.dateKey)))
    .map((w) => [
      profileName,
      w.dateKey,
      w.title,
      w.category || '',
      w.type || 'workout',
      Math.round(Number(w.durationSec) || 0),
      Number(w.distanceKm || 0).toFixed(2),
      Math.round(Number(w.elevationGainM) || 0),
      Math.round(Number(w.kcal) || 0),
      Number(w.avgMet || 0).toFixed(2),
      Number(w.weightKgUsed || 0).toFixed(2),
      w.rpe || '',
      w.source || 'guided',
      w.notes || '',
    ]);
  return rowsToCsv(headers, rows);
}

export function exportDailySummaryCsv(weightPoints = [], workouts = [], intakeLogs = [], profileName = 'Pengguna') {
  const byDay = new Map();
  for (const p of weightPoints) {
    byDay.set(p.dateKey, {
      dateKey: p.dateKey,
      weightKg: p.weightKg,
      ema7: p.ema7,
      kcalBurn: 0,
      workoutMin: 0,
      distanceKm: 0,
      sessions: 0,
      intakeKcal: '',
    });
  }
  for (const w of workouts) {
    const cur = byDay.get(w.dateKey) || {
      dateKey: w.dateKey,
      weightKg: '',
      ema7: '',
      kcalBurn: 0,
      workoutMin: 0,
      distanceKm: 0,
      sessions: 0,
      intakeKcal: '',
    };
    cur.kcalBurn += Number(w.kcal) || 0;
    cur.workoutMin += (Number(w.durationSec) || 0) / 60;
    cur.distanceKm += Number(w.distanceKm) || 0;
    cur.sessions += 1;
    byDay.set(w.dateKey, cur);
  }
  for (const l of intakeLogs || []) {
    if (!l?.dateKey) continue;
    const cur = byDay.get(l.dateKey) || {
      dateKey: l.dateKey,
      weightKg: '',
      ema7: '',
      kcalBurn: 0,
      workoutMin: 0,
      distanceKm: 0,
      sessions: 0,
      intakeKcal: '',
    };
    cur.intakeKcal = Number(l.kcal) || '';
    byDay.set(l.dateKey, cur);
  }

  const sorted = [...byDay.values()].sort((a, b) => a.dateKey.localeCompare(b.dateKey));
  const headers = ['profil', 'tanggal', 'berat_kg', 'ema7_kg', 'sesi_latihan', 'durasi_menit', 'jarak_km', 'kalori_latihan_kkal', 'asupan_kkal'];
  const rows = sorted.map((d) => [
    profileName,
    d.dateKey,
    d.weightKg !== '' ? Number(d.weightKg).toFixed(2) : '',
    d.ema7 !== '' ? Number(d.ema7).toFixed(2) : '',
    d.sessions,
    Math.round(d.workoutMin),
    Number(d.distanceKm).toFixed(2),
    Math.round(d.kcalBurn),
    d.intakeKcal,
  ]);
  return rowsToCsv(headers, rows);
}

/**
 * Hitung rute mini SVG polyline dari trackpoints.
 */
export function projectTrackToSvgPath(trackpoints = [], width = 120, height = 56, pad = 6) {
  const pts = (trackpoints || []).filter((p) => Number.isFinite(p?.lat) && Number.isFinite(p?.lon));
  if (pts.length < 2) return null;
  let minLat = Infinity, maxLat = -Infinity, minLon = Infinity, maxLon = -Infinity;
  for (const p of pts) {
    if (p.lat < minLat) minLat = p.lat;
    if (p.lat > maxLat) maxLat = p.lat;
    if (p.lon < minLon) minLon = p.lon;
    if (p.lon > maxLon) maxLon = p.lon;
  }
  const latSpan = Math.max(0.0001, maxLat - minLat);
  const lonSpan = Math.max(0.0001, maxLon - minLon);
  const innerW = Math.max(10, width - pad * 2);
  const innerH = Math.max(10, height - pad * 2);
  const scale = Math.min(innerW / lonSpan, innerH / latSpan);
  const offsetX = pad + (innerW - lonSpan * scale) / 2;
  const offsetY = pad + (innerH - latSpan * scale) / 2;

  const coords = pts.map((p) => {
    const x = offsetX + (p.lon - minLon) * scale;
    const y = offsetY + (maxLat - p.lat) * scale;
    return [Number(x.toFixed(1)), Number(y.toFixed(1))];
  });
  return {
    d: coords.map((c, i) => `${i === 0 ? 'M' : 'L'}${c[0]},${c[1]}`).join(' '),
    start: coords[0],
    end: coords[coords.length - 1],
  };
}
