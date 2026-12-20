#!/usr/bin/env python3
"""Génère les JSON d'import RTDB de test (un fichier par nœud) et ATTENDUS.md (stats de référence).

Déterministe (graine fixe) : relancer produit exactement les mêmes fichiers.
Usage : python3 docs/recette/test-data/gen_rtdb.py
"""
import json, math, random, datetime as dt, pathlib, collections
from zoneinfo import ZoneInfo

OUT = pathlib.Path(__file__).resolve().parent
R = random.Random(20261219)
TZ = ZoneInfo('Europe/Paris')

MAPS = ['MBC','CC','WS','DKS','rDH','rSGB','rWS','rAF','rDKP','SP','rSHS','rWSh','rKTB','FO','PS','rPB','SSS','rDDJ','GBR','CCF','DD','BCi','DBB','rMMM','rCM','rTF','BC','AH','rMC','RR','rCI1','rCI2','rGV1','rGV2','rGV3','rKP1','rMC1','rMC2','rMC3','rVL1','MBC2','rSGB2','rWS2','rDH2','SSS2','rAF2','rDKP2','rKTB2']
assert len(MAPS) == 48
PTS = {1: 15, 2: 12, 3: 10, 4: 9, 5: 8, 6: 7, 7: 6, 8: 5, 9: 4, 10: 3, 11: 2, 12: 1}


def ms(y, m, d, h=0, mi=0, s=0, milli=0):
    return int(dt.datetime(y, m, d, h, mi, s, milli * 1000, tzinfo=TZ).timestamp() * 1000)


# Saisons (identiques pour l'équipe 874 et l'équipe 2601) : fin = fin de journée, la suivante démarre le lendemain.
SEASONS = [
    dict(number=1, start=ms(2025, 6, 1), end=ms(2025, 9, 14, 23, 59, 59, 999)),
    dict(number=2, start=ms(2025, 9, 15), end=ms(2026, 5, 10, 23, 59, 59, 999)),
    dict(number=3, start=ms(2026, 5, 11), end=ms(2026, 10, 18, 23, 59, 59, 999)),
    dict(number=4, start=ms(2026, 10, 19), end=None),
]
LAST_DAY = dt.date(2026, 12, 17)

# (id, nom, niveau, poids de sélection, goût du bagging)
P3931 = [(71991, 'AFtt11', 0, 0, 1), (23402, 'Aiko', .35, .8, 1), (6108, 'Arthug', 0, .25, 1), (53558, 'Avend', -.1, .2, 1),
         (23217, 'Chris / Xooo', .1, .3, 1), (5052, 'Guyal', .5, .85, 1), (18595, 'Larii', .3, 2.5, 1.6), (6101, 'Leviossah', -.2, .15, 1),
         (54540, 'Louloutre', 0, 0, 1), (13963, 'Marss', .45, .7, .6), (26648, 'Nosta', .2, .6, 2), (5540, 'nsdive', -.3, .1, 1),
         (7617, 'Royal45', .05, .35, 1), (14533, 'Spara', .25, .55, 1.2), (61506, 'Symen', -.1, .2, 1), (17470, 'Vava / Ahri / Spirit', .4, .7, 1),
         (55508, 'Zρh', 0, 0, 1)]
A874 = [(20624, 'citystar', .1, .12, 1), (16304, 'Hope', .2, .1, 1), (54894, 'mattias08', -.1, .08, 1), (19923, 'Miku/Kirara/Jacopo', .0, .1, 1),
        (16291, 'Syan', .15, .1, 1), (4955, 'Xiconnu/Orochi', .05, .06, 1), (62790, 'iKamZ', -.2, .05, 1), (76090, 'Kira', .1, .05, 1),
        (9478, 'Razmo', 0, .05, 1), (33745, 'Matsiouzy / SW4G', .1, .05, 1)]
