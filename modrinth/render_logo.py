import zlib, struct, math, sys

def png(path, w, h, px):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        raw.extend(px[y*w*4:(y+1)*w*4])
    def chunk(t, d): return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)
    data = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(bytes(raw), 9)) + chunk(b'IEND', b'')
    open(path, 'wb').write(data)

class Canvas:
    def __init__(self, w, h, ss=3):
        self.w, self.h, self.ss = w, h, ss
        self.W, self.H = w*ss, h*ss
        self.buf = [[0.0, 0.0, 0.0, 0.0] for _ in range(self.W*self.H)]
    def blend(self, i, c, a):
        d = self.buf[i]; ia = 1 - a
        oa = a + d[3]*ia
        if oa <= 0: return
        for k in range(3): d[k] = (c[k]*a + d[k]*d[3]*ia) / oa
        d[3] = oa
    def poly(self, pts, c, a=1.0):
        s = self.ss; P = [(x*s, y*s) for x, y in pts]
        ys = [p[1] for p in P]; y0 = max(0, int(min(ys))); y1 = min(self.H-1, int(max(ys))+1)
        n = len(P)
        for y in range(y0, y1+1):
            fy = y + 0.5; xs = []
            for k in range(n):
                (ax, ay), (bx, by) = P[k], P[(k+1) % n]
                if (ay <= fy < by) or (by <= fy < ay):
                    xs.append(ax + (fy-ay)*(bx-ax)/(by-ay))
            xs.sort()
            for k in range(0, len(xs)-1, 2):
                for x in range(max(0, int(xs[k]+0.5)), min(self.W, int(xs[k+1]+0.5))):
                    self.blend(y*self.W + x, c, a)
    def line(self, x0, y0, x1, y1, width, c, a=1.0):
        dx, dy = x1-x0, y1-y0; L = math.hypot(dx, dy) or 1
        nx, ny = -dy/L*width/2, dx/L*width/2
        self.poly([(x0+nx, y0+ny), (x1+nx, y1+ny), (x1-nx, y1-ny), (x0-nx, y0-ny)], c, a)
    def dashed(self, x0, y0, x1, y1, width, c, dash, gap, a=1.0):
        L = math.hypot(x1-x0, y1-y0); t = 0
        while t < L:
            e = min(L, t+dash)
            self.line(x0+(x1-x0)*t/L, y0+(y1-y0)*t/L, x0+(x1-x0)*e/L, y0+(y1-y0)*e/L, width, c, a)
            t = e + gap
    def rrect(self, x, y, w, h, r, color_fn):
        s = self.ss
        for py in range(int(y*s), int((y+h)*s)):
            for px in range(int(x*s), int((x+w)*s)):
                fx, fy = px/s + 0.5/s, py/s + 0.5/s
                cx = min(max(fx, x+r), x+w-r); cy = min(max(fy, y+r), y+h-r)
                if (fx-cx)**2 + (fy-cy)**2 <= r*r:
                    self.blend(py*self.W+px, color_fn(fx, fy), 1.0)
    def out(self, path):
        s = self.ss; px = bytearray(self.w*self.h*4)
        for y in range(self.h):
            for x in range(self.w):
                acc = [0.0]*4
                for yy in range(s):
                    row = (y*s+yy)*self.W + x*s
                    for xx in range(s):
                        d = self.buf[row+xx]; a = d[3]
                        acc[0] += d[0]*a; acc[1] += d[1]*a; acc[2] += d[2]*a; acc[3] += a
                n = s*s; i = (y*self.w+x)*4
                a = acc[3]/n
                if a > 0:
                    for k in range(3): px[i+k] = max(0, min(255, int(acc[k]/acc[3] + 0.5)))
                px[i+3] = max(0, min(255, int(a*255 + 0.5)))
        png(path, self.w, self.h, px)

def hexc(h): return tuple(int(h[i:i+2], 16) for i in (1, 3, 5))

STONE = (hexc('#D6DEE6'), hexc('#97A4B2'), hexc('#66727F'))
MOSS  = (hexc('#9FD37A'), hexc('#97A4B2'), hexc('#66727F'))
ORANGE = (hexc('#FFC15E'), hexc('#F08A24'), hexc('#B85C12'))

def iso(ox, oy, u):
    def P(x, y, z): return (ox + (x - z)*u*0.866, oy + (x + z)*u*0.5 - y*u)
    return P

