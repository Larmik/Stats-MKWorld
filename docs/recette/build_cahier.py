#!/usr/bin/env python3
"""Génère docs/recette/CAHIER_TESTS.html (page interactive autonome) à partir de docs/recette/CAHIER_TESTS.md.

Le .md reste la source : relancer ce script après toute modification.
Les résultats (statut, notes, en-tête de recette) sont stockés dans le localStorage du navigateur.
Format d'import / export : cf. § 0.5 du cahier (clés facultatives `by`, `cap`, `dump` d'un agent).
"""
import html, json, re, pathlib

DOCS = pathlib.Path(__file__).resolve().parent
SRC, OUT = DOCS / 'CAHIER_TESTS.md', DOCS / 'CAHIER_TESTS.html'


def inline(s):
    s = html.escape(s, quote=False)
    s = re.sub(r'`([^`]+)`', r'<code>\1</code>', s)
    s = re.sub(r'\*\*(.+?)\*\*', r'<strong>\1</strong>', s)
    s = re.sub(r'(?<![\w*])\*(?!\s)(.+?)(?<!\s)\*(?![\w*])', r'<em>\1</em>', s)
    s = re.sub(r'\[([^\]]+)\]\((#[^)]+)\)', lambda m: f'<a href="{slug_anchor(m.group(2))}">{m.group(1)}</a>', s)
    # renvois « CT-12.5 » vers la carte correspondante (hors balises code)
    parts = re.split(r'(<code>.*?</code>)', s)
    parts = [p if p.startswith('<code>') else re.sub(r'\bCT-(\d+)\.(\d+)\b', r'<a class="ref" href="#ct-\1-\2">CT-\1.\2</a>', p) for p in parts]
    return ''.join(parts)


def slug_anchor(a):
    m = re.match(r'#(\d+)-', a)
    return f'#s{m.group(1)}' if m else a


def render_block(lines):
    """Mini rendu Markdown : tableaux, citations, listes, paragraphes."""
    out, i = [], 0
    while i < len(lines):
        l = lines[i]
        if not l.strip():
            i += 1
        elif l.startswith('### '):
            out.append(f'<h3>{inline(l[4:])}</h3>')
            i += 1
        elif l.startswith('|'):
            rows = []
            while i < len(lines) and lines[i].startswith('|'):
                rows.append([c.strip() for c in lines[i].strip().strip('|').split('|')])
                i += 1
            head, body = rows[0], [r for r in rows[2:]]
            out.append('<div class="tw"><table><thead><tr>' + ''.join(f'<th>{inline(c)}</th>' for c in head) + '</tr></thead><tbody>'
                       + ''.join('<tr>' + ''.join(f'<td>{inline(c)}</td>' for c in r) + '</tr>' for r in body) + '</tbody></table></div>')
        elif l.startswith('>'):
            q = []
            while i < len(lines) and lines[i].startswith('>'):
                q.append(lines[i].lstrip('> ').rstrip())
                i += 1
            out.append('<blockquote>' + inline(' '.join(q)) + '</blockquote>')
        elif re.match(r'\s*([-*]|\d+\.) ', l):
            ordered = bool(re.match(r'\s*\d+\.', l))
            items = []
            while i < len(lines) and re.match(r'\s*([-*]|\d+\.) ', lines[i]):
                items.append(re.sub(r'^\s*([-*]|\d+\.) ', '', lines[i]))
                i += 1
            tag = 'ol' if ordered else 'ul'
            out.append(f'<{tag}>' + ''.join(f'<li>{inline(x)}</li>' for x in items) + f'</{tag}>')
        else:
            p = []
            while i < len(lines) and lines[i].strip() and not lines[i].startswith(('|', '>')):
                p.append(lines[i].strip())
                i += 1
            out.append('<p>' + inline(' '.join(p)) + '</p>')
    return '\n'.join(out)