P4642 = [(28695, 'Sheidow / Useless', .35, 2.5, 1.4), (36237, 'Aqua / Hiroto Kiyama', .4, .8, 1), (28234, 'Daisam/Pawmot', .3, .8, 1), (22520, 'anto', .1, .6, 1),
         (83102, 'dipshaaLex', -.1, .4, 1), (17774, 'Fireball', .2, .6, 1.5), (68381, 'georgio / gio', 0, .3, 1), (45, 'Joubak', .15, .5, 1),
         (27712, 'Maze/SadHam/Zagreus', -.2, .2, 1), (56124, 'MeøwZz/Zenøn/Beerus', .1, .25, 1), (68897, 'Nvga', 0, 0, 1), (4429, 'Rune/ovant', 0, .15, 1)]
P4217 = [(20230, 'Fraude', .3, 2.5, 1.4), (67946, 'Aruo / Limule Tempest', .4, .8, 1), (23081, 'Azrok', .2, .6, 1), (8787, 'Kuru / Yuta Okkotsu', .35, .75, .7),
         (71, 'Luis/Origin', 0, .4, 1), (42592, 'Nissou', -.1, .3, 1), (35438, 'norsk', .1, .5, 1.5), (9708, 'Piero', .25, .6, 1),
         (9944, 'RhayKou', 0, .3, 1), (9643, 'wox', -.2, .2, 1), (42065, 'Yotano / Grotono', .05, 0, 1)]
A2601 = [(72999, 'Rosety', .1, .1, 1), (76090, 'Kira', .1, .1, 1), (62790, 'iKamZ', -.2, .08, 1), (9478, 'Razmo', 0, .08, 1), (4955, 'Xiconnu/Orochi', .05, .06, 1)]

# Roster 4031 (équipe 3240, Silent Whisper) : 6 joueurs, dont Hope (16304) et mattias08 (54894), sans avatar MKCentral.
P4031 = [(20624, 'citystar', .1, 1, 1), (16304, 'Hope', .3, 2.5, 1.4), (54894, 'mattias08', -.1, 1, 1.5), (19923, 'Miku/Kirara/Jacopo', .25, 1, 1),
         (16291, 'Syan', .15, 1, 1), (4955, 'Xiconnu/Orochi', .2, 1, 1)]
A3240 = [(62790, 'iKamZ', -.2, .12, 1), (76090, 'Kira', .1, .12, 1), (9478, 'Razmo', 0, .1, 1), (33745, 'Matsiouzy / SW4G', .1, .1, 1),
         (72999, 'Rosety', .1, .08, 1), (71991, 'AFtt11', 0, .08, 1)]

# Adversaires récurrents : (rosterId, nom, poids). Choisis dans le registre mkworld actif (≥ 6 joueurs).
OPP3931 = [('4575', 'Butiteam', 5), ('4086', 'Dash Team', 4), ('3929', 'Hades', 3), ('3221', 'Dry Shell', 3), ('4919', 'Brigade Fantôme', 2), ('4108', 'Les Singes en Balade', 2), ('4584', 'Talentless', .6)]
OPP4642 = [('3731', 'Karasuno', 4), ('4072', 'Vision', 3), ('3822', 'Zenith', 3), ('3958', 'Luxray', 2), ('4094', 'Hinokami', 2)]
OPP4217 = [('3772', 'Forgotten Legends', 4), ('4152', 'TEPS', 3), ('4022', 'Inflamaska', 3), ('3788', 'Epiphany', 2), ('4365', 'Wild Horizon', 2)]

OPP4031 = [('3754', 'Sunshine Shadow', 4), ('4240', 'Réalité Protégée', 3), ('4339', 'Lycoris', 3), ('4924', 'Stellaris', 2), ('4793', 'Trial Chambers', 2)]

