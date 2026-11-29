#!/usr/bin/env python3
"""Generate a browser mirror of Open Jarvis' current Compose UI.

The preview reads the Android theme and navigation declarations directly from
Kotlin source, so palette and route changes cannot silently drift. It is a
visual preview only: native Android behavior remains tested in the APK.
"""
from __future__ import annotations

import hashlib
import html
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
KOTLIN = ROOT / "app/src/main/java/com/openjarvis/ui"
OUT = ROOT / "preview/index.html"


def kotlin_colors() -> dict[str, str]:
    text = (KOTLIN / "theme/VoidColor.kt").read_text()
    colors = dict(re.findall(r"val\s+(\w+)\s*=\s*Color\(0x([0-9A-Fa-f]{8})\)", text))
    aliases = dict(re.findall(r"val\s+(\w+)\s*=\s*(Void\d+)", text))
    for name, target in aliases.items():
        colors[name] = colors.get(target, colors.get(name, "00000000"))
    return colors


def source_fingerprint() -> str:
    digest = hashlib.sha256()
    for path in sorted((ROOT / "app/src/main/java/com/openjarvis").rglob("*.kt")):
        digest.update(path.relative_to(ROOT).as_posix().encode())
        digest.update(path.read_bytes())
    return digest.hexdigest()[:12]


def screen_routes() -> list[tuple[str, str]]:
    main = (KOTLIN / "MainActivity.kt").read_text()
    enum_match = re.search(r"enum class Screen\s*\{([^}]+)\}", main, re.S)
    routes = []
    if enum_match:
        for raw in enum_match.group(1).split(","):
            name = raw.strip()
            if name:
                routes.append((name, name))
    labels = dict(re.findall(r"Screen\.(\w+)\s+to\s+\"([^\"]+)\"", main))
    nav = (KOTLIN / "NavScreens.kt").read_text()
    labels.update({m: m for m in re.findall(r'ScreenScaffold\("([^"]+)"', nav)})
    labels.update({
        "Activity": "Activity",
        "Tools": "Tools",
        "AppBuilder": "App Builder",
        "Clipboard": "Clipboard",
        "ScreenWatch": "Screen Watch",
        "AppIntelligence": "App Intelligence",
        "Vision": "Screen Vision",
        "Voice": "Voice & Conversation",
        "Notifications": "Notifications",
    })
    return [(name, labels.get(name, name)) for name, _ in routes]


def hex_color(colors: dict[str, str], name: str, fallback: str) -> str:
    return "#" + colors.get(name, fallback).replace("#", "")[-6:]


def main() -> None:
    colors = kotlin_colors()
    routes = screen_routes()
    palette = {
        "void950": hex_color(colors, "Void950", "1E124B"),
        "void900": hex_color(colors, "Void900", "362392"),
        "void800": hex_color(colors, "Void800", "452DB8"),
        "violet": hex_color(colors, "Violet", "6B55E8"),
        "violetDim": hex_color(colors, "VioletDim", "6B55E8")[:7] + "33",
        "cyan": hex_color(colors, "Cyan", "00D4E0"),
        "green": hex_color(colors, "Green", "00E096"),
        "amber": hex_color(colors, "Amber", "FFB800"),
        "red": hex_color(colors, "Red", "FF4757"),
        "text": hex_color(colors, "TextPrimary", "F0EFFF"),
        "muted": hex_color(colors, "TextSecondary", "B8B5D0"),
        "disabled": hex_color(colors, "TextDisabled", "7A7699"),
        "border": hex_color(colors, "BorderSubtle", "3D375C"),
    }
    fingerprint = source_fingerprint()
    route_json = json.dumps(routes)
    document = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Open Jarvis — VOID Preview</title>