def cube(cv, P, x, y, z, cols, edge=None):
    top = [P(x, y+1, z), P(x+1, y+1, z), P(x+1, y+1, z+1), P(x, y+1, z+1)]
    left = [P(x, y+1, z+1), P(x+1, y+1, z+1), P(x+1, y, z+1), P(x, y, z+1)]
    right = [P(x+1, y+1, z), P(x+1, y+1, z+1), P(x+1, y, z+1), P(x+1, y, z)]
    cv.poly(top, cols[0]); cv.poly(left, cols[1]); cv.poly(right, cols[2])
    if edge:
        for f in (top, left, right):
            for k in range(4):
                a, b = f[k], f[(k+1) % 4]
                cv.line(a[0], a[1], b[0], b[1], edge[1], edge[0], 0.35)

def ghost(cv, P, x, y, z, w, dash, gap):
    pts = {}
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1): pts[(dx, dy, dz)] = P(x+dx, y+dy, z+dz)
    edges = [((0,0,0),(1,0,0)), ((0,0,0),(0,0,1)), ((1,0,0),(1,0,1)), ((0,0,1),(1,0,1)),
             ((0,1,0),(1,1,0)), ((0,1,0),(0,1,1)), ((1,1,0),(1,1,1)), ((0,1,1),(1,1,1)),
             ((0,0,0),(0,1,0)), ((1,0,0),(1,1,0)), ((0,0,1),(0,1,1)), ((1,0,1),(1,1,1))]
    face = [pts[(0,1,0)], pts[(1,1,0)], pts[(1,1,1)], pts[(0,1,1)]]
    cv.poly(face, (255, 255, 255), 0.10)
    for a, b in edges:
        A, B = pts[a], pts[b]
        cv.dashed(A[0], A[1], B[0], B[1], w, (255, 255, 255), dash, gap, 0.95)

BLOCKS = [(0,0,0,STONE),(1,0,0,STONE),(2,0,0,MOSS),(0,0,1,STONE),(1,0,1,STONE),(2,0,1,STONE),(0,0,2,STONE),(1,0,2,MOSS),
          (0,1,0,STONE),(1,1,0,STONE),(0,1,1,STONE),(0,2,0,STONE),(1,1,1,ORANGE)]
GHOST = (2, 0, 2)

def fit(cx, cy, size):
    P = iso(0, 0, 1)
    pts = [P(x+dx, y+dy, z+dz) for x, y, z, _ in BLOCKS + [GHOST + (None,)] for dx in (0, 1) for dy in (0, 1) for dz in (0, 1)]
    x0 = min(p[0] for p in pts); x1 = max(p[0] for p in pts); y0 = min(p[1] for p in pts); y1 = max(p[1] for p in pts)
    u = size / max(x1 - x0, y1 - y0)
    return cx - (x0 + x1) / 2 * u, cy - (y0 + y1) / 2 * u, u

def scene(cv, cx, cy, size, edge_w, small=False):
    ox, oy, u = fit(cx, cy, size)
    P = iso(ox, oy, u)
    edge = ((30, 45, 70), edge_w)
    for b in sorted(BLOCKS, key=lambda b: (b[0]+b[2], b[1])):
        cube(cv, P, b[0], b[1], b[2], b[3], edge)
    if small:
        ghost(cv, P, GHOST[0], GHOST[1], GHOST[2], edge_w*1.5, u*0.36, u*0.14)
    else:
        ghost(cv, P, GHOST[0], GHOST[1], GHOST[2], edge_w*1.7, u*0.17, u*0.10)

def background(cv, x, y, w, h, r, grid):
    top, bot = hexc('#1B3A63'), hexc('#0F2140')
    def col(fx, fy):
        t = (fy - y) / h
        c = [top[k]*(1-t) + bot[k]*t for k in range(3)]
        gx, gy = (fx - x) % grid, (fy - y) % grid
        if gx < 1.2 or gy < 1.2:
            c = [c[k]*0.82 + 255*0.18*0.5 for k in range(3)]
        return tuple(c)
    cv.rrect(x, y, w, h, r, col)

def icon(path, size):
    cv = Canvas(size, size, 3 if size <= 256 else 2)
    m = size*0.03
    background(cv, m, m, size-2*m, size-2*m, size*0.18, size/12)
    scene(cv, size*0.5, size*0.5, size*0.68, max(1.0, size/150), size <= 160)
    cv.out(path)