def parse(md):
    intro, sections, cur, test = [], [], None, None
    for line in md.splitlines():
        if line.startswith('# ') and cur is None and not sections:
            title = line[2:]
        elif m := re.match(r'## (\d+)\. (.+)', line):
            cur = {'n': int(m.group(1)), 'title': m.group(2), 'pre': [], 'tests': []}
            sections.append(cur)
            test = None
        elif m := re.match(r'### (CT-(\d+\.\d+)) — (.+?)\s*$', line):
            tags = re.findall(r'`(#\d+)`', m.group(3))
            name = re.sub(r'\s*`#\d+`', '', m.group(3))
            icons = ''.join(ch for ch in name if ch in '📱🔥🧰🎯🔧')
            name = re.sub(r'\s*[📱🔥🧰🎯🔧]+\s*$', '', name).strip()
            test = {'id': m.group(1), 'name': name, 'icons': icons, 'tickets': tags, 'fields': [], 'exec': ''}
            cur['tests'].append(test)
        elif line.startswith('### ') and cur is not None:
            test = None
            cur['pre'].append(line)
        elif line.strip() == '---':
            test = None
        elif test is not None:
            if re.match(r'- \[[ x!]\] OK', line) or re.match(r'- Note', line):
                continue
            m = re.match(r'- \*\*(.+?)\*\* : (.*)', line)
            if m:
                test['fields'].append([m.group(1), m.group(2)])
                if m.group(1).startswith('N/A'):
                    test['na'] = True
                if m.group(1) == 'Exécution' and (e := re.match(r'`([\w-]+)`', m.group(2))):
                    test['exec'] = e.group(1)
            elif test['fields'] and line.strip():
                test['fields'][-1][1] += ' ' + line.strip()
        elif cur is not None:
            cur['pre'].append(line)
        else:
            intro.append(line)
    return title, intro, sections


def render(title, intro, sections):
    nav, body = [], []
    smoke = {x for s in sections if s['title'].startswith('Test de fumée') for x in re.findall(r'CT-\d+\.\d+', '\n'.join(s['pre']))}
    for s in sections:
        sid = f's{s["n"]}'
        live = s['title'].startswith('Synthèse')
        nav.append(f'<a href="#{sid}" data-s="{s["n"]}"><span>{s["n"]}. {inline(s["title"])}</span><b class="cnt"></b></a>')
        cards = ''
        for t in s['tests']:
            f = ''.join(f'<div class="f"><span>{inline(k)}</span><div>{inline(v)}</div></div>' for k, v in t['fields'])
            tk = ''.join(f'<span class="tk">{x}</span>' for x in t['tickets'])
            cid = t['id'].lower().replace('.', '-')
            cards += f'''<article class="t" id="{cid}" data-id="{t['id']}" data-s="{s['n']}" data-icons="{t['icons']}" data-smoke="{1 if t['id'] in smoke else 0}" data-exec="{t['exec']}" data-na="{1 if t.get('na') else 0}">
<header><span class="cid">{t['id']}</span><h4>{inline(t['name'])}</h4><span class="ic">{t['icons']}</span>{tk}</header>
{f}
<div class="res"></div>
<div class="act"><div class="seg" role="radiogroup">
<button data-v="ok" title="OK">✓ OK</button><button data-v="ko" title="KO">✗ KO</button><button data-v="bl" title="Bloqué">Bloqué</button><button data-v="ne" title="Non exécuté">Non exécuté</button><button data-v="na" title="Hors périmètre v1, exclu des totaux">N/A</button></div>
<textarea placeholder="Note : écart observé, appareil, version, capture…" rows="1"></textarea></div></article>'''
        if live:
            extra = '<div id="synth"></div><div id="meta"><label>Date de recette <input data-k="date" type="date"></label><label>Version testée <input data-k="version"></label><label>Testeur <input data-k="tester"></label><label class="dec">Décision <select data-k="decision"><option value="">—</option><option>Recette validée</option><option>Corrections à faire (voir KO)</option></select></label></div>'
            pre = ''
        else:
            extra, pre = '', render_block(s['pre'])
        body.append(f'<section id="{sid}" data-s="{s["n"]}"><h2><button class="fold" aria-label="Replier">▾</button>{s["n"]}. {inline(s["title"])}<span class="cnt"></span></h2><div class="sb">{pre}{cards}{extra}</div></section>')
    return title, render_block(intro), '\n'.join(nav), '\n'.join(body)