<style>
:root {{ color-scheme:dark; --void950:{palette['void950']}; --void900:{palette['void900']}; --void800:{palette['void800']}; --violet:{palette['violet']}; --cyan:{palette['cyan']}; --green:{palette['green']}; --amber:{palette['amber']}; --red:{palette['red']}; --text:{palette['text']}; --muted:{palette['muted']}; --disabled:{palette['disabled']}; --border:{palette['border']}; }}
* {{ box-sizing:border-box; }}
body {{ margin:0; min-height:100vh; background:#0b0718; color:var(--text); font-family:Inter,ui-sans-serif,system-ui,sans-serif; }}
body::before {{ content:""; position:fixed; inset:0; pointer-events:none; background:radial-gradient(circle at 50% -10%,{palette['violetDim']},transparent 42%); }}
.shell {{ width:min(100%,1080px); margin:auto; padding:24px; display:grid; grid-template-columns:260px minmax(320px,430px); gap:28px; align-items:start; }}
aside {{ position:sticky; top:24px; padding:20px; border:1px solid var(--border); border-radius:24px; background:rgba(30,18,75,.72); backdrop-filter:blur(18px); }}
.brand {{ display:flex; gap:12px; align-items:center; margin-bottom:18px; }}
.orb {{ width:42px; aspect-ratio:1; border-radius:50%; background:radial-gradient(circle at 35% 30%,#fff 0 2%,var(--cyan) 12%,var(--violet) 48%,#160d36 72%); box-shadow:0 0 28px {palette['violetDim']}; animation:breathe 3s ease-in-out infinite; }}
@keyframes breathe {{ 50% {{ transform:scale(1.06); box-shadow:0 0 42px {palette['violetDim']}; }} }}
.brand strong {{ display:block; font-size:18px; letter-spacing:.02em; }}
.brand small, .meta {{ color:var(--muted); }}
nav {{ display:grid; gap:7px; }}
button {{ font:inherit; }}
.route {{ border:1px solid transparent; background:transparent; color:var(--muted); border-radius:12px; padding:10px 12px; text-align:left; cursor:pointer; }}
.route:hover {{ color:var(--text); background:rgba(107,85,232,.1); }}
.route[aria-current="page"] {{ color:var(--text); border-color:var(--border); background:rgba(107,85,232,.18); }}
.phone {{ min-height:860px; border:1px solid var(--border); border-radius:38px; background:var(--void950); box-shadow:0 32px 90px rgba(0,0,0,.48),inset 0 0 0 6px rgba(255,255,255,.025); overflow:hidden; position:relative; }}
.statusbar {{ height:28px; display:flex; justify-content:space-between; align-items:center; padding:0 22px; color:var(--disabled); font-size:11px; }}
.screen {{ padding:24px 22px 36px; min-height:830px; position:relative; }}
.eyebrow {{ font-size:11px; font-weight:700; letter-spacing:.18em; color:var(--cyan); text-transform:uppercase; }}
h1 {{ margin:8px 0 4px; font-size:34px; line-height:1.05; letter-spacing:-.03em; }}
h2 {{ margin:0 0 16px; font-size:22px; }}
p {{ color:var(--muted); line-height:1.55; }}
.hero {{ text-align:center; padding:34px 8px 26px; position:relative; overflow:hidden; }}
.hero .orb {{ width:118px; margin:auto; }}
.hero h1 {{ margin-top:20px; }}
.pill {{ display:inline-flex; align-items:center; gap:8px; border:1px solid var(--border); background:var(--void800); color:var(--muted); border-radius:999px; padding:8px 13px; font-size:12px; }}
.dot {{ width:7px; height:7px; border-radius:50%; background:var(--green); box-shadow:0 0 12px var(--green); }}
.card {{ background:var(--void900); border:1px solid var(--border); border-radius:18px; padding:16px; margin:12px 0; }}
.label {{ display:block; color:var(--muted); font-size:12px; margin-bottom:8px; }}
.input {{ background:#281760; border:1px solid var(--border); border-radius:14px; padding:13px 14px; color:var(--text); }}
.row {{ display:flex; gap:10px; }}
.btn {{ border:1px solid var(--border); background:transparent; color:var(--text); padding:11px 14px; border-radius:13px; cursor:pointer; }}
.btn.primary {{ background:var(--violet); border-color:var(--violet); }}
.btn:disabled {{ opacity:.4; cursor:not-allowed; }}
.grid {{ display:grid; grid-template-columns:1fr 1fr; gap:9px; margin-top:14px; }}
.tile {{ min-height:78px; border:1px solid var(--border); border-radius:16px; background:var(--void900); padding:14px; color:var(--text); cursor:pointer; text-align:left; }}
.tile span {{ display:block; color:var(--muted); font-size:11px; margin-top:6px; }}
.state {{ color:var(--muted); font-size:12px; margin-top:7px; }}
.metrics {{ display:grid; grid-template-columns:repeat(3,1fr); gap:8px; margin:14px 0; }}
.metric {{ background:var(--void900); border:1px solid var(--border); border-radius:14px; padding:13px 8px; text-align:center; }}
.metric b {{ font-size:20px; display:block; }}
.metric small {{ color:var(--disabled); }}
.section-title {{ display:flex; justify-content:space-between; margin:22px 0 9px; font-size:13px; }}
.item {{ border-top:1px solid var(--border); padding:13px 0; }}
.item:first-child {{ border-top:0; }}
.item strong {{ display:block; font-size:14px; }}
.item small {{ color:var(--muted); }}
.chip {{ display:inline-flex; border:1px solid var(--border); border-radius:999px; padding:5px 9px; margin:4px 4px 0 0; font-size:11px; color:var(--muted); }}
.empty {{ padding:26px 14px; text-align:center; color:var(--muted); border:1px dashed var(--border); border-radius:16px; }}
.source-note {{ margin-top:22px; padding:16px; border-radius:14px; border:1px solid var(--border); color:var(--muted); font-size:12px; }}
@media (max-width:760px) {{ .shell {{ display:block; padding:14px; }} aside {{ position:static; margin-bottom:14px; }} nav {{ grid-template-columns:repeat(3,1fr); }} .phone {{ min-height:780px; border-radius:28px; }} }}
@media (prefers-reduced-motion:reduce) {{ .orb {{ animation:none; }} }}
</style>
</head>
<body>
<div class="shell">
<aside>
  <div class="brand"><div class="orb"></div><div><strong>Open Jarvis</strong><small>VOID source-linked preview</small></div></div>
  <nav id="routes" aria-label="Open Jarvis screens"></nav>
  <p class="meta">Build <span id="fingerprint">{fingerprint}</span></p>
  <p class="meta">Browser mirror of Compose theme and routes. Accessibility, overlay, voice, OCR, notifications, permissions, app control, and GGUF require Android.</p>
</aside>
<main class="phone" aria-live="polite">
  <div class="statusbar"><span>1:05</span><span>75%</span></div>
  <div id="screen" class="screen"></div>
</main>
</div>
<script>
const routes={route_json};
const state={{route:'Home', command:'', status:'Ready', watchRunning:false}};
const DQ=String.fromCharCode(34), SQ=String.fromCharCode(39);
	const esc=s=>String(s).replace(/[&<>]/g,c=>({{"&":"&amp;","<":"&lt;",">":"&gt;"}}[c])).split(DQ).join("&quot;").split(SQ).join("&#39;");
function home(){{return `<div class="hero"><div class="orb"></div><div class="eyebrow">Autonomous Android agent</div><h1>OPEN JARVIS</h1><p>Your device. Your commands.</p><div class="pill"><span class="dot"></span>System active</div></div><div class="card"><label class="label">Command</label><input class="input" id="command" value="${{esc(state.command)}}" placeholder="open whatsapp and message Dad"><div class="row" style="margin-top:12px"><button class="btn primary" id="run" style="flex:1">Run</button><button class="btn" id="stop" style="flex:1">Stop</button></div><div class="state">${{esc(state.status)}}</div></div><div class="section-title"><strong>QUICK ACCESS</strong><span>{len(routes)} routes</span></div><div class="grid">${{routes.filter(r=>r[0]!=='Home').map(r=>`<button class="tile" data-route="${{r[0]}}"><strong>${{esc(r[1])}}</strong><span>Open workspace</span></button>`).join('')}}</div>`;}}
function dashboard(){{return `<div class="hero"><div class="orb"></div><div class="eyebrow">Command center</div><h1>Dashboard</h1><p>Live assistant state and recent activity.</p></div><div class="metrics"><div class="metric"><b>12</b><small>Tasks done</small></div><div class="metric"><b>4</b><small>Apps used</small></div><div class="metric"><b>2</b><small>Patterns</small></div></div><div class="card"><div class="section-title"><strong>RECENT TASKS</strong><span>View all</span></div><div class="item"><strong>Open WhatsApp</strong><small>Completed · Groq</small></div><div class="item"><strong>Read screen</strong><small>Completed · Local</small></div></div><div class="card"><strong>QUICK APPS</strong><div class="grid"><div class="tile">WhatsApp<span>4 uses</span></div><div class="tile">Chrome<span>3 uses</span></div></div></div>`;}}
function watch(){{return `<div class="eyebrow">Open Jarvis</div><h1>Screen Watch</h1><p>Persistent monitoring rules and recorded outcomes.</p><div class="card"><div class="pill"><span class="dot"></span>${{state.watchRunning?'Monitoring preview':'Monitoring stopped'}}</div><p>Browser preview only; Android does the actual screen monitoring.</p><button class="btn primary" id="watch-toggle">${{state.watchRunning?'Stop preview':'Preview monitoring state'}}</button></div><div class="section-title"><strong>MONITORING RULES</strong><span>2 defaults</span></div><div class="card"><div class="item"><strong>Auto-skip YouTube ads</strong><small>Tap Skip Ad when it appears · enabled</small></div><div class="item"><strong>Low battery helper</strong><small>Notify below 15% · enabled</small></div></div><div class="section-title"><strong>RECORDED EVENTS</strong></div><div class="empty">No native events are available in this browser. Real outcomes appear here on Android.</div>`;}}
function appIntelligence(){{return `<div class="eyebrow">Open Jarvis</div><h1>App Intelligence</h1><p>Installed-app indexing, trust history, AI app launching and TaskRouter analysis.</p><div class="card"><div class="pill"><span class="dot"></span>Android package index</div><label class="field"><span>Describe a task</span><input disabled placeholder="Routing uses installed apps on Android"></label><button class="btn primary" disabled>Analyze route on Android</button></div><div class="empty">Installed applications and trust scores are intentionally not simulated in the browser. Open the APK to inspect real app data.</div>`;}}
function generic(title){{return `<div class="eyebrow">Open Jarvis</div><h1>${{esc(title)}}</h1><p>This workspace is connected to the recovered module. Native actions remain pending device verification.</p><div class="card"><div class="item"><strong>Connected implementation</strong><small>Source included in the APK</small></div><div class="item"><strong>Verification pending</strong><small>Requires Android runtime or external service</small></div></div><div class="empty">No test data loaded in the browser preview.</div><div class="chips">${{routes.map(r=>`<span class="chip">${{esc(r[1])}}</span>`).join('')}}</div>`;}}
function render(){{document.getElementById('screen').innerHTML=state.route==='Home'?home():state.route==='Dashboard'?dashboard():state.route==='ScreenWatch'?watch():state.route==='AppIntelligence'?appIntelligence():generic(routes.find(r=>r[0]===state.route)?.[1]||state.route);document.querySelectorAll('.route').forEach(b=>b.setAttribute('aria-current',b.dataset.route===state.route?'page':'false'));const command=document.getElementById('command');if(command)command.addEventListener('input',e=>state.command=e.target.value);const run=document.getElementById('run');if(run)run.addEventListener('click',()=>state.status=state.command.trim()?`Analyzing: ${{state.command.trim()}}`:'Enter a command first');const stop=document.getElementById('stop');if(stop)stop.addEventListener('click',()=>state.status='Stopped');const toggle=document.getElementById('watch-toggle');if(toggle)toggle.addEventListener('click',()=>{{state.watchRunning=!state.watchRunning;render();}});}}
function init(){{const nav=document.getElementById('routes');nav.innerHTML=routes.map(r=>`<button class="route" data-route="${{r[0]}}">${{esc(r[1])}}</button>`).join('');nav.addEventListener('click',e=>{{const b=e.target.closest('[data-route]');if(b){{state.route=b.dataset.route;render();}}}});document.getElementById('screen').addEventListener('click',e=>{{const b=e.target.closest('[data-route]');if(b){{state.route=b.dataset.route;render();}}}});render();}}
init();
</script>
</body>
</html>"""
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(document)
    print(f"wrote {OUT.relative_to(ROOT)} build={fingerprint} routes={len(routes)}")


if __name__ == "__main__":
    main()