# Séquences de résultats (ordre chronologique) : V / N / D par saison.
SEQ = {
    '3931': ['DDVDNVDV', 'VVDVVVVDNDVDDVVNVDVD', 'DDVDVNDDVVDVDV', 'DVVNDVVDVV'],
    '4642': ['VDVVDN', 'DDVVDVNVDVVD', 'VVDVDDVNVV', 'DVDDVDNV'],
    '4217': ['DDVDDN', 'VNVVDVVDVV', 'DVDDVDVDN', 'VVVVDVV'],
    '4031': ['DVDDVN', 'VVDVDNVDVV', 'DVDDVVND', 'VDVVND'],
}
for k, v in SEQ.items():
    assert len(v) == 4

TOURN = [None, ['ATLAS_LEAGUE', 'LOW_DIV_CUP'], ['EUROLEAGUE', 'MKC_FRONTIER'], ['ATLAS_LEAGUE']]
FAVS = {0, 1, 2, 3, 5, 8, 13, 16, 19, 30, 41}
MAP_W = [3 if i in FAVS else (0.12 if i >= 44 else 1) for i in range(48)]


def wsample(items, weights, k):
    items, weights, out = list(items), list(weights), []
    for _ in range(k):
        tot = sum(weights)
        r = R.random() * tot
        acc = 0
        for i, w in enumerate(weights):
            acc += w
            if r <= acc:
                out.append(items.pop(i)); weights.pop(i); break
    return out


def day_times(season_idx, n, special):
    s = dt.datetime.fromtimestamp(SEASONS[season_idx]['start'] / 1000, TZ).date()
    e = LAST_DAY if SEASONS[season_idx]['end'] is None else dt.datetime.fromtimestamp(SEASONS[season_idx]['end'] / 1000, TZ).date()
    span = (e - s).days
    days = sorted(R.sample(range(span + 1), n))
    out = []
    for d in days:
        day = s + dt.timedelta(days=d)
        h, m = R.choice([20, 21, 22]), R.choice([0, 15, 30, 45])
        out.append(ms(day.year, day.month, day.day, h, m, R.randrange(60)))
    if special == 'edge':  # cas limites autour des bornes de saison (roster 3931)
        if season_idx == 1:
            out[-1] = ms(2026, 5, 10, 23, 58, 12)
        if season_idx == 2:
            out[0] = ms(2026, 5, 11, 0, 3, 40)
        if season_idx == 3:
            out[0] = ms(2026, 10, 19, 20, 30, 5)
    if season_idx == 1 and len(out) > 5:  # deux wars le même jour
        out[5] = out[4] + 3600 * 1000 + 1500
    return sorted(set(out))


