"""Builds README images (3D 360-degree GIFs + charts) from the real Kotlin line counts and manifest.
Run from the repo root (flat layout: src/, tests/, res/): pip install matplotlib pillow && python make_diagrams.py"""
import io, os, re
import matplotlib; matplotlib.use("Agg")
import matplotlib.pyplot as plt
from PIL import Image
plt.style.use("dark_background")

# Flat layout: group Kotlin files by their `package` line (src/ holds the app, tests/ the unit tests).
from collections import Counter
PKG_C, SCR_C = Counter(), Counter()
for f in sorted(os.listdir("src")):
    if not f.endswith(".kt"):
        continue
    text = open(os.path.join("src", f), encoding="utf-8", errors="ignore").read()
    m = re.search(r"^package\s+([\w.]+)", text, re.M)
    pkg = m.group(1) if m else "com.gal"
    n = text.count("\n") + 1
    rest = pkg[len("com.gal"):].lstrip(".").split(".") if pkg.startswith("com.gal") else [pkg]
    if rest[:2] == ["ui", "screens"] and len(rest) > 2:
        PKG_C["ui/screens"] += n; SCR_C[rest[2]] += n
    elif rest[0] == "ui" and len(rest) > 1:
        PKG_C["ui/" + rest[1]] += n
    elif rest[0] == "util":
        PKG_C["util (engines)"] += n
    elif rest[0] in ("data", "security", "widget", "model", "di"):
        PKG_C[rest[0]] += n
    else:
        PKG_C["root (Main, App)"] += n
PKG = sorted(PKG_C.items(), key=lambda x: -x[1])
SCREENS = sorted(SCR_C.items(), key=lambda x: -x[1])

manifest = open("AndroidManifest.xml", encoding="utf-8").read()
perms = [p for p in re.findall(r'<uses-permission[^>]*android:name="android.permission.([A-Z_]+)"([^>]*)/>', manifest) if 'tools:node="remove"' not in p[1]]
names = [p[0] for p in perms]
media = [n for n in names if n.startswith("READ_MEDIA")]
mloc = [n for n in names if n in ("ACCESS_MEDIA_LOCATION", "MANAGE_MEDIA")]
bio = [n for n in names if n == "USE_BIOMETRIC"]
ui = [n for n in names if n in ("SET_WALLPAPER", "VIBRATE")]
PERMS = [("Media read (images, video, partial)", len(media), "#2dd4bf"), ("Media location + manage", len(mloc), "#60a5fa"),
         ("Biometric (vault)", len(bio), "#a78bfa"), ("UI (wallpaper, vibrate)", len(ui), "#f59e0b")]
PERMS = [p for p in PERMS if p[1] > 0]
TOTAL_PERMS = sum(p[1] for p in PERMS)

NODES = {"Screens (Compose)": (-1.8, .8, 0), "Navigation": (-.8, 1.4, .9), "ViewModels": (-.3, .4, -.2), "MediaRepository": (.7, 0, .3),
         "LocalDataSource": (1.7, .7, -.6), "MediaStore": (2.6, 0, .4), "RawPreview (RAW)": (1.4, -.9, 1.1), "Vault + Security": (.5, -1.2, -1.0),
         "Hilt DI": (-.9, -.9, .8), "Util engines": (-1.0, 0.0, -1.2), "Library index (Room)": (1.9, -0.2, -1.2)}
EDGES = [("Screens (Compose)", "Navigation"), ("Screens (Compose)", "ViewModels"), ("ViewModels", "MediaRepository"), ("MediaRepository", "LocalDataSource"),
         ("LocalDataSource", "MediaStore"), ("MediaRepository", "RawPreview (RAW)"), ("MediaRepository", "Vault + Security"), ("Hilt DI", "ViewModels"),
         ("Hilt DI", "MediaRepository"), ("ViewModels", "Util engines"), ("Screens (Compose)", "Util engines"), ("MediaRepository", "Library index (Room)")]

def gif(fig, ax, name, elev=22):
    fr = []
    for a in range(0, 360, 6):
        ax.view_init(elev, a); b = io.BytesIO(); fig.savefig(b, format="png"); b.seek(0)
        fr.append(Image.open(b).convert("P", palette=Image.ADAPTIVE))
    fr[0].save(name, save_all=True, append_images=fr[1:], duration=80, loop=0); plt.close(fig)

def arch():
    fig = plt.figure(figsize=(7, 5.5), dpi=90); ax = fig.add_subplot(projection="3d")
    for a, b in EDGES: ax.plot(*zip(NODES[a], NODES[b]), color="#888888")
    for i, (k, p) in enumerate(NODES.items()):
        ax.scatter(*p, s=240, color=plt.cm.cool(i/len(NODES))); ax.text(p[0], p[1], p[2]+.25, k, ha="center", fontsize=8)
    ax.set_axis_off(); ax.set_title("Gal Gallery architecture (360 degrees)"); gif(fig, ax, "architecture.gif")

def bars(name, title, data, color):
    fig = plt.figure(figsize=(7, 5.5), dpi=90); ax = fig.add_subplot(projection="3d"); n = len(data)
    ax.bar3d(range(n), [0]*n, [0]*n, .7, .7, [v for _, v in data], color=color, shade=True)
    ax.set_xticks([i+.35 for i in range(n)]); ax.set_xticklabels([k for k, _ in data], fontsize=6, rotation=20)
    ax.set_yticks([]); ax.set_zlabel("lines"); ax.set_title(title); gif(fig, ax, name, 25)

def flat(name, fn, size=(7, 4)):
    fig, ax = plt.subplots(figsize=size, dpi=110); fn(ax); fig.tight_layout(); fig.savefig(name); plt.close(fig)
def hb(data, title, color):
    def f(ax):
        d = sorted(data, key=lambda x: x[1]); ax.barh([a for a, _ in d], [b for _, b in d], color=color)
        for i, (_, b) in enumerate(d): ax.text(b+20, i, str(b), va="center")
        ax.set_xlim(0, max(b for _, b in d)*1.15); ax.set_title(title)
    return f
def perms(ax):
    ax.pie([p[1] for p in PERMS], labels=[f"{p[0]} ({p[1]})" for p in PERMS], colors=[p[2] for p in PERMS], wedgeprops=dict(width=.45), startangle=90, textprops={"fontsize": 8})
    ax.text(0, 0, str(TOTAL_PERMS), ha="center", va="center", fontsize=22); ax.set_title("Declared permissions (no INTERNET)")

arch(); bars("packages-3d.gif", "Lines of Kotlin per package (360 degrees)", PKG, "#2dd4bf"); bars("screens-3d.gif", "Lines per screen (360 degrees)", SCREENS, "#a78bfa")
flat("chart-packages.png", hb(PKG, "Lines of Kotlin per package", "#2dd4bf")); flat("chart-screens.png", hb(SCREENS, "Lines per screen", "#a78bfa")); flat("chart-permissions.png", perms, (6.5, 4.5))
print("done")
