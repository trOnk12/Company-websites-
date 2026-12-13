import cairocffi as cairo, math, subprocess, sys

W, H, FPS, DUR = 1200, 676, 30, 12.0
N = int(FPS * DUR)
FONT = "Inter"

BG = (0.059, 0.067, 0.086)
CARD = (0.106, 0.118, 0.149)
LINE = (0.22, 0.24, 0.29)
TXT = (0.95, 0.95, 0.97)
MUTED = (0.62, 0.65, 0.72)

def hexc(h):
    h = h.lstrip('#'); return tuple(int(h[i:i+2], 16) / 255 for i in (0, 2, 4))

# (app, action, output, color)
NODES = [
    ("Google Drive", "Wrzucasz nagranie rolki", "rolka.mp4", hexc("#4f9cf9")),
    ("Claude AI", "Transkrypcja + opis + hashtagi", "3 wersje opisu", hexc("#d97757")),
    ("Canva", "Okładka i karuzela z szablonu", "5 grafik", hexc("#a78bfa")),
    ("Notion", "Wpis w kalendarzu treści", "status: do akceptacji", hexc("#e5e7eb")),
    ("Instagram / Facebook", "Publikacja o najlepszej godzinie", "zaplanowano 18:00", hexc("#f472b6")),
    ("Gmail", "Raport tygodniowy wyników", "wysłano w poniedziałek", hexc("#34d399")),
]
NW, NH = 300, 132
XS = [90, 450, 810]
Y1, Y2 = 190, 420
POS = [(XS[0], Y1), (XS[1], Y1), (XS[2], Y1), (XS[2], Y2), (XS[1], Y2), (XS[0], Y2)]

T0 = 1.0          # nodes start
STEP = 1.45       # seconds per node
def ease(x):
    x = max(0, min(1, x)); return x * x * (3 - 2 * x)

def rrect(c, x, y, w, h, r):
    c.new_sub_path()
    c.arc(x + w - r, y + r, r, -math.pi / 2, 0)
    c.arc(x + w - r, y + h - r, r, 0, math.pi / 2)
    c.arc(x + r, y + h - r, r, math.pi / 2, math.pi)
    c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi)
    c.close_path()

def text(c, s, x, y, size, col, bold=False, alpha=1, align="left"):
    c.select_font_face(FONT, cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD if bold else cairo.FONT_WEIGHT_NORMAL)
    c.set_font_size(size)
    w = c.text_extents(s)[4]
    if align == "center": x -= w / 2
    c.set_source_rgba(*col, alpha); c.move_to(x, y); c.show_text(s)

def path_pts(i):
    """connector from node i to i+1"""
    (x1, y1), (x2, y2) = POS[i], POS[i + 1]
    if y1 == y2:
        if x2 > x1: return [(x1 + NW, y1 + NH / 2), (x2, y2 + NH / 2)]
        return [(x1, y1 + NH / 2), (x2 + NW, y2 + NH / 2)]
    return [(x1 + NW / 2, y1 + NH), (x2 + NW / 2, y2)]

def lerp(a, b, t): return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)

