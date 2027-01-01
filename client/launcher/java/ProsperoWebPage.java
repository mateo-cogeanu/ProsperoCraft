/* SPDX-License-Identifier: GPL-3.0-or-later */
final class ProsperoWebPage {
 static final String HTML="""
<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>ProsperoCraft · Local manager</title>
<style>
:root{color-scheme:dark;--bg:#10221c;--panel:#183c2a;--accent:#a9eab6;--text:#eaf0e8}*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);font:16px/1.5 Inter,ui-sans-serif,system-ui,sans-serif;min-height:100vh}body:before{content:"";position:fixed;inset:0;pointer-events:none;background:radial-gradient(ellipse at 8% 90%,color-mix(in srgb,var(--accent) 11%,transparent),transparent 60%),radial-gradient(ellipse at 92% 4%,color-mix(in srgb,var(--accent) 8%,transparent),transparent 55%);z-index:-1}main{max-width:1140px;margin:auto;padding:32px 28px 60px}header{display:flex;gap:14px;align-items:center;flex-wrap:wrap;padding-bottom:22px;border-bottom:1px solid color-mix(in srgb,var(--accent) 16%,transparent)}header img{width:56px;height:56px;object-fit:contain}header .brand{font-size:26px;letter-spacing:-1px;font-weight:750}header .badge{margin-left:auto}h1,h2,h3{line-height:1.15;letter-spacing:-.035em}h1{font-size:clamp(34px,6vw,52px);margin:32px 0 12px}h2{font-size:26px}p{max-width:72ch}.subtle{color:color-mix(in srgb,var(--text) 68%,transparent)}.eyebrow{font-size:12px;letter-spacing:.13em;text-transform:uppercase;color:var(--accent);font-weight:650}.badge{font-size:12px;color:var(--accent);padding:7px 12px;border:1px solid color-mix(in srgb,var(--accent) 20%,transparent);border-radius:20px}button,input,select,a{font:inherit;min-height:46px}button,input,select{border:1px solid color-mix(in srgb,var(--accent) 25%,transparent);border-radius:12px;padding:11px 16px;background:color-mix(in srgb,var(--panel) 75%,var(--bg));color:var(--text)}button,a{cursor:pointer}button{font-weight:600;transition:background .15s,transform .15s}button:hover{background:color-mix(in srgb,var(--panel) 75%,var(--accent))}button:disabled{opacity:.5;cursor:wait}button.primary{background:var(--accent);color:var(--bg);border-color:var(--accent)}a{color:var(--accent);display:inline-flex;align-items:center;text-decoration:none}:focus-visible{outline:3px solid var(--accent);outline-offset:4px}.panel{background:color-mix(in srgb,var(--panel) 70%,var(--bg));padding:24px;margin:20px 0;border:1px solid color-mix(in srgb,var(--accent) 13%,transparent);border-radius:22px}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(250px,1fr));gap:18px;margin-top:28px}.instance-card{position:relative;display:flex;flex-direction:column;align-items:flex-start;min-height:218px;padding:24px;border-radius:22px;background:color-mix(in srgb,var(--panel) 65%,var(--bg));border:1px solid color-mix(in srgb,var(--accent) 14%,transparent);color:var(--text);transition:transform .16s,border .16s}.instance-card:hover{transform:translateY(-3px);border-color:var(--accent)}.instance-card img{width:72px;height:72px;object-fit:contain;margin-bottom:18px}.instance-card strong{font-size:22px;letter-spacing:-.025em;overflow-wrap:anywhere;max-width:100%}.instance-card small{margin-top:8px;color:color-mix(in srgb,var(--text) 65%,transparent)}.instance-card .arrow{position:absolute;right:24px;top:30px;color:var(--accent);font-size:24px}.instance-heading{display:flex;align-items:center;gap:20px;margin:28px 0}.instance-heading img{width:88px;height:88px;object-fit:contain}.instance-heading h1{margin:4px 0 10px}.instance-heading p{margin:0}.categories{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:12px;margin:26px 0}.category{padding:18px 14px;text-align:left;display:flex;align-items:center;gap:12px;background:color-mix(in srgb,var(--panel) 65%,var(--bg));font-weight:650}.category .symbol{font-size:26px;color:var(--accent)}.category[aria-pressed="true"]{border-color:var(--accent);background:color-mix(in srgb,var(--panel) 80%,var(--accent));box-shadow:0 0 0 1px var(--accent)}.category small{font-size:12px;font-weight:400;opacity:.7;margin-top:2px}.section-head,.upload-actions{display:flex;gap:14px;align-items:center;justify-content:space-between;flex-wrap:wrap}.section-head h2{margin:0}.upload-box{border:1px dashed color-mix(in srgb,var(--accent) 50%,transparent);border-radius:16px;padding:24px;margin:20px 0;background:color-mix(in srgb,var(--panel) 25%,var(--bg))}.upload-box label{font-weight:600;margin-top:0}.upload-box input{display:block;width:100%;border:0;background:transparent;padding:14px 0 0;font-size:14px}.upload-box small{margin-top:10px;opacity:.7}.upload-box.drag{border-color:var(--accent);border-style:solid;background:color-mix(in srgb,var(--accent) 12%,var(--bg))}.upload-box .drop-hint{font-size:20px;font-weight:650;margin:0}.queue{margin:6px 0 4px}.queue-row{display:grid;grid-template-columns:1fr auto;gap:4px 12px;align-items:center;padding:10px 0;border-top:1px solid color-mix(in srgb,var(--accent) 14%,transparent)}.queue-row:first-child{border-top:0}.queue-row .qname{overflow-wrap:anywhere;font-weight:600}.queue-row .qstate{font-size:13px;color:color-mix(in srgb,var(--text) 70%,transparent);text-align:right}.queue-row.done .qstate{color:var(--accent)}.queue-row.failed .qstate{color:#ffb4a8}.queue-row progress{grid-column:1/-1;margin:0;height:8px}.file{display:flex;gap:12px;align-items:center;justify-content:space-between;border-top:1px solid color-mix(in srgb,var(--accent) 17%,transparent);padding:16px 0}.file:first-child{border-top:0}.filename{overflow-wrap:anywhere;min-width:0}.file button{font-size:14px}.empty{padding:24px 0;text-align:center;opacity:.7}label{display:block;margin:12px 0}input,select{max-width:100%}progress{width:100%;height:12px;accent-color:var(--accent);margin-top:16px}#status{min-height:24px;font-size:14px;white-space:pre-wrap;color:var(--accent);margin:18px 0}small{display:block}nav{display:flex;gap:12px;align-items:center;flex-wrap:wrap}nav .spacer{flex:1}nav button{background:transparent;font-size:14px;padding:8px 14px}details{font-size:13px;margin:22px 0;color:color-mix(in srgb,var(--text) 70%,transparent)}summary{cursor:pointer;min-height:44px;display:flex;align-items:center}.pair-panel{max-width:500px;margin:35px auto}.pair-panel input{width:100%;font-family:ui-monospace,monospace}.pair-panel button{width:100%;margin-top:12px}.state{display:flex;align-items:center;gap:10px;font-weight:650}.dot{width:12px;height:12px;border-radius:6px;background:#829b8e}.dot.on{background:var(--accent);box-shadow:0 0 12px var(--accent)}.address{font:600 24px ui-monospace,monospace;padding:16px 18px;border-radius:14px;background:color-mix(in srgb,var(--accent) 14%,var(--bg));overflow-wrap:anywhere}.address-row{display:flex;gap:10px;align-items:stretch}.address-row .address{flex:1;margin:0}.meta{display:flex;gap:18px;flex-wrap:wrap;margin:6px 0 18px}.console{background:#060d0a;color:#cfe3d6;font:13px/1.5 ui-monospace,monospace;border-radius:14px;padding:14px;height:300px;overflow:auto;white-space:pre-wrap;overflow-wrap:anywhere;margin:12px 0}.console-input{display:flex;gap:10px}.console-input input{flex:1;font-family:ui-monospace,monospace}.chips{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}.chips button{font-size:13px;min-height:36px;padding:6px 12px}.settings-form{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:4px 18px}.settings-form label{margin:6px 0}.settings-form input,.settings-form select{width:100%}.settings-form .wide{grid-column:1/-1}input:disabled,select:disabled{opacity:.55;cursor:not-allowed}.check{display:flex;gap:10px;align-items:flex-start}.check input{min-height:auto;width:20px;height:20px;margin-top:3px}[hidden]{display:none!important}@media(prefers-reduced-motion:reduce){*{transition:none!important}}@media(max-width:680px){main{padding:20px 16px 40px}header{gap:9px}header img{width:44px;height:44px}header .brand{font-size:23px}header .badge{font-size:11px}.categories{grid-template-columns:repeat(2,1fr);gap:10px}.category{padding:14px 12px}.instance-heading{gap:14px}.instance-heading img{width:64px;height:64px}.instance-heading h1{font-size:32px}.panel{padding:20px}.file{align-items:flex-start;flex-wrap:wrap}.grid{grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.instance-card{padding:18px;min-height:200px}.instance-card strong{font-size:18px}.instance-card .arrow{right:15px;top:20px}.upload-actions .primary{flex:1}.section-head h2{font-size:23px}nav{gap:8px}}@media(max-width:360px){.grid{grid-template-columns:1fr}header .badge{display:none}}

#instances:empty{display:none}
.server-heading{display:flex;align-items:baseline;gap:14px;flex-wrap:wrap;margin:30px 0 6px}
.server-heading h1{margin:0}.server-intro{margin:0 0 24px}
.server-layout{display:grid;grid-template-columns:minmax(230px,1fr) minmax(0,2.4fr);gap:20px;align-items:start}
.server-sidebar,.server-detail{min-width:0;margin:0}
.server-list-heading{display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:12px}
.server-sidebar h2{font-size:19px;margin:0}
.server-list{position:relative;display:grid;gap:6px;max-height:380px;overflow:auto;padding:5px;margin:0 -5px;scroll-padding:5px}
.server-list button{display:block;width:100%;text-align:left;padding:10px 12px;border-color:transparent;border-inline-start:3px solid transparent;overflow-wrap:anywhere;line-height:1.35}
.server-list button[aria-current="true"]{border-inline-start-color:var(--accent);background:color-mix(in srgb,var(--panel) 76%,var(--accent))}
.server-list button[aria-disabled="true"]{cursor:default}
.server-list small{font-weight:400;margin-top:3px}
#srv-new{font-size:14px;min-height:44px;padding:8px 11px;background:transparent;color:var(--accent);white-space:nowrap}
#srv-create{margin-bottom:12px;padding-bottom:12px;border-bottom:1px solid color-mix(in srgb,var(--accent) 18%,transparent)}
.server-form-actions{display:flex;gap:8px;flex-wrap:wrap;margin-top:8px}
.server-detail h2{font-size:clamp(27px,4vw,40px);margin:10px 0 4px;overflow-wrap:anywhere}
.server-detail .state{font-size:14px;color:var(--accent)}
.server-detail #srv-world{margin:0 0 20px}
.server-detail .server-feedback{margin:14px 0}
.server-detail .server-feedback:empty{display:none}
.server-detail .server-online{margin:20px 0}
.server-detail .server-online .meta{overflow-wrap:anywhere}
.server-detail .server-tools{padding-top:12px;border-top:1px solid color-mix(in srgb,var(--accent) 18%,transparent)}
.server-detail .server-tools summary{display:list-item;padding:12px 0;min-height:44px;font-size:16px;font-weight:650;color:var(--text)}
.server-detail .server-tools p{margin:4px 0 14px}
.server-detail .server-tools h3{margin:18px 0 8px}
.server-detail .console-input input{min-width:0}
@media(max-width:680px){.server-layout{grid-template-columns:minmax(0,1fr);gap:14px}.server-heading{margin-top:20px}.server-intro{margin-bottom:18px}.server-list{max-height:156px}.server-detail .address{font-size:18px}.server-detail .address-row{flex-wrap:wrap}}
</style><main><header><img src="/icon/0" alt=""><span class="brand">ProsperoCraft</span><span class="badge">LOCAL MANAGER</span></header>
<p id="status" role="status" aria-live="polite">Connect to your PS5 to get started.</p>
<section id="pair" class="panel pair-panel"><div class="eyebrow">Browser management</div><h1>Connect to ProsperoCraft</h1><p class="subtle">Enter the pairing code on your PS5. Keep the matching management screen open on your PS5.</p><form id="pairForm"><label>Pairing code <input id="code" type="text" autocomplete="one-time-code" autocapitalize="characters" maxlength="7" required spellcheck="false" placeholder="A2E-34E"></label><button class="primary">Connect to PS5</button></form><small class="subtle">Use a trusted local network. Local HTTP is not encrypted.</small></section>
<section id="manager" hidden><nav><a id="all-link" href="/">← All instances</a><span class="spacer"></span><button id="refresh">↻ Refresh</button><button id="revoke">Disconnect</button></nav><details class="panel"><summary>Crash diagnostics</summary><p>Open the last instance that crashed on your PS5. Review the log for private information before sharing it.</p><a href="/minecraft.log" download="minecraft.log">Download Minecraft log</a></details><div id="home-heading"><div class="eyebrow" style="margin-top:32px">Your worlds. Your setup.</div><h1>Instances</h1><p class="subtle">Choose an instance. Add something new.</p></div><div id="instances" class="grid"></div>
<section id="server" hidden aria-labelledby="server-heading">
<div class="server-heading"><h1 id="server-heading">Servers</h1><span class="badge">Early beta</span></div>
<p class="server-intro subtle">Host Vanilla Minecraft on your local network. Keep the Servers tab open on your PS5.</p>
<div class="server-layout">
<aside class="panel server-sidebar" aria-labelledby="srv-list-heading">
<div class="server-list-heading"><h2 id="srv-list-heading">Server instances</h2><button id="srv-new" type="button" aria-expanded="false" aria-controls="srv-create">+ New server</button></div>
<form id="srv-create" hidden><label>Server name <input name="name" maxlength="40" required></label>
<label>Minecraft version <select name="version" id="srv-create-version"></select></label>
<div class="server-form-actions"><button class="primary">Create server</button><button id="srv-create-cancel" type="button">Cancel</button></div></form>
<div id="srv-instance-list" class="server-list"></div>
</aside>
<article class="panel server-detail" aria-labelledby="srv-title">
<div class="state"><span id="srv-dot" class="dot" aria-hidden="true"></span><span id="srv-state">Server offline</span></div>
<h2 id="srv-title" tabindex="-1"></h2><p id="srv-world" class="subtle"></p>
<div id="srv-online" class="server-online" hidden>
<div id="srv-join" hidden><h3>Join address</h3><div class="address-row"><p id="srv-address" class="address"></p><button id="srv-copy" type="button">Copy</button></div>
<p class="subtle">Use Multiplayer → Direct Connection in Minecraft Java.</p></div>
<p class="meta subtle"><span id="srv-players"></span><span id="srv-uptime"></span></p></div>
<small id="srv-download" class="subtle"></small>
<label id="srv-eula-row" class="check" hidden><input id="srv-eula" type="checkbox"><span>I have read and accept the <a href="https://www.minecraft.net/eula" target="_blank" rel="noopener noreferrer">Minecraft EULA</a></span></label>
<progress id="srv-progress" aria-label="Server setup progress" max="1000" value="0" hidden></progress>
<p id="srv-message" class="server-feedback subtle" role="status"></p><button id="srv-restart" type="button" class="primary" hidden>Restart server</button> <button id="srv-action" class="primary" type="button">Start server</button>
<details id="srv-settings-panel" class="server-tools"><summary>Server settings</summary><p id="srv-settings-note" class="subtle">Applies on next start.</p>
<form id="srv-rename" class="settings-form"><label>Instance name <input name="name" id="srv-rename-name" maxlength="40" required></label>
<div class="wide"><button>Rename instance</button></div></form>
<h3>World and gameplay</h3>
<form id="srv-settings" class="settings-form"><label class="wide">Server name (MOTD) <input name="motd" maxlength="59"></label><label class="wide">World seed <input name="level-seed" maxlength="128" autocomplete="off" spellcheck="false" aria-describedby="srv-seed-help"><small id="srv-seed-help" class="subtle"></small></label><label>Max players <input name="max-players" type="number" min="1" max="20"></label><label>Difficulty <select name="difficulty"><option>peaceful</option><option>easy</option><option>normal</option><option>hard</option></select></label><label>Game mode <select name="gamemode"><option>survival</option><option>creative</option><option>adventure</option><option>spectator</option></select></label><label>View distance <input name="view-distance" type="number" min="3" max="12"></label><label>Simulation distance <input name="simulation-distance" type="number" min="3" max="12"></label><label class="check"><input name="pvp" type="checkbox"><span>PvP</span></label><label class="check"><input name="white-list" type="checkbox"><span>Whitelist only</span></label><div class="wide"><button id="srv-settings-save" class="primary">Save settings</button></div></form>
</details>
<details id="srv-console-panel" class="server-tools" hidden><summary>Server console</summary>
<div id="srv-console" class="console" role="log" aria-live="off"></div><form id="srv-command-form" class="console-input"><input id="srv-command" maxlength="200" autocomplete="off" spellcheck="false" placeholder="say Hello, list, whitelist add Steve…" aria-label="Server command"><button class="primary">Send</button></form><div class="chips"><button type="button" data-command="list">list</button><button type="button" data-command="save-all">save-all</button><button type="button" data-command="time set day">time set day</button><button type="button" data-command="weather clear">weather clear</button><button type="button" data-command="whitelist list">whitelist list</button></div><small class="subtle">Allowed: say, list, op, deop, whitelist, kick, ban, pardon, time, weather, difficulty, save-all, seed.</small>
</details>
</article></div></section>
<section id="detail" hidden><div class="instance-heading"><img id="instance-icon" alt=""><div><div class="eyebrow">Your instance</div><h1 id="name"></h1><p id="version" class="subtle"></p></div></div>
<div class="categories" role="group" aria-label="Content categories"><button class="category" data-kind="mods" aria-pressed="true"><span class="symbol" aria-hidden="true">◈</span><span>Mods<small>Add new possibilities</small></span></button><button class="category" data-kind="worlds" aria-pressed="false"><span class="symbol" aria-hidden="true">◎</span><span>Worlds<small>Bring a PC save</small></span></button><button class="category" data-kind="resources" aria-pressed="false"><span class="symbol" aria-hidden="true">▧</span><span>Resource packs<small>A different look</small></span></button><button class="category" data-kind="shaders" aria-pressed="false"><span class="symbol" aria-hidden="true">☀</span><span>Shaders<small>Light up your world</small></span></button><button class="category" data-kind="litematica" aria-pressed="false"><span class="symbol" aria-hidden="true">▱</span><span>Schematics<small>Your next build</small></span></button></div>
<section class="panel"><div class="section-head"><div><div class="eyebrow">Add to this instance</div><h2 id="category-title">Mods</h2></div><span id="file-count" class="badge">0 installed</span></div>
<label id="schematic-choice" hidden>Schematic mod <select id="schematic-mod"><option value="litematica">Litematica · .litematic</option><option value="worldedit">WorldEdit · .schem / .schematic</option></select></label>
<p id="destination" class="subtle"></p><div id="drop" class="upload-box"><p class="drop-hint">Drop files here</p><label for="files">or choose files to upload</label><input id="files" type="file" multiple><small>Up to @@UPLOAD_LABEL@@ per file. Existing files are kept.</small></div><div class="upload-actions"><button id="upload" class="primary">↑ Upload files</button><button id="cancel" hidden>Cancel upload</button></div><div id="queue" class="queue" aria-live="polite"></div></section>
<div class="section-head"><h2 id="installed-title">Installed files</h2><button id="refresh-list">↻ Refresh list</button></div><div id="list" class="panel"></div>
<details><summary>Compatibility &amp; upload details</summary><p>Mods need Fabric and matching dependencies. Shaders need matching Iris (OpenGL) or Vitrail (Vulkan). Schematics need the selected mod and its default folder. Uploading a file does not establish compatibility or install dependencies.</p><p>Modrinth-managed files keep their launcher metadata and must be uninstalled in the launcher. User uploads remain separate. Existing filenames are never replaced: remove the old user file explicitly, or rename your upload.</p></details></section>
<details><summary>Connection &amp; privacy</summary><p>This service is available only while the browser management screen or the Servers tab is open on your PS5. Leaving it revokes browser access. Sessions expire after 15 minutes. HTTP does not encrypt codes or files; use a trusted local network.</p><p>Instance icons: Prism Launcher and MultiMC contributors, CC-BY-SA-4.0. ProsperoCraft artwork belongs to the project. Original notices and attribution are included with the application.</p></details></section></main>
<script>
'use strict';
const $=id=>document.getElementById(id);let instance='',snapshot,upload=null,working=false,selectedKind='mods',listGeneration=0;
const categories={worlds:{title:'Worlds',accept:'.zip',hint:'Close the world on your PC and zip its Java Edition save folder, including level.dat. Use the same version and mods. Keep your original backup. Allow space for both the ZIP and the unpacked world (up to 16 GiB each). Open Singleplayer after import.'},mods:{title:'Mods',accept:'.jar',hint:'Fabric mod JARs. Choose versions and dependencies that match your instance.'},resources:{title:'Resource packs',accept:'.zip',hint:'Resource-pack ZIPs. Select your uploaded pack in Minecraft.'},shaders:{title:'Shaders',accept:'.zip',hint:'Shader-pack ZIPs. Requires matching Iris (OpenGL) or Vitrail (Vulkan).'},litematica:{title:'Schematics',accept:'.litematic',hint:'Litematica files → schematics/. Requires a compatible Litematica installation.'},worldedit:{title:'Schematics',accept:'.schem,.schematic',hint:'WorldEdit files → config/worldedit/schematics/. Requires compatible WorldEdit and world permissions.'}};
function chooseKind(kind){if(working)return;selectedKind=kind;for(let button of document.querySelectorAll('[data-kind]'))button.setAttribute('aria-pressed',String(button.dataset.kind===kind||(kind==='worldedit'&&button.dataset.kind==='litematica')));$('category-title').textContent=categories[kind].title;$('installed-title').textContent=kind==='worlds'?'Singleplayer saves':'Installed files';$('files').accept=categories[kind].accept;$('files').value='';queueRows=[];$('upload').textContent='↑ Upload files';$('queue').replaceChildren();$('schematic-choice').hidden=!['litematica','worldedit'].includes(kind);$('destination').textContent=categories[kind].hint;list()}
for(let button of document.querySelectorAll('[data-kind]'))button.onclick=()=>chooseKind(button.dataset.kind);$('schematic-mod').onchange=()=>chooseKind($('schematic-mod').value);
function status(text){$('status').textContent=text}
async function api(path,method='GET',headers={},body){let r=await fetch(path,{method,body,headers:{'X-Prospero-Request':'1',...headers},credentials:'same-origin',cache:'no-store'});let data=await r.json();if(!r.ok){if(r.status===401){$('pair').hidden=false;$('manager').hidden=true}throw Error(data.error||'Request failed')}return data}
function theme(tokens){for(let [k,v] of Object.entries(tokens))document.documentElement.style.setProperty('--'+k,v)}
async function refresh(){try{snapshot=await api('/api');theme(snapshot.theme);$('pair').hidden=true;$('manager').hidden=false;let serverMode=snapshot.mode==='server'||location.pathname==='/s';$('server').hidden=!serverMode;$('all-link').hidden=serverMode;if(serverMode){$('home-heading').hidden=true;$('detail').hidden=true;$('instances').replaceChildren();if(snapshot.mode==='server'&&location.pathname!=='/s')history.replaceState(null,'','/s');try{await loadServer();status('Connected to your PS5')}catch(e){status(e.message)}return}instance=location.pathname.startsWith('/instance/')?location.pathname.split('/')[2]:'';$('instances').replaceChildren();$('detail').hidden=!instance;$('home-heading').hidden=!!instance;
if(!instance){for(let i of snapshot.instances){let card=document.createElement('a');card.className='instance-card';card.href='/instance/'+i.id;let icon=document.createElement('img');icon.src='/icon/'+(i.icon||0);icon.alt='';let name=document.createElement('strong');name.textContent=i.name;let meta=document.createElement('small');meta.textContent=i.version+' · '+(i.loader==='fabric'?'Fabric':'Vanilla');let arrow=document.createElement('span');arrow.className='arrow';arrow.textContent='↗';arrow.setAttribute('aria-hidden','true');card.append(icon,name,meta,arrow);$('instances').append(card)}if(!snapshot.instances.length)$('instances').textContent='No instances yet. Create one in the launcher.'}
else{let i=snapshot.instances.find(i=>i.id===instance);if(!i){$('detail').hidden=true;throw Error('Instance unavailable. Return to All instances.')} $('name').textContent=i.name;$('version').textContent=i.version+' · '+(i.loader==='fabric'?'Fabric':'Vanilla');$('instance-icon').src='/icon/'+(i.icon||0);document.querySelector('[data-kind="mods"]').hidden=i.loader!=='fabric';chooseKind(i.loader==='fabric'?selectedKind:'resources')}status('Connected to your PS5')}catch(e){status(e.message||'Disconnected. Reopen the management screen on your PS5.')}}
async function list(){let kind=selectedKind,requestedInstance=instance,generation=++listGeneration;$('list').textContent='Loading installed files…';$('destination').textContent=categories[kind].hint;try{let files=await api('/content/'+requestedInstance+'/'+kind+'/list');if(generation!==listGeneration)return;$('list').replaceChildren();$('file-count').textContent=files.length+' installed';if(!files.length){let empty=document.createElement('p');empty.className='empty';empty.textContent='Nothing here yet. Upload your first file above.';$('list').append(empty)};for(let f of files){let row=document.createElement('div');row.className='file';let text=document.createElement('span');text.className='filename';text.textContent=f.name;if(kind==='worlds'){row.append(text);$('list').append(row);continue}let size=document.createElement('small');size.textContent=(f.size/1048576).toFixed(2)+' MiB';text.append(size);let remove=document.createElement('button');remove.textContent='Remove';remove.setAttribute('aria-label','Remove '+f.name);remove.onclick=async()=>{if(working||kind!==selectedKind||requestedInstance!==instance||!confirm('Permanently remove '+f.name+'?'))return;try{await api('/content/'+instance+'/'+kind+'/'+encodeURIComponent(f.name),'DELETE',{'X-Confirm-Delete':'yes'});status('Removed '+f.name);await list()}catch(e){status(e.message)}};row.append(text,remove);$('list').append(row)}}catch(e){if(generation===listGeneration)$('list').textContent=e.message}}
$('code').addEventListener('input',()=>{let field=$('code'),raw=field.value.replace(/[^a-z0-9]/gi,'').toUpperCase().slice(0,6);field.value=raw.length>3?raw.slice(0,3)+'-'+raw.slice(3):raw;});
$('pairForm').onsubmit=async e=>{e.preventDefault();try{await api('/pair','POST',{'X-Pair-Code':$('code').value.trim()});$('code').value='';await refresh()}catch(e){status(e.message)}};
$('refresh').onclick=refresh;$('refresh-list').onclick=list;$('revoke').onclick=async()=>{try{await api('/revoke','POST');$('manager').hidden=true;$('pair').hidden=false;status('Browser disconnected.')}catch(e){status(e.message)}};
$('cancel').onclick=()=>upload?.abort();
let queueRows=[];
function fmtSize(b){return b>=1073741824?(b/1073741824).toFixed(2)+' GiB':(b/1048576).toFixed(1)+' MiB'}
function renderQueue(){$('upload').textContent='↑ Upload files';let files=Array.from($('files').files);queueRows=files.map(f=>{let row=document.createElement('div');row.className='queue-row';let name=document.createElement('span');name.className='qname';name.textContent=f.name;let state=document.createElement('span');state.className='qstate';state.textContent=fmtSize(f.size)+' · ready';let bar=document.createElement('progress');bar.max=100;bar.value=0;bar.setAttribute('aria-label','Upload progress for '+f.name);row.append(name,state,bar);return {file:f,row,state,bar}});$('queue').replaceChildren(...queueRows.map(q=>q.row))}
$('files').addEventListener('change',renderQueue);
let dragDepth=0;const drop=$('drop');
drop.addEventListener('dragenter',e=>{e.preventDefault();if(working)return;dragDepth++;drop.classList.add('drag')});
drop.addEventListener('dragover',e=>{e.preventDefault();e.dataTransfer.dropEffect=working?'none':'copy'});
drop.addEventListener('dragleave',()=>{if(--dragDepth<=0){dragDepth=0;drop.classList.remove('drag')}});
drop.addEventListener('drop',e=>{e.preventDefault();dragDepth=0;drop.classList.remove('drag');if(working||!e.dataTransfer.files.length)return;let transfer=new DataTransfer();for(let f of e.dataTransfer.files)transfer.items.add(f);$('files').files=transfer.files;renderQueue();status(e.dataTransfer.files.length+' file(s) ready. Choose Upload files.')});
for(let ev of ['dragover','drop'])window.addEventListener(ev,e=>{if(!drop.contains(e.target))e.preventDefault()});
$('upload').onclick=async()=>{if(working)return;if(!queueRows.length)renderQueue();let rows=queueRows,kind=selectedKind;if(!rows.length){status('Choose or drop at least one file.');return}working=true;$('upload').disabled=true;for(let b of document.querySelectorAll('[data-kind],#schematic-mod,#files'))b.disabled=true;$('cancel').hidden=false;let ok=0,cancelled=false,retry=[];
for(let q of rows){if(cancelled){q.state.textContent='Skipped';retry.push(q);continue}let f=q.file;q.row.className='queue-row';q.bar.value=0;try{if(f.size>@@UPLOAD_BYTES@@)throw Error('Exceeds @@UPLOAD_LABEL@@');$('cancel').hidden=false;q.state.textContent='Uploading…';await new Promise((resolve,reject)=>{let x=upload=new XMLHttpRequest();let name=f.name;if(kind==='worlds'&&name.toLowerCase().endsWith('.zip')){let stem=name.slice(0,-4).replace(/[^a-zA-Z0-9 _()+-]/g,' ').trim().slice(0,116);name=(/^[a-zA-Z0-9]/.test(stem)?stem:'World '+stem).trim().slice(0,116)+'.zip'}x.open('PUT','/content/'+instance+'/'+kind+'/'+encodeURIComponent(name));x.setRequestHeader('X-Prospero-Request','1');const budget=Math.max(@@UPLOAD_MIN@@,Math.ceil(f.size/@@UPLOAD_RATE@@)*1000+@@UPLOAD_GRACE@@);x.timeout=budget*(kind==='worlds'?2:1)+60000;if(kind==='worlds')x.setRequestHeader('X-World-Progress','1');
let consumed=0;
function readProgress(){
 const text=x.responseText;
 let end;
 while((end=text.indexOf('\\n',consumed))>=0){
  const event=JSON.parse(text.slice(consumed,end));consumed=end+1;
  if(event.phase==='extracting'){
   const pct=Math.min(99,Math.floor(event.done*100/event.total));
   q.bar.value=pct;q.bar.setAttribute('aria-label','Extraction progress for '+f.name);
   q.state.textContent='Extracting '+pct+'% · '+fmtSize(event.done)+' / '+fmtSize(event.total);
  }else if(event.phase){
   q.bar.removeAttribute('value');
   q.state.textContent=event.phase==='verifying'?'Verifying world…':'Checking archive…';
  }
 }
}
x.upload.onload=()=>{if(kind==='worlds'){$('cancel').hidden=true;q.bar.removeAttribute('value');q.state.textContent='Checking archive…'}};
x.upload.onprogress=e=>{if(e.lengthComputable){q.bar.value=e.loaded/e.total*100;q.state.textContent='Uploading '+Math.floor(q.bar.value)+'% · '+fmtSize(e.total)}};
x.onprogress=()=>{if(kind==='worlds')readProgress()};
x.onload=()=>{
 try{
  const lines=x.responseText.trim().split('\\n');
  const data=JSON.parse(lines[lines.length-1]);
  if(x.status===200&&data.result)resolve();
  else reject(Error(data.error||'Transfer interrupted. Check the installed list.'));
 }catch(e){reject(Error('Invalid server response'))}
};
x.onerror=()=>reject(Error('Disconnected. Check the PS5 management screen.'));x.ontimeout=()=>reject(Error('Upload timed out'));x.onabort=()=>{cancelled=true;reject(Error('Cancelled. Refresh the list to check this file.'))};x.send(f)});q.bar.value=100;q.state.textContent=kind==='worlds'?'Imported':'Uploaded';q.row.classList.add('done');ok++}catch(e){q.state.textContent=e.message;q.row.classList.add('failed');retry.push(q)}}
queueRows=retry;
status((cancelled?'Upload cancelled. ':'')+ok+(kind==='worlds'?' imported.':' uploaded.')+(retry.length?' '+retry.length+' file(s) ready to retry.':''));
working=false;upload=null;$('upload').disabled=false;$('upload').textContent=retry.length?'Retry remaining files':'↑ Upload files';
for(let b of document.querySelectorAll('[data-kind],#schematic-mod,#files'))b.disabled=false;
$('cancel').hidden=true;if(!retry.length)$('files').value='';await list()};
let server=null,serverBusy=false;
const serverLabels={SELECT:'Server offline',PREPARING:'Preparing server',STARTING:'Starting server',RUNNING:'Online on your network',STOPPING:'Saving world',STOPPED:'Server stopped',FAILED:'Server stopped with an error'};
function renderServer(s){
let switched=server?.instance!==s.instance;if(switched)settingsDirty=false;server=s;
$('srv-state').textContent=serverLabels[s.state]||s.state;$('srv-dot').className='dot'+(s.state==='RUNNING'?' on':'');
$('srv-title').textContent=s.name;$('srv-world').textContent='Vanilla '+s.version+' · '+s.world;
$('srv-address').textContent=s.state==='RUNNING'?s.address:'';
let list=$('srv-instance-list'),versions=$('srv-create-version'),key=JSON.stringify(s.instances);
if(list.dataset.options!==key){
 let focused=list.contains(document.activeElement)?document.activeElement.dataset.server:null;
 list.replaceChildren(...s.instances.map(i=>{
  let button=document.createElement('button'),name=document.createElement('strong'),meta=document.createElement('small');
  button.type='button';button.dataset.server=i.id;name.textContent=i.name;meta.textContent='Vanilla '+i.version;
  button.append(name,meta);return button;
 }));
 list.dataset.options=key;
 if(focused)Array.from(list.children).find(button=>button.dataset.server===focused)?.focus({preventScroll:true});
}
let selectedButton;
for(let button of list.children){
 let selected=button.dataset.server===s.instance;
 button.setAttribute('aria-current',String(selected));
 button.setAttribute('aria-disabled',String(!s.instancesEditable||serverBusy));
 if(selected)selectedButton=button;
}
if(switched&&selectedButton){
 let top=selectedButton.offsetTop;
 if(top<list.scrollTop)list.scrollTop=top;
 else if(top+selectedButton.offsetHeight>list.scrollTop+list.clientHeight)list.scrollTop=top+selectedButton.offsetHeight-list.clientHeight;
}
if(!versions.options.length)versions.replaceChildren(...s.versions.map(v=>new Option(v,v)));
let editable=s.instancesEditable&&!serverBusy;
for(let id of ['srv-create','srv-rename'])for(let el of $(id).elements)el.disabled=!editable;
$('srv-new').hidden=!s.instancesEditable;$('srv-new').disabled=!editable;
$('srv-rename').hidden=!s.instancesEditable;
if(!s.instancesEditable)setCreateOpen(false);
if(switched){$('srv-settings-panel').open=false;$('srv-eula').checked=false;versions.value=s.version}
if(switched||document.activeElement!==$('srv-rename-name')&&$('srv-rename-name').dataset.saved!==s.name){
 $('srv-rename-name').value=s.name;$('srv-rename-name').dataset.saved=s.name;
}
let setup=s.state==='SELECT';$('srv-download').hidden=!setup;$('srv-download').textContent=s.download;$('srv-eula-row').hidden=!setup||s.eula;$('srv-progress').hidden=s.state!=='PREPARING';$('srv-progress').value=s.progress;$('srv-message').textContent=s.message||({RUNNING:'Players can join now. Save and stop saves the world first.',STARTING:'Loading the world. The first start can take longer.',STOPPING:'Saving the world. Keep ProsperoCraft open.',STOPPED:'The server shut down and saved its world.',FAILED:'The server stopped with an error. Check the reports.'}[s.state]||'');
$('srv-restart').hidden=s.state!=='STOPPED';$('srv-restart').disabled=serverBusy||s.settingsOnConsole||!s.eula;
$('srv-action').classList.toggle('primary',s.state!=='STOPPED');
let action={SELECT:'Start server',PREPARING:'Cancel setup',RUNNING:'Save and stop',STOPPED:'Return to launcher',FAILED:'Return to launcher'}[s.state];$('srv-action').hidden=!action;$('srv-action').textContent=action||'';$('srv-action').disabled=serverBusy||s.settingsOnConsole;
let online=s.state==='RUNNING';$('srv-online').hidden=!online;$('srv-join').hidden=!s.address;$('srv-players').textContent=online?(s.players.length+' / '+s.maxPlayers+' players'+(s.players.length?': '+s.players.join(', '):'')):'';$('srv-uptime').textContent=online?'Up '+duration(s.uptime):'';
$('srv-console-panel').hidden=!online;if(online&&s.consoleSerial!==consoleSerial){consoleSerial=s.consoleSerial;let box=$('srv-console'),bottom=box.scrollHeight-box.scrollTop-box.clientHeight<40;box.textContent=s.console.join('\\n');if(bottom)box.scrollTop=box.scrollHeight}
let form=$('srv-settings');for(let el of form.elements)if(el.name||el.id==='srv-settings-save')el.disabled=!s.settingsEditable||serverBusy||(el.name==='level-seed'&&!s.seedEditable);$('srv-seed-help').textContent=s.seedEditable?'For a new world. Leave blank for a random seed.':'This version already has a world. Its seed is set.';$('srv-settings-note').textContent=s.settingsOnConsole?'Server settings are open on your PS5.':s.settingsEditable?'Changes apply the next time the server starts.':'Stop the server to change these settings.';
if(!settingsDirty&&s.settings){
 settingsBaseline=s.settings;
 for(let [k,v] of Object.entries(s.settings)){
  let el=form.elements[k];if(!el)continue;
  if(el.type==='checkbox')el.checked=v==='true';else if(el.value!==v)el.value=v;
 }
}}
let consoleSerial=-1,settingsDirty=false,settingsBaseline={};
function duration(t){let h=Math.floor(t/3600),m=Math.floor(t%3600/60);return h?h+'h '+m+'m':m?m+'m':'under a minute'}
$('srv-settings').addEventListener('input',()=>{settingsDirty=true});
$('srv-settings').onsubmit=async e=>{
 e.preventDefault();if(!server||serverBusy||!server.settingsEditable)return;
 let changes={};
 for(let el of e.target.elements)if(el.name&&!el.disabled){
  let value=el.type==='checkbox'?String(el.checked):el.value;
  if(value!==settingsBaseline[el.name])changes[el.name]=value;
 }
 if(!Object.keys(changes).length){settingsDirty=false;renderServer(server);status('Server settings are up to date.');return}
 let values={version:server.version,instance:server.instance,...changes};
 serverBusy=true;renderServer(server);
 try{let next=await api('/server/settings','POST',{'Content-Type':'application/json'},JSON.stringify(values));settingsDirty=false;renderServer(next);status('Server settings saved.')}
 catch(e){status(e.message)}
 finally{serverBusy=false;renderServer(server)}
};
async function editServerInstance(action,values){
 if(!server||serverBusy||!server.instancesEditable)return false;
 serverBusy=true;renderServer(server);
 try{
  renderServer(await api('/server/'+action+'-instance','POST',{'Content-Type':'application/json'},JSON.stringify(values)));
  status(action==='create'?'Server instance created.':action==='rename'?'Server instance renamed.':'Server instance selected.');
  return true;
 }catch(e){status(e.message);return false}
 finally{serverBusy=false;renderServer(server)}
}
function canSwitchServer(){
 return !settingsDirty||confirm('Switch instances and discard unsaved server settings?');
}
$('srv-instance-list').onclick=async e=>{
 let id=e.target.closest('button[data-server]')?.dataset.server;
 if(!id||!server||id===server.instance||!canSwitchServer())return;
 if(await editServerInstance('select',{id})&&matchMedia('(max-width:680px)').matches)$('srv-title').focus();
};
function setCreateOpen(open){
 $('srv-create').hidden=!open;$('srv-new').setAttribute('aria-expanded',String(open));
}
$('srv-new').onclick=()=>{
 let open=$('srv-create').hidden;setCreateOpen(open);
 if(open)$('srv-create').elements.name.focus();
};
$('srv-create-cancel').onclick=()=>{setCreateOpen(false);$('srv-new').focus()};
$('srv-create').onsubmit=async e=>{
 e.preventDefault();if(!canSwitchServer())return;
 let fields=e.target.elements;
 if(await editServerInstance('create',{name:fields.name.value,version:fields.version.value})){
  fields.name.value='';setCreateOpen(false);$('srv-title').focus();
 }
};
$('srv-rename').onsubmit=async e=>{
 e.preventDefault();
 await editServerInstance('rename',{id:server.instance,name:$('srv-rename-name').value});
};
async function sendCommand(text){if(!text)return;try{renderServer(await api('/server/command','POST',{'Content-Type':'text/plain'},text));status('Sent: '+text)}catch(e){status(e.message)}}
$('srv-command-form').onsubmit=async e=>{e.preventDefault();let text=$('srv-command').value.trim();await sendCommand(text);$('srv-command').value=''};
for(let chip of document.querySelectorAll('[data-command]'))chip.onclick=()=>sendCommand(chip.dataset.command);
$('srv-copy').onclick=async()=>{let text=$('srv-address').textContent;try{if(navigator.clipboard&&window.isSecureContext)await navigator.clipboard.writeText(text);else{let area=document.createElement('textarea');area.value=text;area.setAttribute('readonly','');area.style.position='fixed';area.style.opacity='0';document.body.append(area);area.select();let ok=document.execCommand('copy');area.remove();if(!ok)throw Error()}status('Address copied: '+text)}catch(e){status('Copy failed. Select the address and copy it manually.')}};
async function loadServer(){let previous=server,next=await api('/server');if(!serverBusy&&server===previous)renderServer(next)}
$('srv-restart').onclick=async()=>{
 if(!server||server.state!=='STOPPED'||serverBusy||server.settingsOnConsole)return;
 if(settingsDirty){status('Save your server settings before restarting.');return}
 serverBusy=true;$('srv-restart').disabled=true;$('srv-action').disabled=true;
 try{
  renderServer(await api('/server/restart','POST',{'X-Server-Version':server.instance}));
  status('Restarting the server. Pair again with the new code on your PS5.');
 }catch(e){status(e.message)}finally{serverBusy=false;if(server)renderServer(server)}
};
$('srv-action').onclick=async()=>{if(!server||serverBusy||server.settingsOnConsole)return;let op={SELECT:'start',PREPARING:'cancel',RUNNING:'stop',STOPPED:'return',FAILED:'return'}[server.state];if(!op)return;if(op==='start'&&settingsDirty){status('Save your server settings before starting.');return}if(op==='start'&&!server.eula&&!$('srv-eula').checked){status('Accept the Minecraft EULA first.');return}if(op==='stop'&&!confirm('Save the world and stop the server?'))return;serverBusy=true;$('srv-action').disabled=true;try{renderServer(await api('/server/'+op,'POST',{'X-Server-Version':server.instance,'X-Accept-Eula':$('srv-eula').checked?'yes':'no'}));status(op==='start'?'Starting. ProsperoCraft restarts into server mode; pair again with the new code.':op==='return'?'Returning to the launcher on your PS5.':'Request sent to your PS5.')}catch(e){status(e.message)}finally{serverBusy=false;if(server)renderServer(server)}};
setInterval(async()=>{if(document.hidden||serverBusy||$('server').hidden||$('manager').hidden)return;try{await loadServer()}catch(e){status(e.message||'Disconnected. Pair again with the code on your PS5.')}},2000);
setInterval(async()=>{if(document.hidden||working||$('manager').hidden)return;try{let next=await api('/api');theme(next.theme)}catch(e){status(e.message||'Disconnected')}},5000);refresh();
</script></html>
""".replace("@@UPLOAD_LABEL@@",ProsperoWeb.UPLOAD_LABEL).replace("@@UPLOAD_BYTES@@",Long.toString(ProsperoWeb.MAX_UPLOAD)).replace("@@UPLOAD_MIN@@",Long.toString(ProsperoWeb.UPLOAD_MS)).replace("@@UPLOAD_RATE@@",Long.toString(ProsperoWeb.UPLOAD_RATE)).replace("@@UPLOAD_GRACE@@",Long.toString(ProsperoWeb.UPLOAD_GRACE_MS));
}
