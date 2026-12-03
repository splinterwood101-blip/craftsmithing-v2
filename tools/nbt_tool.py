"""Reads and writes Minecraft NBT (structure files) keeping every tag's type, so a file can be changed and saved back."""
import gzip, struct

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTES, STRING, LIST, COMPOUND, INTS, LONGS = range(13)


class Tag:
    """a value with its NBT type; compounds hold dict[str, Tag], lists hold (element type, [Tag])"""
    def __init__(self, t, v): self.t, self.v = t, v
    def __repr__(self): return f'Tag({self.t},{self.v!r})'


def load(path):
    raw = open(path, 'rb').read()
    data = gzip.decompress(raw) if raw[:2] == b'\x1f\x8b' else raw
    pos = [0]
    def rd(n): b = data[pos[0]:pos[0] + n]; pos[0] += n; return b
    def pl(t):
        if t == BYTE: return struct.unpack('>b', rd(1))[0]
        if t == SHORT: return struct.unpack('>h', rd(2))[0]
        if t == INT: return struct.unpack('>i', rd(4))[0]
        if t == LONG: return struct.unpack('>q', rd(8))[0]
        if t == FLOAT: return struct.unpack('>f', rd(4))[0]
        if t == DOUBLE: return struct.unpack('>d', rd(8))[0]
        if t == BYTES: n = pl(INT); return rd(n)
        if t == STRING: n = struct.unpack('>H', rd(2))[0]; return rd(n).decode('utf8')
        if t == LIST:
            et = rd(1)[0]; n = pl(INT); return (et, [Tag(et, pl(et)) for _ in range(n)])
        if t == COMPOUND:
            d = {}
            while True:
                tt = rd(1)[0]
                if tt == END: return d
                name = pl(STRING); d[name] = Tag(tt, pl(tt))
        if t == INTS: n = pl(INT); return [pl(INT) for _ in range(n)]
        if t == LONGS: n = pl(INT); return [pl(LONG) for _ in range(n)]
        raise ValueError(t)
    t = rd(1)[0]; name = pl(STRING)
    return name, Tag(t, pl(t))


def save(path, name, root):
    out = bytearray()
    def wr(t, v):
        if t == BYTE: out.extend(struct.pack('>b', v))
        elif t == SHORT: out.extend(struct.pack('>h', v))
        elif t == INT: out.extend(struct.pack('>i', v))
        elif t == LONG: out.extend(struct.pack('>q', v))
        elif t == FLOAT: out.extend(struct.pack('>f', v))
        elif t == DOUBLE: out.extend(struct.pack('>d', v))
        elif t == BYTES: wr(INT, len(v)); out.extend(v)
        elif t == STRING: b = v.encode('utf8'); out.extend(struct.pack('>H', len(b))); out.extend(b)
        elif t == LIST:
            et, items = v; out.append(et if items else (et or END)); wr(INT, len(items))
            for it in items: wr(et, it.v)
        elif t == COMPOUND:
            for k, tag in v.items(): out.append(tag.t); wr(STRING, k); wr(tag.t, tag.v)
            out.append(END)
        elif t == INTS: wr(INT, len(v)); [wr(INT, x) for x in v]
        elif t == LONGS: wr(INT, len(v)); [wr(LONG, x) for x in v]
    out.append(root.t); wr(STRING, name); wr(root.t, root.v)
    open(path, 'wb').write(gzip.compress(bytes(out)))