FONT = {
 'A':["01110","10001","10001","11111","10001","10001","10001"],'C':["01111","10000","10000","10000","10000","10000","01111"],
 'D':["11110","10001","10001","10001","10001","10001","11110"],'E':["11111","10000","10000","11110","10000","10000","11111"],
 'F':["11111","10000","10000","11110","10000","10000","10000"],'I':["111","010","010","010","010","010","111"],
 'K':["10001","10010","10100","11000","10100","10010","10001"],'L':["10000","10000","10000","10000","10000","10000","11111"],
 'N':["10001","11001","10101","10011","10001","10001","10001"],'O':["01110","10001","10001","10001","10001","10001","01110"],
 'R':["11110","10001","10001","11110","10100","10010","10001"],'S':["01111","10000","10000","01110","00001","00001","11110"],
 'T':["11111","00100","00100","00100","00100","00100","00100"],'U':["10001","10001","10001","10001","10001","10001","01110"],
 'V':["10001","10001","10001","10001","10001","01010","00100"],'J':["00111","00010","00010","00010","00010","10010","01100"],
 'B':["11110","10001","10001","11110","10001","10001","11110"],'M':["10001","11011","10101","10101","10001","10001","10001"],
 'G':["01111","10000","10000","10111","10001","10001","01111"],'H':["10001","10001","10001","11111","10001","10001","10001"],
 'P':["11110","10001","10001","11110","10000","10000","10000"],'W':["10001","10001","10001","10101","10101","11011","10001"],
 'Y':["10001","10001","01010","00100","00100","00100","00100"],'.':["0","0","0","0","0","0","1"],
 '2':["01110","10001","00001","00110","01000","10000","11111"],'6':["00110","01000","10000","11110","10001","10001","01110"],
 '3':["11110","00001","00001","01110","00001","00001","11110"],'1':["010","110","010","010","010","010","111"],
 '0':["01110","10011","10101","10101","10101","11001","01110"],',':["00","00","00","00","00","01","10"],
 ' ':["000","000","000","000","000","000","000"],'+':["00000","00100","00100","11111","00100","00100","00000"],
 '-':["000","000","000","111","000","000","000"],'/':["00001","00010","00010","00100","01000","01000","10000"],
}
def text(cv, s, x, y, px, color, shadow=None):
    cx = x
    for ch in s:
        g = FONT[ch]
        for r, row in enumerate(g):
            for c, bit in enumerate(row):
                if bit == '1':
                    if shadow: cv.poly([(cx+c*px+px*0.18, y+r*px+px*0.18), (cx+(c+1)*px+px*0.18, y+r*px+px*0.18), (cx+(c+1)*px+px*0.18, y+(r+1)*px+px*0.18), (cx+c*px+px*0.18, y+(r+1)*px+px*0.18)], shadow)
                    cv.poly([(cx+c*px, y+r*px), (cx+(c+1)*px, y+r*px), (cx+(c+1)*px, y+(r+1)*px), (cx+c*px, y+(r+1)*px)], color)
        cx += (len(g[0]) + 1) * px
    return cx
def text_width(s, px): return sum((len(FONT[ch][0]) + 1) * px for ch in s) - px

def banner(path, w, h):
    cv = Canvas(w, h, 2)
    background(cv, 0, 0, w, h, h*0.06, h/9)
    scene(cv, h*0.62, h*0.5, h*0.78, max(1.0, h/150))
    x = h*1.3
    avail = w - x - h*0.12
    px = avail / text_width("STRUCTUREKIT", 1)
    sp = px * 0.42
    title_h = 7*px; sub_h = 7*sp; gap = sp*3.2
    total = title_h + gap + sub_h + sp*3 + sub_h
    y = (h - total) / 2
    text(cv, "STRUCTUREKIT", x, y, px, (255, 255, 255), (10, 20, 40))
    y += title_h + gap
    text(cv, "CODE-FIRST STRUCTURES", x, y, sp, hexc('#FFC15E'))
    y += sub_h + sp*3
    text(cv, "MINECRAFT 26.3 - FABRIC", x, y, sp, hexc('#BFD0E4'))
    cv.out(path)

if __name__ == '__main__':
    what = sys.argv[1]
    if what == 'icon': icon(sys.argv[2], int(sys.argv[3]))
    else: banner(sys.argv[2], int(sys.argv[3]), int(sys.argv[4]))