PAGE = r'''<!DOCTYPE html>
<html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>__TITLE__ — Stats MKWorld</title>
<style>
:root{--bg:#f6f7f9;--fg:#1d2330;--mut:#5d6677;--card:#fff;--bd:#dfe3ea;--ok:#1f9d55;--ko:#d93a3a;--bl:#d9822b;--ne:#7a8294;--acc:#3b5bdb;--code:#eef1f6}
@media(prefers-color-scheme:dark){:root{--bg:#10131a;--fg:#e6e9f0;--mut:#98a2b5;--card:#181c26;--bd:#2a3040;--ok:#3ec27a;--ko:#ff6b6b;--bl:#f0a04b;--ne:#8f98ab;--acc:#7c93ff;--code:#222838}}
*{box-sizing:border-box}html{scroll-behavior:smooth;scroll-padding-top:84px}
body{margin:0;background:var(--bg);color:var(--fg);font:15px/1.5 system-ui,-apple-system,Segoe UI,Roboto,sans-serif}
a{color:var(--acc)}code{background:var(--code);padding:1px 5px;border-radius:4px;font-size:.92em}
#top{position:sticky;top:0;z-index:20;background:var(--card);border-bottom:1px solid var(--bd);padding:8px 16px;display:flex;flex-wrap:wrap;gap:10px;align-items:center}
#top h1{font-size:16px;margin:0 8px 0 0}
#bar{flex:1 1 220px;min-width:160px;height:12px;border-radius:6px;background:var(--code);overflow:hidden;display:flex}
#bar i{display:block;height:100%}#bar .o{background:var(--ok)}#bar .k{background:var(--ko)}#bar .b{background:var(--bl)}#bar .n{background:var(--ne)}
#pct{font-variant-numeric:tabular-nums;font-size:13px;color:var(--mut);white-space:nowrap}
input[type=search],input:not([type]),input[type=date],select,textarea{font:inherit;color:inherit;background:var(--bg);border:1px solid var(--bd);border-radius:6px;padding:5px 8px}
.chips{display:flex;flex-wrap:wrap;gap:5px}.chip{border:1px solid var(--bd);background:var(--bg);color:var(--fg);border-radius:14px;padding:3px 10px;cursor:pointer;font:inherit;font-size:13px}
.chip.on{background:var(--acc);border-color:var(--acc);color:#fff}
.btn{border:1px solid var(--bd);background:var(--bg);color:var(--fg);border-radius:6px;padding:5px 10px;cursor:pointer;font:inherit;font-size:13px}.btn:hover{border-color:var(--acc)}
#wrap{display:flex;align-items:flex-start;max-width:1400px;margin:0 auto}
nav{position:sticky;top:64px;flex:0 0 270px;max-height:calc(100vh - 70px);overflow:auto;padding:10px 6px 30px 14px;font-size:13px}
nav a{display:flex;justify-content:space-between;gap:6px;text-decoration:none;color:var(--fg);padding:4px 8px;border-radius:6px}
nav a:hover{background:var(--code)}nav a.cur{background:var(--code);font-weight:600}.cnt{color:var(--mut);font-size:12px;font-weight:400;font-variant-numeric:tabular-nums;white-space:nowrap}
nav a.done .cnt{color:var(--ok)}nav a.bad .cnt{color:var(--ko)}
main{flex:1;min-width:0;padding:16px 20px 80px}
section{margin-bottom:26px}h3{font-size:16px;margin:16px 0 4px}h2{font-size:19px;margin:24px 0 10px;display:flex;align-items:center;gap:8px}h2 .cnt{margin-left:auto}
.fold{border:0;background:none;color:var(--mut);cursor:pointer;font-size:16px;padding:0 4px;transition:transform .15s}section.shut .fold{transform:rotate(-90deg)}section.shut .sb{display:none}
.t{background:var(--card);border:1px solid var(--bd);border-left:5px solid var(--bd);border-radius:8px;padding:10px 14px;margin:10px 0}
.t.ok{border-left-color:var(--ok)}.t.ko{border-left-color:var(--ko);background:color-mix(in srgb,var(--ko) 6%,var(--card))}.t.bl{border-left-color:var(--bl)}.t.ne{border-left-color:var(--ne);opacity:.8}.t.na{border-left-color:var(--ne);opacity:.5}
.t header{display:flex;flex-wrap:wrap;align-items:baseline;gap:8px}.t h4{margin:0;font-size:15px}.cid{font:600 12px ui-monospace,monospace;background:var(--code);border-radius:4px;padding:2px 6px}
.tk{font-size:12px;color:var(--mut);border:1px solid var(--bd);border-radius:10px;padding:0 7px}.ic{margin-left:auto}
.f{display:flex;gap:10px;margin:4px 0;font-size:14px}.f>span{flex:0 0 84px;color:var(--mut);font-weight:600}.f>div{flex:1}
.act{display:flex;gap:10px;align-items:flex-start;margin-top:8px;flex-wrap:wrap}
.seg{display:flex;border:1px solid var(--bd);border-radius:6px;overflow:hidden}.seg button{border:0;background:var(--bg);color:var(--fg);padding:5px 12px;cursor:pointer;font:inherit;font-size:13px;border-right:1px solid var(--bd)}.seg button:last-child{border:0}
.seg button.on[data-v=ok]{background:var(--ok);color:#fff}.seg button.on[data-v=ko]{background:var(--ko);color:#fff}.seg button.on[data-v=bl]{background:var(--bl);color:#fff}.seg button.on[data-v=ne]{background:var(--ne);color:#fff}
textarea{flex:1 1 260px;min-height:32px;resize:vertical}
blockquote{margin:8px 0;padding:6px 14px;border-left:4px solid var(--acc);background:var(--code);border-radius:0 6px 6px 0}
.tw{overflow-x:auto}table{border-collapse:collapse;margin:8px 0;font-size:14px}th,td{border:1px solid var(--bd);padding:4px 9px;text-align:left}th{background:var(--code)}
#synth td:nth-child(n+2),#synth th:nth-child(n+2){text-align:right}#meta{display:flex;flex-wrap:wrap;gap:14px;margin-top:14px}#meta label{display:flex;flex-direction:column;font-size:13px;color:var(--mut);gap:3px}
.res{font-size:13px;color:var(--mut);margin-top:6px}.res b{color:var(--fg)}.res pre{margin:4px 0;padding:6px;background:var(--code);border-radius:6px;white-space:pre-wrap;max-height:160px;overflow:auto}
.hide{display:none!important}.t:target{outline:2px solid var(--acc)}
a.ref{font:12px ui-monospace,monospace}
@media(max-width:860px){nav{display:none}main{padding:12px}}
@media print{#top,nav,.act .seg{display:none}.t{break-inside:avoid}textarea{border:0}}
</style></head><body>
<div id="top"><h1>__TITLE__</h1><div id="bar"><i class="o"></i><i class="k"></i><i class="b"></i><i class="n"></i></div><span id="pct"></span>
<input type="search" id="q" placeholder="Rechercher (CT, mot, #ticket)…">
<div class="chips" id="fs"><button class="chip on" data-f="all">Tous</button><button class="chip" data-f="todo">À faire</button><button class="chip" data-f="ok">OK</button><button class="chip" data-f="ko">KO</button><button class="chip" data-f="bl">Bloqué</button><button class="chip" data-f="ne">Non exécuté</button><button class="chip" data-f="na">N/A</button><button class="chip" data-f="smoke" title="Test de fumée">Fumée</button></div>
<div class="chips" id="ft"><button class="chip" data-t="📱">📱</button><button class="chip" data-t="🔥">🔥</button><button class="chip" data-t="🧰">🧰</button><button class="chip" data-t="🎯">🎯</button><button class="chip" data-t="🔧">🔧</button></div>
<div class="chips" id="fe" title="Classe d'exécution"><button class="chip" data-e="auto">auto</button><button class="chip" data-e="auto-script">auto-script</button><button class="chip" data-e="semi">semi</button><button class="chip" data-e="manuel">manuel</button></div>
<button class="btn" id="exp" title="Télécharger les résultats (JSON)">Exporter</button><button class="btn" id="imp">Importer</button><button class="btn" id="md" title="Copier les KO et notes en Markdown">Copier le rapport</button><button class="btn" id="rst">Réinitialiser</button><input type="file" id="file" accept=".json" class="hide">
</div>
<div id="wrap"><nav>__NAV__</nav><main><div id="intro">__INTRO__</div>__BODY__</main></div>
<script>
const KEY='cahier-tests-mkworld-v2';
let S;try{S=JSON.parse(localStorage.getItem(KEY))||{}}catch(e){S={}}S.r=S.r||{};S.m=S.m||{};
const save=()=>{try{localStorage.setItem(KEY,JSON.stringify(S))}catch(e){}};
const $=(s,r=document)=>r.querySelector(s),$$=(s,r=document)=>[...r.querySelectorAll(s)];
const cards=$$('.t'),state={f:'all',t:new Set(),e:new Set(),q:''};
const NA=new Set(cards.filter(c=>c.dataset.na==='1').map(c=>c.dataset.id));
const get=id=>S.r[id]||{v:NA.has(id)?'na':'',n:''};
function paint(c){const r=get(c.dataset.id);c.classList.remove('ok','ko','bl','ne','na');if(r.v)c.classList.add(r.v);
 $$('.seg button',c).forEach(b=>b.classList.toggle('on',b.dataset.v===r.v));const x=$('.res',c);x.innerHTML='';if(r.by||r.cap||r.dump){x.append(Object.assign(document.createElement('b'),{textContent:'Exécuté : '+(r.by||'?')}));if(r.cap){const a=document.createElement('a');if(/^(https?:\/\/|[\w.\/-]+$)/.test(r.cap))a.href=r.cap;a.textContent=' · capture';x.append(a)}if(r.dump)x.append(Object.assign(document.createElement('pre'),{textContent:r.dump}))}
 const ta=$('textarea',c);if(ta.value!==r.n)ta.value=r.n;grow(ta)}
function grow(t){t.style.height='auto';t.style.height=Math.min(t.scrollHeight+2,260)+'px'}
function stats(){const secs={};let o=0,k=0,b=0,n=0,a=0;
 cards.forEach(c=>{const s=c.dataset.s,v=get(c.dataset.id).v;secs[s]=secs[s]||{t:0,ok:0,ko:0,bl:0,ne:0,na:0};if(v==='na'){secs[s].na++;a++;return}secs[s].t++;if(v){secs[s][v]++;}if(v==='ok')o++;if(v==='ko')k++;if(v==='bl')b++;if(v==='ne')n++});
 const T=cards.length-a;$('#bar .o').style.width=o/T*100+'%';$('#bar .k').style.width=k/T*100+'%';$('#bar .b').style.width=b/T*100+'%';$('#bar .n').style.width=n/T*100+'%';
 $('#pct').textContent=`${o+k+b+n}/${T} renseignés · ${o} OK · ${k} KO · ${b} Bloqué · ${n} Non exécuté · ${a} N/A (exclus)`;
 for(const s in secs){const x=secs[s],d=x.ok+x.ko+x.bl+x.ne,txt=`${d}/${x.t}`;
  const a=$(`nav a[data-s="${s}"]`);if(a){$('.cnt',a).textContent=txt;a.classList.toggle('done',d===x.t&&!x.ko);a.classList.toggle('bad',x.ko>0)}
  const h=$(`section[data-s="${s}"] h2 .cnt`);if(h)h.textContent=x.t?txt+(x.ko?` · ${x.ko} KO`:''):''}
 const names={};$$('nav a').forEach(a=>names[a.dataset.s]=a.firstChild.textContent);
 let h='<table><thead><tr><th>Section</th><th>Cas</th><th>OK</th><th>KO</th><th>Bloqué</th><th>Non exécuté</th><th>N/A</th><th>Restant</th></tr></thead><tbody>';
 for(const s in secs){const x=secs[s];h+=`<tr><td>${names[s]}</td><td>${x.t}</td><td>${x.ok}</td><td>${x.ko}</td><td>${x.bl}</td><td>${x.ne}</td><td>${x.na}</td><td>${x.t-x.ok-x.ko-x.bl-x.ne}</td></tr>`}
 h+=`<tr><th>Total</th><th>${T}</th><th>${o}</th><th>${k}</th><th>${b}</th><th>${n}</th><th>${a}</th><th>${T-o-k-b-n}</th></tr></tbody></table>`;$('#synth').innerHTML=h}
function filter(){const q=state.q.toLowerCase();
 cards.forEach(c=>{const v=get(c.dataset.id).v;let show=true;
  if(state.f==='todo')show=!v||v==='ne';else if(state.f==='smoke')show=c.dataset.smoke==='1';else if(state.f!=='all')show=v===state.f;
  if(show&&state.t.size)show=[...state.t].every(i=>c.dataset.icons.includes(i));
  if(show&&state.e.size)show=state.e.has(c.dataset.exec);
  if(show&&q)show=c.textContent.toLowerCase().includes(q)||get(c.dataset.id).n.toLowerCase().includes(q);
  c.classList.toggle('hide',!show)});
 $$('section').forEach(s=>{if(!$('.t',s))return;s.classList.toggle('hide',!$$('.t:not(.hide)',s).length&&(state.f!=='all'||state.t.size||state.e.size||q))})}
function refresh(c){if(c)paint(c);stats();filter();save()}
cards.forEach(c=>{const id=c.dataset.id;paint(c);
 $$('.seg button',c).forEach(b=>b.onclick=()=>{const r=S.r[id]=get(id);r.v=r.v===b.dataset.v?'':b.dataset.v;r.d=Date.now();refresh(c)});
 $('textarea',c).oninput=e=>{const r=S.r[id]=get(id);r.n=e.target.value;grow(e.target);save()}});
$$('#meta [data-k]').forEach(i=>{i.value=S.m[i.dataset.k]||'';i.onchange=i.oninput=()=>{S.m[i.dataset.k]=i.value;save()}});
$$('#fs .chip').forEach(b=>b.onclick=()=>{state.f=b.dataset.f;$$('#fs .chip').forEach(x=>x.classList.toggle('on',x===b));filter()});
$$('#ft .chip').forEach(b=>b.onclick=()=>{const t=b.dataset.t;state.t.has(t)?state.t.delete(t):state.t.add(t);b.classList.toggle('on');filter()});
$$('#fe .chip').forEach(b=>b.onclick=()=>{const e=b.dataset.e;state.e.has(e)?state.e.delete(e):state.e.add(e);b.classList.toggle('on');filter()});
$('#q').oninput=e=>{state.q=e.target.value;filter()};
$$('.fold').forEach(b=>b.onclick=()=>b.closest('section').classList.toggle('shut'));
$('#exp').onclick=()=>{const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([JSON.stringify(S,null,1)],{type:'application/json'}));a.download='resultats-cahier-tests-'+new Date().toISOString().slice(0,10)+'.json';a.click()};
$('#imp').onclick=()=>$('#file').click();
$('#file').onchange=e=>{const f=e.target.files[0];if(!f)return;f.text().then(t=>{try{const j=JSON.parse(t);if(!j.r)throw 0;const L={bloque:'bl','non-execute':'ne',na:'na'};for(const i in j.x||{}){const e=j.x[i];if(!(j.r[i]&&j.r[i].v)&&L[e.etat])j.r[i]={v:L[e.etat],n:e.raison||'',by:'agent'}}if(!confirm('Remplacer les résultats actuels par ceux du fichier ?'))return;S=j;S.m=S.m||{};save();location.reload()}catch(x){alert('Fichier invalide.')}})};
$('#rst').onclick=()=>{if(confirm('Effacer TOUS les résultats et notes de ce navigateur ?')){localStorage.removeItem(KEY);location.reload()}};
$('#md').onclick=()=>{let o=`# Rapport de recette — ${S.m.date||''} — version ${S.m.version||'?'} — ${S.m.tester||''}\n\n`;let any=false;
 cards.forEach(c=>{const r=get(c.dataset.id);if(r.v==='ko'||r.n){any=true;o+=`- [${r.v==='ok'?'x':r.v==='ko'?'!':' '}] **${c.dataset.id}** ${$('h4',c).textContent}${r.v==='bl'?' (Bloqué)':r.v==='ne'?' (Non exécuté)':r.v==='na'?' (N/A)':''}${r.n?' — '+r.n.replace(/\n/g,' '):''}\n`}});
 if(!any)o+='Aucun KO ni note.\n';navigator.clipboard.writeText(o).then(()=>alert('Rapport copié dans le presse-papiers.'),()=>prompt('Copier :',o))};
const links=$$('nav a');const io=new IntersectionObserver(es=>es.forEach(e=>{if(e.isIntersecting){links.forEach(a=>a.classList.toggle('cur',a.getAttribute('href')==='#'+e.target.id))}}),{rootMargin:'-80px 0px -75% 0px'});
$$('section').forEach(s=>io.observe(s));
stats();filter();
</script></body></html>'''


def main():
    title, intro, sections = parse(SRC.read_text())
    t, i, nav, body = render(title, intro, sections)
    OUT.write_text(PAGE.replace('__TITLE__', html.escape(t)).replace('__INTRO__', i).replace('__NAV__', nav).replace('__BODY__', body))
    print(f'{OUT.name} : {sum(len(s["tests"]) for s in sections)} cas, {len(sections)} sections')


if __name__ == '__main__':
    main()