def frame(t):
    s = cairo.ImageSurface(cairo.FORMAT_RGB24, W, H)
    c = cairo.Context(s)
    c.set_source_rgb(*BG); c.paint()
    # subtle grid dots
    c.set_source_rgba(1, 1, 1, 0.035)
    for gx in range(20, W, 40):
        for gy in range(20, H, 40):
            c.arc(gx, gy, 1.2, 0, 2 * math.pi); c.fill()

    a = ease(t / 0.6)
    text(c, "AUTOMATYZACJA · POZIOM ZAAWANSOWANY", 90, 78, 15, hexc("#d97757"), True, a)
    text(c, "System treści na autopilocie", 90, 122, 38, TXT, True, a)
    text(c, "Ty nagrywasz rolkę. Resztę robi AI i Twoje aplikacje.", 90, 155, 18, MUTED, False, a)

    # connectors
    for i in range(5):
        p = path_pts(i)
        c.set_line_width(2.5)
        c.set_source_rgba(*LINE, 1); c.set_dash([6, 6])
        c.move_to(*p[0]); c.line_to(*p[1]); c.stroke(); c.set_dash([])
        st = T0 + i * STEP + 0.75
        prog = ease((t - st) / 0.7)
        if prog > 0:
            col = NODES[i + 1][3]
            q = lerp(p[0], p[1], prog)
            c.set_source_rgba(*col, 0.9); c.set_line_width(3)
            c.move_to(*p[0]); c.line_to(*q); c.stroke()
            if prog < 1:
                g = cairo.RadialGradient(q[0], q[1], 0, q[0], q[1], 22)
                g.add_color_stop_rgba(0, *col, 0.9); g.add_color_stop_rgba(1, *col, 0)
                c.set_source(g); c.arc(q[0], q[1], 22, 0, 2 * math.pi); c.fill()
                c.set_source_rgb(1, 1, 1); c.arc(q[0], q[1], 4.5, 0, 2 * math.pi); c.fill()

    # nodes
    for i, (app, act, out, col) in enumerate(NODES):
        x, y = POS[i]
        appear = ease((t - (T0 + i * STEP - 0.6)) / 0.5) if i else ease((t - 0.5) / 0.5)
        active = ease((t - (T0 + i * STEP)) / 0.35)
        done = ease((t - (T0 + i * STEP + 0.6)) / 0.3)
        al = 0.25 + 0.75 * appear
        if active > 0:
            pulse = 0.5 + 0.5 * math.sin(t * 5) if done < 1 else 0.6
            c.set_source_rgba(*col, 0.18 * active * (0.6 + 0.4 * pulse))
            rrect(c, x - 8, y - 8, NW + 16, NH + 16, 22); c.fill()
        c.set_source_rgba(*CARD, 1); rrect(c, x, y, NW, NH, 16); c.fill()
        c.set_line_width(2)
        c.set_source_rgba(*(col if active > 0 else LINE), max(al * (0.35 + 0.65 * active), 0.35))
        rrect(c, x, y, NW, NH, 16); c.stroke()
        # number badge
        c.set_source_rgba(*col, al); c.arc(x + 30, y + 32, 14, 0, 2 * math.pi); c.fill()
        text(c, str(i + 1), x + 30, y + 37.5, 15, BG, True, al, "center")
        text(c, app, x + 54, y + 38, 19, TXT, True, al)
        text(c, act, x + 20, y + 76, 15, MUTED, False, al)
        if done > 0:
            c.set_source_rgba(*col, 0.15 * done); rrect(c, x + 20, y + 92, NW - 40, 26, 8); c.fill()
            # check mark
            c.set_source_rgba(*col, done); c.set_line_width(2.5)
            c.move_to(x + 30, y + 105); c.line_to(x + 35, y + 110); c.line_to(x + 43, y + 100); c.stroke()
            text(c, out, x + 52, y + 110, 14, TXT, True, done)

    # final banner
    fin = T0 + 5 * STEP + 0.9
    b = ease((t - fin) / 0.5) * (1 - ease((t - (DUR - 0.5)) / 0.4))
    if b > 0:
        c.set_source_rgba(*hexc("#d97757"), 0.95 * b)
        rrect(c, W / 2 - 300, H - 78, 600, 50, 25); c.fill()
        text(c, "Gotowe: 1 nagranie → post, grafiki, publikacja i raport", W / 2, H - 46, 17, (1, 1, 1), True, b, "center")
    # global fade at loop end
    fade = ease((t - (DUR - 0.45)) / 0.45)
    if fade > 0:
        c.set_source_rgba(*BG, fade); c.paint()
    s.flush()
    return s

if __name__ == "__main__":
    if len(sys.argv) > 1:   # stills
        for tt in sys.argv[1:]:
            frame(float(tt)).write_to_png(f"still_{tt}.png")
        sys.exit()
    p = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgra",
                          "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-preset", "veryfast",
                          "-crf", "18", "-pix_fmt", "yuv420p", "-movflags", "+faststart", "tmp_demo.mp4"],
                         stdin=subprocess.PIPE)
    for k in range(N):
        p.stdin.write(bytes(frame(k / FPS).get_data()))
    p.stdin.close(); sys.exit(p.wait())
