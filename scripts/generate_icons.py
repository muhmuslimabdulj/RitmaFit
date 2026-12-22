import struct
import zlib
import math
import os

def make_icon(size, out_path):
    cx = cy = size / 2.0
    r_corner = size * 0.22
    r_outer = size * 0.31
    w_outer = size * 0.056
    r_inner = size * 0.205
    w_inner = size * 0.048

    raw = bytearray()
    for y in range(size):
        raw.append(0)  # filter type None
        for x in range(size):
            px = x + 0.5
            py = y + 0.5
            # Rounded square mask
            dx_box = max(abs(px - cx) - (size / 2.0 - r_corner), 0.0)
            dy_box = max(abs(py - cy) - (size / 2.0 - r_corner), 0.0)
            dist_box = math.hypot(dx_box, dy_box)
            if dist_box > r_corner + 0.8:
                raw.extend((0, 0, 0, 0))
                continue
            alpha = 255 if dist_box <= r_corner - 0.5 else int(255 * max(0.0, min(1.0, (r_corner + 0.8 - dist_box) / 1.3)))

            # Background obsidian + subtle indigo top-right radial glow
            g_dist = math.hypot(px - size * 0.72, py - size * 0.20) / (size * 0.72)
            glow = max(0.0, 1.0 - g_dist) ** 1.7
            br = int(11 + glow * 34)
            bg = int(12 + glow * 22)
            bb = int(16 + glow * 64)

            dx = px - cx
            dy = py - cy
            d = math.hypot(dx, dy)
            ang = (math.degrees(math.atan2(dy, dx)) + 90.0) % 360.0  # 0 at top

            r, g, b = br, bg, bb

            # Outer ring track + orange arc (0..265 deg)
            od = abs(d - r_outer) - w_outer / 2.0
            if od < 1.0:
                cov = max(0.0, min(1.0, 1.0 - od / 1.2))
                if ang <= 265:
                    t = ang / 265.0
                    or_, og, ob = 255 - t * 30, 138 - t * 58, 61 - t * 42
                    r = int(r * (1 - cov) + or_ * cov)
                    g = int(g * (1 - cov) + og * cov)
                    b = int(b * (1 - cov) + ob * cov)
                else:
                    r = int(r * (1 - cov * 0.14) + 255 * cov * 0.14)
                    g = int(g * (1 - cov * 0.14) + 255 * cov * 0.14)
                    b = int(b * (1 - cov * 0.14) + 255 * cov * 0.14)

            # Inner ring track + purple arc (210..360 and 0..135)
            id_ = abs(d - r_inner) - w_inner / 2.0
            if id_ < 1.0:
                cov = max(0.0, min(1.0, 1.0 - id_ / 1.2))
                in_arc = (ang >= 215 or ang <= 135)
                if in_arc:
                    pr, pg, pb = 160, 88, 250
                    r = int(r * (1 - cov) + pr * cov)
                    g = int(g * (1 - cov) + pg * cov)
                    b = int(b * (1 - cov) + pb * cov)
                else:
                    r = int(r * (1 - cov * 0.12) + 255 * cov * 0.12)
                    g = int(g * (1 - cov * 0.12) + 255 * cov * 0.12)
                    b = int(b * (1 - cov * 0.12) + 255 * cov * 0.12)

            # Crisp white heartbeat polyline in center
            segs = [
                ((0.36, 0.53), (0.44, 0.53)),
                ((0.44, 0.53), (0.48, 0.42)),
                ((0.48, 0.42), (0.53, 0.60)),
                ((0.53, 0.60), (0.57, 0.49)),
                ((0.57, 0.49), (0.64, 0.49)),
            ]
            line_w = size * 0.019
            min_seg = 9999.0
            for (x1, y1), (x2, y2) in segs:
                ax, ay, bx, by = x1 * size, y1 * size, x2 * size, y2 * size
                vx, vy = bx - ax, by - ay
                denom = vx * vx + vy * vy
                t = max(0.0, min(1.0, ((px - ax) * vx + (py - ay) * vy) / denom))
                dist_s = math.hypot(px - (ax + t * vx), py - (ay + t * vy))
                if dist_s < min_seg:
                    min_seg = dist_s
            ld = min_seg - line_w
            if ld < 1.0:
                cov = max(0.0, min(1.0, 1.0 - ld / 1.2))
                r = int(r * (1 - cov) + 250 * cov)
                g = int(g * (1 - cov) + 251 * cov)
                b = int(b * (1 - cov) + 255 * cov)

            raw.extend((max(0, min(255, r)), max(0, min(255, g)), max(0, min(255, b)), alpha))

    def chunk(ctype, data):
        c = ctype + data
        return struct.pack(">I", len(data)) + c + struct.pack(">I", zlib.crc32(c) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    with open(out_path, "wb") as f:
        f.write(png)
    print(f"Generated {out_path} ({len(png)} bytes)")

make_icon(192, "/home/antigravity/RitmaFit/web/assets/icon-192.png")
make_icon(512, "/home/antigravity/RitmaFit/web/assets/icon-512.png")