def gen_roster(roster, players, allies, opps, seq, counts_special, special=None, legacy=False):
    pl = {p[0]: p for p in players + allies}
    regular = [p for p in players if p[3] > 0]
    pool = regular + allies
    wars = []
    big = set(R.sample(range(sum(len(x) for x in seq)), 3))  # 3 wars à 6-7 éclairs, les autres 0 à 5
    ntot = sum(len(x) for x in seq)
    # manches parfaites (Top 6 : places 1-6) et ratées (Bot 6 : places 7-12), dont une war à deux Top 6
    forced = {}
    for gi_, kind_ in zip(R.sample(range(ntot), 7), ['top', 'top', 'top', 'top2', 'bot', 'bot', 'bot']):
        forced[gi_] = (kind_, R.sample(range(12), 2 if kind_ == 'top2' else 1))
    for si in range(4):
        res = seq[si]
        n = len(res)
        times = day_times(si, n, special)
        assert len(times) == n, (roster, si)
        # opposants
        opp_ids = wsample([o[0] for o in opps], [o[2] for o in opps], 0) or []
        opp_seq = []
        for _ in range(n):
            opp_seq.append(wsample([o[0] for o in opps], [o[2] for o in opps], 1)[0])
        # pénalités : 4 ou 5 wars non nulles (sauf le nul flaggé)
        non_n = [i for i in range(n) if res[i] != 'N']
        nul_pen = bool(special) and si == 1 and 'N' in res  # le nul pénalisé compte dans les 4-5 wars à pénalités
        pen_idx = R.sample(non_n, min(len(non_n), R.choice([4, 5]) - (1 if nul_pen else 0)))
        pen = {}
        for j, i in enumerate(pen_idx):
            side = 'host' if R.random() < .6 else 'opp'
            pen[i] = [(side, R.choice([10, 15, 20]))]
        if len(pen_idx) >= 3:
            pen[pen_idx[1]] = [('host', 10), ('opp', 15)]
            pen[pen_idx[2]] = [('host', 20), ('host', 10)]
        flip = None
        if si in (1, 3 if special else 1):  # un cas « gagné en brut, perdu net » par saison choisie
            cands = [i for i in pen_idx if res[i] == 'D']
            if cands:
                flip = cands[0]
                pen[flip] = [('host', 20)]
        if nul_pen:  # nul avec pénalité (parité : 10 pour nous)
            ni = res.index('N'); pen[ni] = [('host', 10)]
        # remplacements : 4 ou 5 wars
        rep_idx = R.sample(range(n), min(n, R.choice([4, 5])))
        reps_kind = {}
        for j, i in enumerate(sorted(rep_idx)):
            reps_kind[i] = 'normal'
        ordered = sorted(rep_idx)
        if special:
            if si == 1: reps_kind[ordered[0]] = 'larii_in'
            if si == 2: reps_kind[ordered[0]] = 'larii_out'
            if si == 3: reps_kind[ordered[0]] = 'double'
        # tournois
        tour = {}
        if TOURN[si]:
            for i in R.sample(range(n), max(2, n // 4)):
                tour[i] = R.choice(TOURN[si])
        for i in range(n):
            wid = times[i]
            opp = opp_seq[i]
            if special and si == 0 and i == 1: opp = '3176'   # id d'équipe historique (multi-roster) au lieu d'un rosterId
            if special and si == 0 and i == 3: opp = '99999'  # adversaire irrésoluble
            if special and si == 0 and i == 5: opp = '123456789'  # « 6v6 Squad »
            # composition
            kind = reps_kind.get(i)
            if kind == 'larii_in':
                six = wsample([p[0] for p in pool if p[0] != 18595], [p[3] for p in pool if p[0] != 18595], 6)
            elif kind == 'larii_out':
                six = [18595] + wsample([p[0] for p in pool if p[0] != 18595], [p[3] for p in pool if p[0] != 18595], 5)
            else:
                six = wsample([p[0] for p in pool], [p[3] for p in pool], 6)
            bench = [p for p in pool if p[0] not in six]
            reps = []
            if kind:
                k1 = R.randint(3, 8)
                if kind == 'larii_in':
                    reps = [(k1, R.choice(six), 18595)]
                elif kind == 'larii_out':
                    reps = [(k1, 18595, wsample([p[0] for p in bench], [max(p[3], .05) for p in bench], 1)[0])]
                elif kind == 'double':
                    b = wsample([p[0] for p in bench], [max(p[3], .05) for p in bench], 2)
                    out1 = R.choice(six)
                    reps = [(k1, out1, b[0]), (min(11, k1 + R.randint(2, 3)), b[0], b[1])]
                else:
                    use_ally = R.random() < .35
                    cand = [p for p in bench if (p in allies) == use_ally] or bench
                    reps = [(k1, R.choice(six), wsample([p[0] for p in cand], [max(p[3], .05) for p in cand], 1)[0])]
            lineups, cur = [], list(six)
            for t in range(12):
                for (k, o, ni) in reps:
                    if k == t: cur[cur.index(o)] = ni
                lineups.append(list(cur))
            # pénalités
            pens = []
            ph = po = 0
            for side, amt in pen.get(i, []):
                pens.append({'teamId': roster if side == 'host' else opp, 'amount': amt})
                if side == 'host': ph += amt
                else: po += amt
            target = res[i]
            edge0 = {'V': .25, 'D': -.45, 'N': -.1}[target] + R.gauss(0, .15)
            circuits = wsample(range(48), MAP_W, 12)
            if special and si == 3 and i == 4:
                circuits[7] = circuits[2]  # même circuit deux fois dans la war
            for attempt in range(400000):
                tracks_pos = []
                host = 0
                fk = forced.get(len(wars))
                for t in range(12):
                    if fk and t in fk[1]:
                        perm = R.sample(range(6), 6)
                        base = 1 if fk[0].startswith('top') else 7
                        pos = {j: base + perm[j] for j in range(6)}
                        tracks_pos.append(pos)
                        host += sum(PTS[p] for p in pos.values())
                        continue
                    ours = [pl[p][2] + edge0 + R.gauss(0, 1.2) for p in lineups[t]]
                    others = [R.gauss(0, 1.2) for _ in range(6)]
                    allv = [(v, 'o', j) for j, v in enumerate(ours)] + [(v, 'x', j) for j, v in enumerate(others)]
                    allv.sort(key=lambda z: -z[0])
                    pos = {}
                    for r, (v, kk, j) in enumerate(allv):
                        if kk == 'o': pos[j] = r + 1
                    tracks_pos.append(pos)
                    host += sum(PTS[p] for p in pos.values())
                diff = 2 * host - 984 - ph + po
                ok = (diff > 0) if target == 'V' else (diff < 0) if target == 'D' else diff == 0
                if flip == i: ok = ok and 493 <= host <= 501
                if ok: break
            else:
                raise SystemExit(f'échec génération {roster} S{si+1} war {i} ({target})')
            # shocks : max 1 par course, total 0..5 pour la plupart, quelques wars à 6-7
            total = R.choice([6, 7]) if len(wars) in big else R.choice([0, 0, 1, 1, 2, 2, 3, 3, 4, 5])
            shock_tracks = set(R.sample(range(12), total))
            tracks = []
            for t in range(12):
                tid = wid + 240000 * (t + 1)
                posl = [{'id': tid + j, 'playerId': str(lineups[t][j]), 'position': tracks_pos[t][j]} for j in range(6)]
                tr = {'id': tid, 'index': [str(circuits[t])], 'positions': posl}
                if t in shock_tracks:
                    wts = [pl[lineups[t][j]][4] * (2 if tracks_pos[t][j] >= 7 else 1) for j in range(6)]
                    who = wsample(range(6), wts, 1)[0]
                    tr['shocks'] = [{'playerId': str(lineups[t][who]), 'count': 1}]
                tracks.append(tr)
            war = {'id': wid, 'teamHost': roster, 'teamOpponent': [opp], 'tracks': tracks, 'scores': [{'teamId': roster, 'score': host}]}
            if pens: war['penalties'] = pens
            if i in tour: war['tournamentId'] = tour[i]
            wars.append(war)
    return wars


def season_of(wid):
    for s in SEASONS:
        if s['start'] <= wid and (s['end'] is None or wid <= s['end']):
            return s['number']


def war_info(w):
    host = w['scores'][0]['score']
    ph = sum(p['amount'] for p in w.get('penalties', []) if p['teamId'] == w['teamHost'])
    po = sum(p['amount'] for p in w.get('penalties', []) if p['teamId'] != w['teamHost'])
    diff = 2 * host - 984 - ph + po
    return host, ph, po, diff


def out_of(w):
    d = war_info(w)[3]
    return 'V' if d > 0 else 'D' if d < 0 else 'N'


def pct(a, b):
    return f'{round(a * 100 / b, 2):g} %'.replace('.', ',') if b else '—'


def streaks(res):
    best_w = best_l = cw = cl = 0
    for r in res:
        cw = cw + 1 if r == 'V' else 0
        cl = cl + 1 if r == 'D' else 0
        best_w, best_l = max(best_w, cw), max(best_l, cl)
    cur = 0
    kind = ''
    for r in reversed(res):
        if r == 'N': break
        if not kind: kind = r
        if r == kind: cur += 1
        else: break
    unb = 0
    for r in reversed(res):
        if r == 'D': break
        unb += 1
    return best_w, best_l, (f'{cur} {"victoire(s)" if kind == "V" else "défaite(s)"}' if cur else '0'), unb


def team_block(label, wars, names, opp_names, me, own):
    L = [f'## {label}\n']
    groups = [('Saison 1', 1), ('Saison 2', 2), ('Saison 3', 3), ('Saison 4', 4), ('Tout l\'historique', None)]
    L.append('### Équipe, par saison\n')
    L.append('| Période | Wars | V-N-D | Winrate | Score moyen (brut, ent.) | Min – Max | Pénalités subies | Éclairs (total / par war) | Top 6 | Bot 6 | Manches > 41 | Série V max | Série D max | Série en cours | Invaincu depuis (wars) |')
    L.append('|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|')
    for name, s in groups:
        ws = [w for w in wars if s is None or season_of(w['id']) == s]
        if not ws: continue
        res = [out_of(w) for w in ws]
        scores = [war_info(w)[0] for w in ws]
        tr = [sum(PTS[p['position']] for p in t['positions']) for w in ws for t in w['tracks']]
        sh = sum(x['count'] for w in ws for t in w['tracks'] for x in t.get('shocks', []))
        pen = sum(war_info(w)[1] for w in ws)
        bw, bl, cur, unb = streaks(res)
        L.append(f'| {name} | {len(ws)} | {res.count("V")}-{res.count("N")}-{res.count("D")} | {pct(res.count("V"), len(ws))} | {sum(scores)//len(scores)} | {min(scores)} – {max(scores)} | {pen} | {sh} / {sh/len(ws):.2f} | {tr.count(61)} | {tr.count(21)} | {pct(sum(1 for x in tr if x > 41), len(tr))} | {bw} | {bl} | {cur} | {unb} |')
    L.append('\n### Chronologie des wars (le plus ancien en premier)\n')
    L.append('| # | Saison | Date (Paris) | Adversaire | Score brut | Pénalités (nous / eux) | Net (écart) | Résultat | Tournoi | Éclairs | Remplacement |')
    L.append('|---|---|---|---|---|---|---|---|---|---|---|')
    for n, w in enumerate(wars, 1):
        host, ph, po, diff = war_info(w)
        d = dt.datetime.fromtimestamp(w['id'] / 1000, TZ).strftime('%d/%m/%Y %H:%M')
        ids = [frozenset(p['playerId'] for p in t['positions']) for t in w['tracks']]
        whole = frozenset.intersection(*ids)
        extra = sorted(frozenset.union(*ids) - whole)
        sh = sum(x['count'] for t in w['tracks'] for x in t.get('shocks', []))
        rep = ', '.join(names.get(int(x), x) for x in extra) if extra else ''
        sign = f'+{diff}' if diff > 0 else str(diff)
        L.append(f'| {n} | S{season_of(w["id"])} | {d} | {opp_names.get(w["teamOpponent"][0], w["teamOpponent"][0])} | {host} – {984-host} | {ph} / {po} | {sign} | {out_of(w)} | {w.get("tournamentId","amical")} | {sh} | {rep} |')
    L.append('\n### Adversaires (tout l\'historique)\n')
    L.append('| Adversaire | Wars | V-N-D | Winrate |')
    L.append('|---|---|---|---|')
    by = collections.defaultdict(list)
    for w in wars: by[w['teamOpponent'][0]].append(out_of(w))
    for o, r in sorted(by.items(), key=lambda kv: -len(kv[1])):
        L.append(f'| {opp_names.get(o, o)} (`{o}`) | {len(r)} | {r.count("V")}-{r.count("N")}-{r.count("D")} | {pct(r.count("V"), len(r))} |')
    L.append('\n### Circuits (tout l\'historique, vue équipe)\n')
    L.append('| Circuit | Index | Fois joué | Manches > 41 | Score moyen de manche (ent.) | Éclairs |')
    L.append('|---|---|---|---|---|---|')
    cs = collections.defaultdict(list)
    for w in wars:
        for t in w['tracks']:
            cs[int(t['index'][0])].append((sum(PTS[p['position']] for p in t['positions']), sum(x['count'] for x in t.get('shocks', []))))
    for c, v in sorted(cs.items(), key=lambda kv: -len(kv[1])):
        L.append(f'| {MAPS[c]} | {c} | {len(v)} | {pct(sum(1 for a, _ in v if a > 41), len(v))} | {sum(a for a, _ in v)//len(v)} | {sum(b for _, b in v)} |')
    L.append(f'\nCircuits jamais joués : {", ".join(MAPS[i] for i in range(48) if i not in cs) or "aucun"}.\n')
    L.append('### Joueurs (tout l\'historique)\n')
    L.append('| Joueur | Wars jouées en entier | Wars avec ≥ 1 course | Courses | Position moyenne | Points (wars entières) | Points / war entière | Éclairs |')
    L.append('|---|---|---|---|---|---|---|---|')
    ids_all = sorted({int(p['playerId']) for w in wars for t in w['tracks'] for p in t['positions']})
    for pid in ids_all:
        pp = str(pid)
        whole = part = ncourses = pts_whole = shocks = 0
        poss = []
        for w in wars:
            tr_in = [t for t in w['tracks'] if any(p['playerId'] == pp for p in t['positions'])]
            if not tr_in: continue
            part += 1
            if len(tr_in) == 12:
                whole += 1
                pts_whole += sum(PTS[p['position']] for t in tr_in for p in t['positions'] if p['playerId'] == pp)
            for t in tr_in:
                ncourses += 1
                poss += [p['position'] for p in t['positions'] if p['playerId'] == pp]
                shocks += sum(x['count'] for x in t.get('shocks', []) if x['playerId'] == pp)
        L.append(f'| {names.get(pid, pid)} (`{pid}`) | {whole} | {part} | {ncourses} | {sum(poss)/len(poss):.2f} | {pts_whole} | {(pts_whole/whole if whole else 0):.1f} | {shocks} |')
    zero = [x[1] for x in own if x[0] not in ids_all]
    L.append(f'\nJoueurs sans aucune war : {", ".join(zero) or "aucun"}.\n')
    # fiche détaillée du joueur de référence
    pp = str(me)
    L.append(f'### Joueur de référence : {names[me]} (`{me}`), par saison\n')
    L.append('| Période | Wars entières | V-N-D (wars entières) | Winrate | Position moyenne (wars entières) | Points / war | Éclairs / war | Courses jouées |')
    L.append('|---|---|---|---|---|---|---|---|')
    for name, s in groups:
        ws = [w for w in wars if (s is None or season_of(w['id']) == s)]
        whole = [w for w in ws if all(any(p['playerId'] == pp for p in t['positions']) for t in w['tracks'])]
        trs = [t for w in ws for t in w['tracks'] if any(p['playerId'] == pp for p in t['positions'])]
        if not trs: continue
        res = [out_of(w) for w in whole]
        poss = [p['position'] for w in whole for t in w['tracks'] for p in t['positions'] if p['playerId'] == pp]
        pts = [sum(PTS[p['position']] for t in w['tracks'] for p in t['positions'] if p['playerId'] == pp) for w in whole]
        sh = sum(x['count'] for w in whole for t in w['tracks'] for x in t.get('shocks', []) if x['playerId'] == pp)
        L.append(f'| {name} | {len(whole)} | {res.count("V")}-{res.count("N")}-{res.count("D")} | {pct(res.count("V"), len(whole))} | {sum(poss)/len(poss):.2f} | {(sum(pts)//len(pts)) if pts else "—"} | {(sh/len(whole)) if whole else 0:.2f} | {len(trs)} |')
    return '\n'.join(L) + '\n'


def users_json(players, extra_roles, discord):
    return {str(p[0]): {'id': str(p[0]), 'role': extra_roles.get(p[0], 0), 'discordId': discord.get(p[0], ''), 'name': p[1]} for p in players}


def main():
    w3931 = gen_roster('3931', P3931, A874, OPP3931, SEQ['3931'], None, special='edge')
    w4642 = gen_roster('4642', P4642, A2601, OPP4642, SEQ['4642'], None)
    w4217 = gen_roster('4217', P4217, A2601, OPP4217, SEQ['4217'], None)
    w4031 = gen_roster('4031', P4031, A3240, OPP4031, SEQ['4031'], None)
    dump = lambda name, obj: (OUT / name).write_text(json.dumps(obj, ensure_ascii=False, separators=(',', ':')))
    dump('wars.json', {r: {str(w['id']): w for w in ws} for r, ws in (('3931', w3931), ('4642', w4642), ('4217', w4217), ('4031', w4031))})
    seasons = [{k: v for k, v in s.items() if v is not None} for s in SEASONS]
    dump('seasons.json', {'874': seasons, '2601': seasons, '3240': seasons})
    disc = {}  # discordId laissé vide : renseigné par l'app à la connexion (upsertUser)
    dump('users.json', {'874': users_json(P3931, {18595: 2, 13963: 2, 5052: 1, 26648: 1}, disc),
                        '2601': users_json(P4642 + P4217 + [(12374, 'Gohna', 0, 0, 1), (43429, 'key', 0, 0, 1), (251, 'Phenix', 0, 0, 1), (374, 'Tøopa', 0, 0, 1)],
                                           {28695: 2, 20230: 1, 8787: 2}, disc),
                        '3240': users_json(P4031, {16304: 2}, disc)})
    dump('newAllies.json', {'874': users_json(A874, {}, {}), '2601': users_json(A2601, {}, {}), '3240': users_json(A3240, {}, {})})
    names = {p[0]: p[1] for p in P3931 + A874 + P4642 + P4217 + A2601 + P4031 + A3240}
    opp_names = {o[0]: o[1] for o in OPP3931 + OPP4642 + OPP4217 + OPP4031}
    opp_names.update({'3176': 'Hades (id d\'équipe historique)', '99999': 'Équipe inconnue (id irrésoluble)', '123456789': '6v6 Squad'})
    doc = ['# Données de test RTDB : valeurs de référence\n',
           'Calculées **indépendamment de l\'app** par `gen_rtdb.py` à partir des JSON générés. Elles servent à vérifier les stats affichées.\n',
           'Définitions : score brut = points de nos 6 joueurs (somme du barème 15/12/10/9/8/7/6/5/4/3/2/1) ; **net** = pénalités déduites ; écart net = `2 × brut − 984 − pénalités nous + pénalités eux` ; résultat = signe de l\'écart net ; « Score moyen » = moyenne entière (division entière, comme l\'app) ; Top 6 / Bot 6 = manche à 61 / 21 points exactement ; « manche gagnée » = score de manche > 41 ; position moyenne = moyenne réelle sur les manches courues ; une war « entière » pour un joueur = il figure dans les 12 manches. Heure en Europe/Paris.\n',
           team_block('Roster 3931 (équipe 874) — joueur de référence Larii 18595', w3931, names, opp_names, 18595, P3931 + A874),
           team_block('Roster 4642 (équipe 2601) — joueur de référence Sheidow 28695', w4642, names, opp_names, 28695, P4642 + A2601),
           team_block('Roster 4217 (équipe 2601) — joueur de référence Fraude 20230', w4217, names, opp_names, 20230, P4217 + A2601),
           team_block('Roster 4031 (équipe 3240) — joueurs de référence Hope 16304 (sans avatar MKCentral, sans Discord) ; mattias08 54894 (sans avatar)', w4031, names, opp_names, 16304, P4031 + A3240)]
    (OUT / 'ATTENDUS.md').write_text('\n'.join(doc))
    print({r: len(w) for r, w in (('3931', w3931), ('4642', w4642), ('4217', w4217), ('4031', w4031))})


if __name__ == '__main__':
    main()
