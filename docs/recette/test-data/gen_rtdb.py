#!/usr/bin/env python3
"""Génère les JSON d'import RTDB de test (un fichier par nœud) et ATTENDUS.md (stats de référence).

Déterministe (graine fixe) : relancer produit exactement les mêmes fichiers.
Usage : python3 docs/recette/test-data/gen_rtdb.py

Volume : 400 à 500 wars 12p par équipe (équipes 874, 2601, 3240) ; l'équipe 3266 (3 membres) reste
petite (cas limites). Chaque roster suit un profil de réalisme (PROFILES) ; les situations de données
dont dépend le cahier sont des wars « scénario » (SCENARIOS), tracées dans ATTENDUS.md.
"""
import json, math, random, datetime as dt, pathlib, collections
from zoneinfo import ZoneInfo

OUT = pathlib.Path(__file__).resolve().parent
R = random.Random(20261219)
RO = random.Random(20261220)  # adversaires : flux séparé pour ne pas décaler le reste du jeu
TZ = ZoneInfo('Europe/Paris')

MAPS = ['MBC','CC','WS','DKS','rDH','rSGB','rWS','rAF','rDKP','SP','rSHS','rWSh','rKTB','FO','PS','rPB','SSS','rDDJ','GBR','CCF','DD','BCi','DBB','rMMM','rCM','rTF','BC','AH','rMC','RR','rCI1','rCI2','rGV1','rGV2','rGV3','rKP1','rMC1','rMC2','rMC3','rVL1','MBC2','rSGB2','rWS2','rDH2','SSS2','rAF2','rDKP2','rKTB2']
assert len(MAPS) == 48
PTS = {1: 15, 2: 12, 3: 10, 4: 9, 5: 8, 6: 7, 7: 6, 8: 5, 9: 4, 10: 3, 11: 2, 12: 1}
LARII = 18595


def ms(y, m, d, h=0, mi=0, s=0, milli=0):
    return int(dt.datetime(y, m, d, h, mi, s, milli * 1000, tzinfo=TZ).timestamp() * 1000)


# Saisons (identiques pour toutes les équipes) : fin = fin de journée, la suivante démarre le lendemain.
SEASONS = [
    dict(number=1, start=ms(2025, 6, 1), end=ms(2025, 9, 14, 23, 59, 59, 999)),
    dict(number=2, start=ms(2025, 9, 15), end=ms(2026, 5, 10, 23, 59, 59, 999)),
    dict(number=3, start=ms(2026, 5, 11), end=ms(2026, 10, 18, 23, 59, 59, 999)),
    dict(number=4, start=ms(2026, 10, 19), end=None),
]
LAST_DAY = dt.date(2026, 12, 17)

# (id, nom, niveau, poids de sélection, goût du bagging). Poids 0 = jamais dans une war (membre sans war).
P3931 = [(71991, 'AFtt11', 0, 0, 1), (23402, 'Aiko', .35, .8, 1), (6108, 'Arthug', 0, .25, 1), (53558, 'Avend', -.1, 0, 1),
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
# Roster 3963 (Leaf Blade, équipe 2601) : 4 joueurs, aucune war (« dernier roster sans war »).
P3963 = [(12374, 'Gohna', 0, 0, 1), (43429, 'key', 0, 0, 1), (251, 'Phenix', 0, 0, 1), (374, 'Tøopa', 0, 0, 1)]
A2601 = [(72999, 'Rosety', .1, .1, 1), (76090, 'Kira', .1, .1, 1), (62790, 'iKamZ', -.2, .08, 1), (9478, 'Razmo', 0, .08, 1), (4955, 'Xiconnu/Orochi', .05, .06, 1)]
# Roster 4031 (équipe 3240, Silent Whisper) : 6 joueurs, dont Hope (16304) et mattias08 (54894), sans avatar MKCentral.
P4031 = [(20624, 'citystar', .1, 1, 1), (16304, 'Hope', .3, 2.5, 1.4), (54894, 'mattias08', -.1, 1, 1.5), (19923, 'Miku/Kirara/Jacopo', .25, 1, 1),
         (16291, 'Syan', .15, 1, 1), (4955, 'Xiconnu/Orochi', .2, 1, 1)]
A3240 = [(62790, 'iKamZ', -.2, .12, 1), (76090, 'Kira', .1, .12, 1), (9478, 'Razmo', 0, .1, 1), (33745, 'Matsiouzy / SW4G', .1, .1, 1),
         (72999, 'Rosety', .1, .08, 1), (71991, 'AFtt11', 0, .08, 1)]
# Roster 4076 (équipe 3266, Vp0) : 3 membres seulement, wars complétées par des alliés.
P4076 = [(62790, 'iKamZ', -.1, 1, 1), (76090, 'Kira', .1, 1, 1), (9478, 'Razmo', 0, 1, 1)]
A3266 = [(72999, 'Rosety', .1, 1, 1), (33745, 'Matsiouzy / SW4G', .1, 1, 1), (71991, 'AFtt11', 0, 1, 1), (54540, 'Louloutre', 0, .5, 1)]

# Adversaires récurrents : (rosterId, nom, poids). Registre mkworld actif (≥ 6 joueurs).
OPP3931 = [('4575', 'Butiteam', 5), ('4086', 'Dash Team', 4), ('3929', 'Hades', 3), ('3221', 'Dry Shell', 3), ('4919', 'Brigade Fantôme', 2), ('4108', 'Les Singes en Balade', 2), ('4584', 'Talentless', .6)]
OPP4642 = [('3731', 'Karasuno', 4), ('4072', 'Vision', 3), ('3822', 'Zenith', 3), ('3958', 'Luxray', 2), ('4094', 'Hinokami', 2)]
OPP4217 = [('3772', 'Forgotten Legends', 4), ('4152', 'TEPS', 3), ('4022', 'Inflamaska', 3), ('3788', 'Epiphany', 2), ('4365', 'Wild Horizon', 2)]
OPP4031 = [('3754', 'Sunshine Shadow', 4), ('4240', 'Réalité Protégée', 3), ('4339', 'Lycoris', 3), ('4924', 'Stellaris', 2), ('4793', 'Trial Chambers', 2)]
OPP4076 = [('4575', 'Butiteam', 2), ('4086', 'Dash Team', 1)]
# Adversaires ponctuels (rosters du registre mkworld actif, ≥ 6 joueurs), tirés au sort une fois ou deux.
POOL = [
    ('4280', '17 manieren om jezelf te verliez'), ('4472', '25 Points'), ('4640', 'a w e☆'),
    ('4867', 'Acabados team'), ('4253', 'Addams Family'), ('3723', 'Aether'),
    ('3766', 'AfterDark'), ('4330', 'Aftermath'), ('3913', 'Afterparty'),
    ('4250', 'airship gang'), ('4232', 'Alliance Rainbow'), ('3946', 'Altersheim'),
    ('4325', 'altomare'), ('4855', 'Anchors Anonymous'), ('4634', 'Anomaly'),
    ('4901', 'Arashi'), ('4091', 'Arcanum Spearhead'), ('4474', 'Astral'),
    ('4770', 'Autovía del Mediterráneo'), ('3760', 'Battle Alliance'), ('4902', 'Bing bong bots'),
    ('4406', 'Black Soldiers'), ('3730', 'Blåhaj Orchard'), ('3733', 'Bone Dry Dudes'),
    ('4597', 'brilliant'), ('4230', 'Canarinho Pistola'), ('3842', 'Cataclysm'),
    ('4062', 'Champi-Brothers'), ('4403', 'Chicos que Lloran'), ('4082', 'Chill Family'),
    ('4779', 'Clarity'), ('4926', 'Club de Pìng Pong Acuático'), ('3924', 'Cocktail Madeleine'),
    ('3978', 'Cold Palmer'), ('4270', 'Cool Kids'), ('4558', 'coughing baby'),
    ('3768', 'CrossFire'), ('4730', 'Cyneria Esport'), ('3907', 'Dark Phantom Knights'),
    ('3732', 'Dash Attack Cancel Up Smash'), ('3774', 'Dead Villagers'), ('4419', 'Dedalo'),
    ('4785', 'Deidades'), ('4257', 'Dreamy Drivers'), ('4425', 'Dál gCais Drifters'),
    ('4892', "ElJuan's Resort Island"), ('4284', 'Elysium'), ('3932', 'Endeavor'),
    ('3930', 'Epines Volantes'), ('4589', 'Equanimity'), ('4414', 'Eternity'),
    ('4404', 'Faction - 10th Anniversary'), ('3720', 'Fire Hydrant'), ('4816', 'Fr_Niti'),
    ('4750', 'Freshly Squeezed'), ('4547', 'GalaxyAir Redux'), ('4009', 'Gaming Elite Team'),
    ('4369', 'Garfield Kart'), ('4158', 'GM Clan'), ('4316', 'Grinder'),
    ('4543', 'Groptler'), ('3778', 'Grotony Duarte Leite'), ('4864', 'Grounded Gaming'),
    ('3715', 'Gungnir'), ('4336', 'Hanout'), ('4104', 'Hardcore Noobs'),
    ('4125', 'Harmony'), ('3885', 'Harvest'), ('4734', 'Helios'),
    ('3974', 'Heroes of tier F'), ('4744', 'Hi'), ('3857', 'Hidrated Vallekanos '),
    ('4545', 'High Definition'), ('4464', 'Hong Kong Taiwan'), ('4594', 'Horizon'),
    ('3860', 'Horizons'), ('4546', 'Hot-cheese'), ('4928', 'Huge'),
    ('4764', 'Hydra Void'), ('4623', 'Hyper 5'), ('4487', 'Hyper Caos'),
    ('3798', 'Identity'), ('4752', 'Ignition'), ('3726', 'Inflow'),
    ('4870', 'Jungle Jamboree'), ('4760', 'Kaisen Sakura'), ('3984', 'Kartnivoros'),
    ('4488', 'Kartvengers Team 3 Asylum'), ('4338', 'Kartvengers Team Alpha'), ('3905', 'Kira Team'),
    ('4343', 'Kira Team 2'), ('3751', 'Knights of Wheels'), ('3785', 'La Hoop'),
    ('4798', 'Leftovers'), ('3950', 'Lethal Vengeance'), ('4922', 'Lexus Ingenieros'),
    ('4442', 'Liberty'), ('4004', 'LimitBreaker'), ('4238', 'Lo brennt den Baam'),
    ('4704', 'Los Masones'), ('4154', 'Los Materos'), ('4917', 'Lunar Empire'),
    ('4282', 'madagascar'), ('3936', 'Malaka Warriors'), ('4272', 'Midnight Crew'),
    ('4805', 'Midnight Wasps'), ('4063', 'MKScholars'), ('4059', 'MKUniversity'),
    ('4068', 'Moorte De Rire'), ('4075', 'Most Wanted'), ('4536', 'ne.'),
    ('3758', 'Nefrodagetud rrucfnturl'), ('3752', 'Neko Exploration Platoon'), ('3858', 'Nerd Herd Crew'),
    ('4706', 'Nexus'), ('4036', 'NOVA'), ('4741', 'Nova Blitz'),
    ('3934', 'OnlyFriends'), ('3763', 'Paradox'), ('4221', 'Pastel Nights'),
    ('4853', 'Peak Lyfe'), ('4353', "Pepa's Racers"), ('3725', 'Pirate Hackers'),
    ('3737', 'Pixel Perfect'), ('4521', 'Plot Rewriters'), ('4105', 'Prime 6'),
    ('4055', 'Próxima A'), ('4557', 'Ptooie Paladins'), ('4321', 'Radiator Springs'),
    ('4493', 'Rasselbande'),
]
ONEOFF = {'3931': POOL[0:30], '4642': POOL[30:60], '4217': POOL[60:90], '4031': POOL[90:120]}

# Pénalités : 10 ou 15 rares, 20 presque toujours.
PEN_AMOUNTS = [20] * 18 + [10, 15]
TOURN = [None, ['ATLAS_LEAGUE', 'LOW_DIV_CUP'], ['EUROLEAGUE', 'MKC_FRONTIER'], ['ATLAS_LEAGUE']]

# Profils de réalisme par roster : wars par saison, taux de victoire visé par saison (42 à 58 %), pénalités par
# saison (0 à 5), fin de saison (résultats chronologiques des dernières wars libres : série en cours / invaincu),
# part de wars officielles, part de remplacements, nombre d'adversaires distincts (hors scénarios) et exposant
# de leur loi de fréquence (Zipf : le rang k est joué ∝ 1/(k+2)^zipf, classement sans falaise).
PROFILES = {
    '3931': dict(team='874', players=P3931, allies=A874, opps=OPP3931, counts=[100, 120, 115, 105], rates=[.46, .56, .43, .52],
                 pens=[3, 5, 2, 4], end=['DDV', 'VVD', 'DV', 'DVVV'], official=.22, rep=.10, oneoff=.10, nopp=37, zipf=1.7),
    '4642': dict(team='2601', players=P4642, allies=A2601, opps=OPP4642, counts=[52, 62, 58, 52], rates=[.50, .44, .57, .52],
                 pens=[2, 3, 1, 4], end=['VD', 'DDV', 'VV', 'DVV'], official=.20, rep=.10, oneoff=.10, nopp=22, zipf=1.8),
    '4217': dict(team='2601', players=P4217, allies=A2601, opps=OPP4217, counts=[50, 58, 57, 51], rates=[.54, .43, .50, .47],
                 pens=[1, 4, 3, 5], end=['VV', 'DD', 'VDV', 'DD'], official=.20, rep=.10, oneoff=.10, nopp=31, zipf=1.5),
    '4031': dict(team='3240', players=P4031, allies=A3240, opps=OPP4031, counts=[98, 118, 112, 102], rates=[.43, .51, .57, .48],
                 pens=[0, 3, 4, 2], end=['DV', 'VVV', 'DDV', 'VD'], official=.20, rep=.12, oneoff=.10, nopp=35, zipf=1.7),
}
# Équipe 3266 (3 membres) : résultats explicites par saison (S1 vide, S2 une seule war, S3 sans victoire).
SMALL = {'4076': dict(team='3266', players=P4076, allies=A3266, opps=OPP4076, results=['', 'V', 'DDD', 'VVDV'])}

SC = []  # catalogue des wars scénario (rempli par sc())


def sc(rid, tag, si, **kw):
    SC.append(dict(rid=rid, tag=tag, si=si, **kw))


# --- Wars scénario : chaque tag est tracé dans ATTENDUS.md (date, adversaire, résultat) ---
# Roster 3931 (équipe 874)
sc('3931', 'ADV-HISTO', 0, res='D', opp='3176')          # id d'équipe historique (multi-roster)
sc('3931', 'ADV-INCONNU', 0, res='D', opp='99999')       # adversaire irrésoluble
sc('3931', 'ADV-6V6', 0, res='V', opp='123456789')       # « 6v6 Squad »
sc('3931', 'UNE-WAR', 0, six_inc=[53558])                # Avend : seule war du joueur
sc('3931', 'NUL-A', 0, res='N')                          # nul 492 – 492
sc('3931', 'REMPL-LARII-SORT', 0, kind='larii_out')      # Larii remplacé après 4 courses
sc('3931', 'BORNE-FIN-S2', 1, res='D', time=ms(2026, 5, 10, 23, 58, 12), pens=[('host', 20)], flip=True)
sc('3931', 'MEME-JOUR-1', 1, res='V', time=ms(2026, 1, 4, 22, 30, 15))
sc('3931', 'MEME-JOUR-2', 1, res='D', time=ms(2026, 1, 4, 23, 30, 40))
sc('3931', 'REMPL-LARII-ENTRE', 1, kind='larii_in')      # Larii entre en cours de war
sc('3931', 'PEN-MIXTE', 1, res='V', pens=[('host', 10), ('opp', 15)])
sc('3931', 'PEN-DOUBLE', 1, res='D', pens=[('host', 20), ('host', 10)])
sc('3931', 'MANCHE-TOP6X2', 1, top='top2')
sc('3931', 'ECLAIRS-6', 1, shocks=6)
sc('3931', 'POS-1-2-A', 1, six_inc=[LARII], rare=2, force={LARII: 1})   # circuit rare : Larii 1er
sc('3931', 'BORNE-DEB-S3', 2, res='D', time=ms(2026, 5, 11, 0, 3, 40))
sc('3931', 'NUL-B', 2, res='N', pens=[('host', 10)], at='last')         # nul en tête de série (ignoré) après pénalité
sc('3931', 'POS-1-2-B', 2, six_inc=[LARII], rare=2, force={LARII: 2})   # circuit rare : Larii 2e
sc('3931', 'ECLAIRS-7', 2, shocks=7)
sc('3931', 'MANCHE-BOT6', 2, top='bot')
sc('3931', 'BORNE-DEB-S4', 3, time=ms(2026, 10, 19, 20, 30, 5))
sc('3931', 'REMPL-DOUBLE', 3, kind='double')
sc('3931', 'REMPL-1COURSE', 3, kind='double1')           # un remplaçant ne court qu'une course
sc('3931', 'FLIP-S4', 3, res='D', pens=[('host', 20)], flip=True)
sc('3931', 'MANCHE-TOP6', 3, top='top')
sc('3931', 'ECLAIRS-6B', 3, shocks=6)
# Roster 4642 (équipe 2601) : un nul sans pénalité ; Nvga n'a aucune war
sc('4642', 'NUL-A', 1, res='N')
sc('4642', 'FLIP-S3', 2, res='D', pens=[('host', 20)], flip=True)
sc('4642', 'REMPL-DOUBLE', 3, kind='double')
sc('4642', 'MANCHE-TOP6', 0, top='top')
sc('4642', 'MANCHE-BOT6', 1, top='bot')
# Roster 4217 (équipe 2601) : un nul après pénalité ; Yotano n'a aucune war
sc('4217', 'NUL-B', 1, res='N', pens=[('host', 10)])
sc('4217', 'FLIP-S2', 1, res='D', pens=[('host', 20)], flip=True)
sc('4217', 'REMPL-DOUBLE', 2, kind='double')
sc('4217', 'MANCHE-TOP6', 3, top='top')
# Roster 4031 (équipe 3240) : exactement 6 membres, remplacements par des alliés
sc('4031', 'NUL-A', 0, res='N')
sc('4031', 'NUL-B', 3, res='N', pens=[('host', 10)], at='last')
sc('4031', 'FLIP-S2', 1, res='D', pens=[('host', 20)], flip=True)
sc('4031', 'REMPL-DOUBLE', 2, kind='double')
sc('4031', 'MANCHE-TOP6', 1, top='top')
sc('4031', 'MANCHE-BOT6', 2, top='bot')
sc('4031', 'ECLAIRS-6', 3, shocks=6)

FAV_W = (7, 10)       # poids des circuits favoris
RARE_COUNTS = {'3931': [1, 1, 2], '4642': [1, 2, 2], '4217': [1, 1, 2], '4031': [2, 1, 1]}


def circuit_profile(rid):
    """Poids de circuits inégaux : 2 jamais joués, 3 rares (1 ou 2 parties), 8 favoris, le reste moyen ou faible."""
    perm = R.sample(range(48), 48)
    never, rare, fav, mid, low = perm[:2], perm[2:5], perm[5:13], perm[13:31], perm[31:]
    w = [0.0] * 48
    for m in fav: w[m] = R.uniform(*FAV_W)
    for m in mid: w[m] = R.uniform(1, 3)
    for m in low: w[m] = R.uniform(.15, .5)
    return dict(w=w, never=never, rare=rare)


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


def opp_plan(opps, oneoff, n, k, zipf):
    """Adversaires de n wars libres : k équipes (récurrentes puis ponctuelles), occurrences en loi de Zipf décalée (min 1)."""
    ids = [o[0] for o in opps] + [o[0] for o in oneoff[:k - len(opps)]]
    w = [(i + 3) ** -zipf for i in range(k)]  # décalage 3 : tête adoucie (Zipf-Mandelbrot)
    cnt = [max(1, int(n * x / sum(w))) for x in w]
    for i in range(n - sum(cnt)): cnt[i] += 1
    assert sum(cnt) == n and cnt == sorted(cnt, reverse=True), (n, cnt)
    plan = [o for o, c in zip(ids, cnt) for _ in range(c)]
    RO.shuffle(plan)
    return plan


def season_dates(si):
    s = dt.datetime.fromtimestamp(SEASONS[si]['start'] / 1000, TZ).date()
    e = LAST_DAY if SEASONS[si]['end'] is None else dt.datetime.fromtimestamp(SEASONS[si]['end'] / 1000, TZ).date()
    return s, (e - s).days


def day_times(si, k, taken_days):
    """k horaires distincts : 1 ou 2 wars par jour (20-21 h puis 22-23 h), hors jours déjà pris par un scénario."""
    s, span = season_dates(si)
    slots = [(d, j) for d in range(span + 1) for j in (0, 1) if (s + dt.timedelta(days=d)) not in taken_days]
    out = []
    for d, j in sorted(R.sample(slots, k)):
        day = s + dt.timedelta(days=d)
        h = R.choice([19, 20, 20, 21, 21, 21]) if j == 0 else R.choice([22, 22, 23])
        out.append(ms(day.year, day.month, day.day, h, R.choice([0, 15, 30, 45]), R.randrange(60)))
    return out


def gen_roster(rid, prof):
    """Wars d'un roster. Retourne (wars, meta) ; meta = {id de war: [tags scénario]}."""
    players, allies, opps = prof['players'], prof['allies'], prof['opps']
    pl = {p[0]: p for p in players + allies}
    pool = [p for p in players if p[3] > 0] + allies
    scs = [s for s in SC if s['rid'] == rid]
    rare_counts = RARE_COUNTS[rid]
    # offre de wars ponctuelles : adversaires tirés dans le pool du roster, un à un
    oneoff = list(ONEOFF[rid]); R.shuffle(oneoff)
    wars, meta = [], {}
    # --- 1. Squelette de chaque saison : horaires, scénarios, résultats, attributs ---
    seasons = []
    for si in range(4):
        n = prof['counts'][si]
        fixed = [s for s in scs if s['si'] == si and s.get('time')]
        taken = {dt.datetime.fromtimestamp(s['time'] / 1000, TZ).date() for s in fixed}
        times = sorted(day_times(si, n - len(fixed), taken) + [s['time'] for s in fixed])
        assert len(set(times)) == n, (rid, si)
        specs = [None] * n
        for s in fixed: specs[times.index(s['time'])] = dict(s, tags=[s['tag']])
        free_sc = [s for s in scs if s['si'] == si and not s.get('time')]
        for s in sorted(free_sc, key=lambda s: 0 if s.get('at') else 1):
            free = [i for i in range(n) if specs[i] is None]
            i = free[-1] if s.get('at') == 'last' else R.choice(free)
            specs[i] = dict(s, tags=[s['tag']])
        for i in range(n):
            if specs[i] is None: specs[i] = dict(tags=[])
        # résultats : budget de victoires puis séquence (milieu mélangé + fin de saison)
        v_tot = round(prof['rates'][si] * n)
        pre = collections.Counter(sp.get('res') for sp in specs if sp.get('res'))
        need = [i for i in range(n) if not specs[i].get('res')]
        nv, nd = v_tot - pre['V'], n - v_tot - pre['N'] - pre['D']
        end = prof['end'][si]
        assert nv + nd == len(need) and nv >= end.count('V') and nd >= end.count('D'), (rid, si, nv, nd, len(need))
        mid = ['V'] * (nv - end.count('V')) + ['D'] * (nd - end.count('D'))
        R.shuffle(mid)
        for i, r in zip(need, mid + list(end)): specs[i]['res'] = r
        # pénalités tirées au hasard (budget de la saison moins celles des scénarios)
        n_pen = sum(len(sp.get('pens', [])) for sp in specs)
        cand = [i for i in range(n) if specs[i]['res'] != 'N' and 'pens' not in specs[i] and 'six_inc' not in specs[i] and 'rare' not in specs[i]]
        for i in R.sample(cand, prof['pens'][si] - n_pen):
            specs[i]['pens'] = [('host' if R.random() < .6 else 'opp', R.choice(PEN_AMOUNTS))]
        # remplacements : simples (≈ rep % des wars) et doubles (≈ 1 war sur 45), jamais triples
        free_rep = [i for i in range(n) if 'kind' not in specs[i] and 'six_inc' not in specs[i] and 'rare' not in specs[i]]
        n_rep = sum(1 for sp in specs if sp.get('kind'))
        for i in R.sample(free_rep, max(0, round(n * prof['rep']) - n_rep)):
            specs[i]['kind'] = 'double' if R.random() < .12 else 'simple'
        # tournois
        for sp in specs:
            if TOURN[si] and R.random() < prof['official']: sp['tour'] = R.choice(TOURN[si])
        # manches parfaites / ratées (Top 6 : places 1-6, Bot 6 : places 7-12) : quelques-unes par saison
        free_top = [i for i in range(n) if 'top' not in specs[i] and specs[i]['res'] != 'N' and not specs[i].get('flip')]
        for i in R.sample(free_top, 2): specs[i]['top'] = R.choice(['top', 'top', 'bot'])
        seasons.append((times, specs))
    # circuits rares : injectés dans des wars libres (hors scénarios)
    prof_c = CIRC[rid]
    pending = []
    for ri, m in enumerate(prof_c['rare']):
        already = sum(1 for sp in (x for _, ss in seasons for x in ss) if sp.get('rare') == ri)
        pending += [m] * (rare_counts[ri] - already)
    slots = [(si, i) for si in range(4) for i in range(len(seasons[si][1]))
             if not any(k in seasons[si][1][i] for k in ('rare', 'pens', 'kind', 'flip', 'six_inc'))]
    for m, (si, i) in zip(pending, R.sample(slots, len(pending))):
        seasons[si][1][i]['inject'] = m
    # --- 2. Génération des wars ---
    plan = iter(opp_plan(opps, oneoff, sum(1 for _, ss in seasons for sp in ss if not sp.get('opp')), prof['nopp'], prof['zipf']))
    for si, (times, specs) in enumerate(seasons):
        for i, sp in enumerate(specs):
            wid = times[i]
            if sp.get('opp'): opp = sp['opp']
            else:
                opp = next(plan)
                if R.random() >= prof['oneoff']: R.random()  # "oneoff" ne sert plus qu'à consommer R (ne pas supprimer, décalerait le flux)
            war = gen_war(rid, pl, pool, allies, opp, wid, sp, si, prof_c)
            wars.append(war)
            meta[wid] = sp['tags']
    return wars, meta


def pick_six(pool, inc=(), excl=()):
    rest = [p for p in pool if p[0] not in inc and p[0] not in excl]
    return list(inc) + wsample([p[0] for p in rest], [p[3] for p in rest], 6 - len(inc))


def gen_war(rid, pl, pool, allies, opp, wid, sp, si, prof_c):
    kind = sp.get('kind')
    inc = sp.get('six_inc', ())
    if kind == 'larii_in': six = pick_six(pool, excl=(LARII,))
    elif kind == 'larii_out': six = pick_six(pool, inc=(LARII,))
    else: six = pick_six(pool, inc=inc)
    bench = [p for p in pool if p[0] not in six and p[3] > 0]
    wb = lambda cands, k: wsample([p[0] for p in cands], [p[3] for p in cands], k)
    reps = []
    if kind == 'larii_in':
        reps = [(R.randint(3, 8), R.choice(six), LARII)]
    elif kind == 'larii_out':
        reps = [(4, LARII, wb(bench, 1)[0])]
    elif kind in ('double', 'double1'):
        k1 = R.randint(3, 8)
        b = wb(bench, 2)
        reps = [(k1, R.choice(six), b[0]), (k1 + (1 if kind == 'double1' else R.randint(2, 3)), b[0], b[1])]
    elif kind == 'simple':
        use_ally = R.random() < .35
        cand = [p for p in bench if (p in allies) == use_ally] or bench
        reps = [(R.randint(3, 8), R.choice(six), wb(cand, 1)[0])]
    lineups, cur = [], list(six)
    for t in range(12):
        for (k, o, ni) in reps:
            if k == t: cur[cur.index(o)] = ni
        lineups.append(list(cur))
    # pénalités et circuits (un repick dès qu'il y a une pénalité)
    pens, ph, po = [], 0, 0
    for side, amt in sp.get('pens', []):
        pens.append({'teamId': rid if side == 'host' else opp, 'amount': amt})
        if side == 'host': ph += amt
        else: po += amt
    ws = [(m, w) for m, w in enumerate(prof_c['w']) if w > 0 and m not in prof_c['rare']]
    circuits = wsample([m for m, _ in ws], [w for _, w in ws], 12)
    if pens:
        a, b = R.sample(range(12), 2)
        circuits[b] = circuits[a]
    inj = None
    if 'inject' in sp or 'rare' in sp:
        m = sp['inject'] if 'inject' in sp else prof_c['rare'][sp['rare']]
        t = R.choice([t for t in range(12) if not pens or circuits[t] != circuits[a]])
        circuits[t] = m
        inj = t
    target = sp['res']
    edge0 = {'V': .25, 'D': -.45, 'N': -.1}[target] + R.gauss(0, .15)
    top = sp.get('top')
    forced = {}
    if top: forced = {t: top.startswith('top') and 'top' or 'bot' for t in R.sample(range(12), 2 if top == 'top2' else 1)}
    for attempt in range(400000):
        tracks_pos, host = [], 0
        for t in range(12):
            if t in forced:
                perm = R.sample(range(6), 6)
                base = 1 if forced[t] == 'top' else 7
                pos = {j: base + perm[j] for j in range(6)}
            else:
                ours = [pl[p][2] + edge0 + R.gauss(0, 1.2) for p in lineups[t]]
                allv = [(v, 'o', j) for j, v in enumerate(ours)] + [(R.gauss(0, 1.2), 'x', j) for j in range(6)]
                allv.sort(key=lambda z: -z[0])
                pos = {j: r + 1 for r, (v, kk, j) in enumerate(allv) if kk == 'o'}
                if t == inj and sp.get('force'):
                    for pid, p in sp['force'].items():
                        j = lineups[t].index(pid)
                        other = [x for x, q in pos.items() if q == p and x != j]
                        if other: pos[other[0]] = pos[j]
                        pos[j] = p
            tracks_pos.append(pos)
            host += sum(PTS[p] for p in pos.values())
        diff = 2 * host - 984 - ph + po
        ok = (diff > 0) if target == 'V' else (diff < 0) if target == 'D' else diff == 0
        if sp.get('flip'): ok = ok and 493 <= host <= 501
        if ok: break
    else:
        raise SystemExit(f'échec génération {rid} S{si+1} {sp["tags"]} ({target})')
    # éclairs : au plus 1 par course ; 0 à 5 par war, quelques wars à 6-7
    total = sp.get('shocks') or (R.choice([6, 7]) if R.random() < .03 else R.choice([0, 0, 1, 1, 2, 2, 3, 3, 4, 5]))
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
    war = {'id': wid, 'teamHost': rid, 'teamOpponent': [opp], 'tracks': tracks, 'scores': [{'teamId': rid, 'score': host}]}
    if pens: war['penalties'] = pens
    if sp.get('tour'): war['tournamentId'] = sp['tour']
    return war


def gen_small(rid, cfg):
    """Petite équipe : résultats explicites par saison, joueurs complétés par des alliés."""
    pl = {p[0]: p for p in cfg['players'] + cfg['allies']}
    pool = cfg['players'] + cfg['allies']
    wars = []
    for si, results in enumerate(cfg['results']):
        times = day_times(si, len(results), set()) if results else []
        for wid, res in zip(times, results):
            opp = wsample([o[0] for o in cfg['opps']], [o[2] for o in cfg['opps']], 1)[0]
            wars.append(gen_war(rid, pl, pool, cfg['allies'], opp, wid, dict(res=res, tags=[], six_inc=[p[0] for p in cfg['players']]), si, CIRC[rid]))
    return wars


# ----------------------------------------------------------------------------------------------
# Calcul de référence (indépendant de l'app) et rédaction de ATTENDUS.md
# ----------------------------------------------------------------------------------------------
def season_of(wid):
    for s in SEASONS:
        if s['start'] <= wid and (s['end'] is None or wid <= s['end']):
            return s['number']


def war_info(w):
    host = w['scores'][0]['score']
    ph = sum(p['amount'] for p in w.get('penalties', []) if p['teamId'] == w['teamHost'])
    po = sum(p['amount'] for p in w.get('penalties', []) if p['teamId'] != w['teamHost'])
    return host, ph, po, 2 * host - 984 - ph + po


def out_of(w):
    d = war_info(w)[3]
    return 'V' if d > 0 else 'D' if d < 0 else 'N'


def fmt(wid):
    return dt.datetime.fromtimestamp(wid / 1000, TZ).strftime('%d/%m/%Y %H:%M')


def pct(a, b):
    return f'{round(a * 100 / b, 2):g} %'.replace('.', ',') if b else '—'


def dec(x, nd=2):
    return f'{x:.{nd}f}'.replace('.', ',')


def streaks(res):
    """Records V / D, série en cours (un nul en tête est ignoré, un nul dans la série la coupe), invaincu depuis (wars)."""
    best_w = best_l = cw = cl = 0
    for r in res:
        cw = cw + 1 if r == 'V' else 0
        cl = cl + 1 if r == 'D' else 0
        best_w, best_l = max(best_w, cw), max(best_l, cl)
    cur = 0
    for r in reversed(res):
        if r == 'N':
            if cur: break
            continue
        if cur == 0: cur = 1 if r == 'V' else -1
        elif (cur > 0) == (r == 'V'): cur += 1 if cur > 0 else -1
        else: break
    unb = 0
    for r in reversed(res):
        if r == 'D': break
        unb += 1
    return best_w, best_l, cur, unb


def track_pts(t):
    return sum(PTS[p['position']] for p in t['positions'])


def team_stats(ws):
    """Stats d'équipe sur une liste de wars (ordre chronologique)."""
    res = [out_of(w) for w in ws]
    scores = [war_info(w)[0] for w in ws]
    nets = [war_info(w)[3] for w in ws]
    tr = [track_pts(t) for w in ws for t in w['tracks']]
    sh = sum(x['count'] for w in ws for t in w['tracks'] for x in t.get('shocks', []))
    n = len(ws)
    mean = sum(scores) / n
    wm = [d for d in nets if d > 0]
    lm = [-d for d in nets if d < 0]
    bw, bl, cur, unb = streaks(res)
    return dict(n=n, V=res.count('V'), N=res.count('N'), D=res.count('D'), res=res, avg=sum(scores) // n, mn=min(scores), mx=max(scores),
                std=round(math.sqrt(sum((s - mean) ** 2 for s in scores) / n)) if n >= 2 else None,
                winm=sum(wm) // len(wm) if wm else None, lossm=sum(lm) // len(lm) if lm else None,
                pen=sum(war_info(w)[1] for w in ws), shocks=sh, top6=tr.count(61), bot6=tr.count(21),
                won=sum(1 for x in tr if x > 41), tracks=len(tr), mapavg=sum(tr) // len(tr), bw=bw, bl=bl, cur=cur, unb=unb)


def groups(wars):
    return [(f'Saison {s}', [w for w in wars if season_of(w['id']) == s]) for s in (1, 2, 3, 4)] + [("Tout l'historique", wars)]


def player_stats(ws, pid):
    """Stats individuelles : wars entières (12 manches), toutes courses courues, éclairs de toutes les wars courues, contribution."""
    pp = str(pid)
    whole, part, courses, poss, pts_w, shocks_all, team_sh = [], 0, 0, [], [], 0, 0
    for w in ws:
        tr_in = [t for t in w['tracks'] if any(p['playerId'] == pp for p in t['positions'])]
        if not tr_in: continue
        part += 1
        courses += len(tr_in)
        # Position moyenne : toutes les courses disputées, wars partielles comprises.
        poss += [p['position'] for t in tr_in for p in t['positions'] if p['playerId'] == pp]
        shocks_all += sum(x['count'] for t in tr_in for x in t.get('shocks', []) if x['playerId'] == pp)
        team_sh += sum(x['count'] for t in w['tracks'] for x in t.get('shocks', []))
        if len(tr_in) == 12:
            whole.append(w)
    for w in whole:
        ps = [p['position'] for t in w['tracks'] for p in t['positions'] if p['playerId'] == pp]
        pts_w.append(sum(PTS[p] for p in ps))
    res = [out_of(w) for w in whole]
    team_pts = sum(war_info(w)[0] for w in whole)
    mean = sum(pts_w) / len(pts_w) if pts_w else 0
    return dict(whole=len(whole), part=part, courses=courses, res=res, V=res.count('V'), N=res.count('N'), D=res.count('D'),
                pos=sum(poss) / len(poss) if poss else None, ppw=sum(pts_w) // len(pts_w) if pts_w else None,
                spw=shocks_all / part if part else 0, pts=sum(pts_w), team_pts=team_pts, sh=shocks_all, team_sh=team_sh,
                std=round(math.sqrt(sum((x - mean) ** 2 for x in pts_w) / len(pts_w))) if len(pts_w) >= 2 else None,
                mn=min(pts_w) if pts_w else None, mx=max(pts_w) if pts_w else None)


def circuit_stats(ws):
    cs = collections.defaultdict(list)
    for w in ws:
        for t in w['tracks']:
            cs[int(t['index'][0])].append((track_pts(t), sum(x['count'] for x in t.get('shocks', []))))
    return cs


def player_circuit(ws, pid, m):
    pp, poss = str(pid), []
    for w in ws:
        for t in w['tracks']:
            if int(t['index'][0]) == m: poss += [p['position'] for p in t['positions'] if p['playerId'] == pp]
    return len(poss), (sum(poss) / len(poss) if poss else None)


def by_opp(ws):
    by = collections.defaultdict(list)
    for w in ws: by[w['teamOpponent'][0]].append(out_of(w))
    return sorted(by.items(), key=lambda kv: (-len(kv[1]), kv[0]))


def replaced(w):
    ids = [frozenset(p['playerId'] for p in t['positions']) for t in w['tracks']]
    return sorted(frozenset.union(*ids) - frozenset.intersection(*ids))


def courses_by_player(w):
    c = collections.Counter(p['playerId'] for t in w['tracks'] for p in t['positions'])
    return c


def war_row(n, w, names, opp_names, tag=''):
    host, ph, po, diff = war_info(w)
    sh = sum(x['count'] for t in w['tracks'] for x in t.get('shocks', []))
    rep = ', '.join(f"{names.get(int(x), x)} ({courses_by_player(w)[x]})" for x in replaced(w))
    sign = f'+{diff}' if diff > 0 else str(diff)
    o = w['teamOpponent'][0]
    return (f'| {tag}{n} | S{season_of(w["id"])} | {fmt(w["id"])} | {opp_names.get(o, o)} | {host} – {984-host} | {ph} / {po} | {sign} | {out_of(w)} | '
            f'{w.get("tournamentId","amical")} | {sh} | {rep} |')


WAR_HEAD = ['| # | Saison | Date (Paris) | Adversaire | Score brut | Pénalités (nous / eux) | Net (écart) | Résultat | Tournoi | Éclairs | Remplacements (courses courues) |',
            '|---|---|---|---|---|---|---|---|---|---|---|']


def team_block(label, rid, wars, meta, names, opp_names, refs, own):
    L = [f'## {label}\n']
    L.append('### Équipe, par saison\n')
    L.append('| Période | Wars | V-N-D | Winrate | Score moyen (brut, ent.) | Écart affiché (2 × moy. − 984) | Min – Max | Régularité (±) | Marge victoire | Marge défaite | Pénalités subies (pts) | Éclairs (total / par war) | Top 6 | Bot 6 | Manches > 41 | Score moyen de manche | Série V max | Série D max | Série en cours (+ V / − D) | Invaincu depuis (wars) |')
    L.append('|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|')
    for name, ws in groups(wars):
        if not ws: continue
        s = team_stats(ws)
        L.append(f'| {name} | {s["n"]} | {s["V"]}-{s["N"]}-{s["D"]} | {pct(s["V"], s["n"])} | {s["avg"]} | {2*s["avg"]-984:+d} | {s["mn"]} – {s["mx"]} | ± {s["std"]} | '
                 f'{"+%d" % s["winm"] if s["winm"] is not None else "—"} | {"-%d" % s["lossm"] if s["lossm"] is not None else "—"} | {s["pen"]} | '
                 f'{s["shocks"]} / {dec(s["shocks"]/s["n"])} | {s["top6"]} | {s["bot6"]} | {pct(s["won"], s["tracks"])} | {s["mapavg"]} | {s["bw"]} | {s["bl"]} | {s["cur"]:+d} | {s["unb"]} |')
    ah = team_stats(wars)
    L.append('\n### Forme récente (équipe, tout l\'historique)\n')
    L.append('| Fenêtre | V-N-D | Winrate (Δ vs historique) | Score moyen (Δ) | Manches gagnées | Éclairs / war |')
    L.append('|---|---|---|---|---|---|')
    for k in (5, 10):
        s = team_stats(wars[-k:])
        L.append(f'| {k} dernières | {s["V"]}-{s["N"]}-{s["D"]} | {pct(s["V"], s["n"])} ({(s["V"]/s["n"]-ah["V"]/ah["n"])*100:+.2f} pt) | {s["avg"]} ({s["avg"]-ah["avg"]:+d}) | {pct(s["won"], s["tracks"])} | {dec(s["shocks"]/s["n"])} |')
    # wars scénario
    L.append('\n### Wars scénario (tags : cf. « Situations de données » en tête de fichier)\n')
    L += WAR_HEAD
    idx = {w['id']: n for n, w in enumerate(wars, 1)}
    for w in wars:
        if meta[w['id']]:
            L.append(war_row(idx[w['id']], w, names, opp_names, tag=f'**{" + ".join(meta[w["id"]])}** · '))
    L.append('\n### Wars à pénalités\n')
    L += WAR_HEAD
    for w in wars:
        if w.get('penalties'): L.append(war_row(idx[w['id']], w, names, opp_names))
    L.append('\n### Nuls\n')
    L += WAR_HEAD
    for w in wars:
        if out_of(w) == 'N': L.append(war_row(idx[w['id']], w, names, opp_names))
    L.append('\n### Manches Top 6 (61 pts) et Bot 6 (21 pts)\n')
    L.append('| Type | Saison | Date (Paris) | Course n° |')
    L.append('|---|---|---|---|')
    for w in wars:
        for t, tr in enumerate(w['tracks'], 1):
            if track_pts(tr) in (61, 21):
                L.append(f'| {"Top 6" if track_pts(tr) == 61 else "Bot 6"} | S{season_of(w["id"])} | {fmt(w["id"])} | {t} |')
    L.append('\n### Wars à 6 éclairs ou plus (jamais plus d\'un éclair par course)\n')
    L += WAR_HEAD
    for w in wars:
        if sum(x['count'] for t in w['tracks'] for x in t.get('shocks', [])) >= 6: L.append(war_row(idx[w['id']], w, names, opp_names))
    L.append('\n### Amicales / officielles\n')
    L.append('| Filtre | Wars | V-N-D |')
    L.append('|---|---|---|')
    friendly = [w for w in wars if 'tournamentId' not in w]
    official = [w for w in wars if 'tournamentId' in w]
    for lab, ws in [('Amicaux', friendly), ('Officiels', official)] + [(f'Tournoi {t}', [w for w in official if w['tournamentId'] == t]) for t in sorted({w['tournamentId'] for w in official})]:
        s = team_stats(ws)
        L.append(f'| {lab} | {s["n"]} | {s["V"]}-{s["N"]}-{s["D"]} |')
    L.append('\n### Dernières wars (12, le plus ancien en premier)\n')
    L += WAR_HEAD
    for w in wars[-12:]: L.append(war_row(idx[w['id']], w, names, opp_names))
    L.append('\n### Adversaires (tout l\'historique)\n')
    L.append('| Adversaire | Wars | V-N-D | Winrate |')
    L.append('|---|---|---|---|')
    for o, r in by_opp(wars):
        L.append(f'| {opp_names.get(o, o)} (`{o}`) | {len(r)} | {r.count("V")}-{r.count("N")}-{r.count("D")} | {pct(r.count("V"), len(r))} |')
    L.append('\n### Circuits (tout l\'historique, vue équipe)\n')
    L.append('| Circuit | Index | Fois joué | Manches > 41 | Score moyen de manche (ent.) | Éclairs |')
    L.append('|---|---|---|---|---|---|')
    cs = circuit_stats(wars)
    for c, v in sorted(cs.items(), key=lambda kv: (-len(kv[1]), kv[0])):
        L.append(f'| {MAPS[c]} | {c} | {len(v)} | {pct(sum(1 for a, _ in v if a > 41), len(v))} | {sum(a for a, _ in v)//len(v)} | {sum(b for _, b in v)} |')
    L.append(f'\nCircuits jamais joués : {", ".join(MAPS[i] for i in range(48) if i not in cs) or "aucun"}. '
             f'Circuits joués 1 ou 2 fois : {", ".join(f"{MAPS[c]} ×{len(v)}" for c, v in sorted(cs.items()) if len(v) <= 2) or "aucun"}.\n')
    L.append('### Joueurs (tout l\'historique)\n')
    L.append('| Joueur | Wars jouées en entier | Wars avec ≥ 1 course | Courses | Position moyenne | Points (wars entières) | Points / war entière | Éclairs |')
    L.append('|---|---|---|---|---|---|---|---|')
    ids_all = sorted({int(p['playerId']) for w in wars for t in w['tracks'] for p in t['positions']})
    for pid in ids_all:
        s = player_stats(wars, pid)
        poss = [p['position'] for w in wars for t in w['tracks'] for p in t['positions'] if p['playerId'] == str(pid)]
        L.append(f'| {names.get(pid, pid)} (`{pid}`) | {s["whole"]} | {s["part"]} | {s["courses"]} | {sum(poss)/len(poss):.2f} | {s["pts"]} | {(s["pts"]/s["whole"] if s["whole"] else 0):.1f} | {s["sh"]} |')
    zero = [x[1] for x in own if x[0] not in ids_all]
    L.append(f'\nJoueurs sans aucune war : {", ".join(zero) or "aucun"}.\n')
    for me in refs:
        L.append(f'### Joueur de référence : {names[me]} (`{me}`), par saison\n')
        L.append('| Période | Wars entières | V-N-D (wars entières) | Winrate | Position moyenne | Points / war | Régularité (±) | Min – Max | Éclairs / war | Courses jouées | Contribution points | Contribution éclairs |')
        L.append('|---|---|---|---|---|---|---|---|---|---|---|---|')
        for name, ws in groups(wars):
            s = player_stats(ws, me)
            if not s['courses']: continue
            L.append(f'| {name} | {s["whole"]} | {s["V"]}-{s["N"]}-{s["D"]} | {pct(s["V"], s["whole"])} | {dec(s["pos"]) if s["pos"] else "—"} | {s["ppw"] if s["ppw"] is not None else "—"} | '
                     f'{"± %d" % s["std"] if s["std"] is not None else "—"} | {"%d – %d" % (s["mn"], s["mx"]) if s["mn"] is not None else "—"} | {dec(s["spw"])} | {s["courses"]} | '
                     f'{pct(s["pts"], s["team_pts"])} ({s["pts"]} / {s["team_pts"]}) | {pct(s["sh"], s["team_sh"])} ({s["sh"]} / {s["team_sh"]}) |')
        L.append(f'\nFiche des 5 circuits les plus joués par l\'équipe, vue {names[me]} (courses courues, position moyenne) :\n')
        L.append('| Circuit | Fois joué (équipe) | Courses courues par le joueur | Position moyenne du joueur |')
        L.append('|---|---|---|---|')
        for c, v in sorted(cs.items(), key=lambda kv: (-len(kv[1]), kv[0]))[:5]:
            k, p = player_circuit(wars, me, c)
            L.append(f'| {MAPS[c]} | {len(v)} | {k} | {dec(p) if p else "—"} |')
        L.append('')
    return '\n'.join(L) + '\n'


# Situations de données dont dépendent les cas du cahier -> données traçables (tag de war scénario ou propriété du jeu)
SITUATIONS = [
    ('Saison sans aucune war', 'Équipe 3266, saison 1 (aucune war)', 'CT-6.17, CT-7.23, CT-14.25, CT-19.x (saison vide + filtres)'),
    ('Saison avec une seule war', 'Équipe 3266, saison 2 (1 war)', 'CT-6.11, CT-14.24'),
    ('Moins de wars que la fenêtre (3 wars) et aucune victoire sur la période', 'Équipe 3266, saison 3 (3 défaites)', 'CT-6.10, CT-14.12'),
    ('Équipe de moins de 6 joueurs, wars complétées par des alliés', 'Équipe 3266 (roster 4076, 3 membres) ; podiums à 3 joueurs : Top seul', 'CT-8.22, CT-10.11, CT-15.19'),
    ('Équipe d\'exactement 6 membres (remplaçants = alliés)', 'Équipe 3240 (roster 4031)', 'CT-10.11, CT-25.40'),
    ('Roster mkworld sans aucune war (« dernier roster sans war »)', 'Roster 3963 (Leaf Blade, équipe 2601), 4 membres', 'CT-4.3'),
    ('Multi-roster, wars des deux rosters qui s\'additionnent', 'Équipe 2601 : rosters 4642 et 4217', 'CT-4.1, CT-4.2, CT-8.12, CT-25.35'),
    ('Joueur présent dans une seule war', 'Tag `UNE-WAR` (roster 3931, Avend 53558)', 'CT-14.x, CT-15.x (fiche joueur à une war)'),
    ('Joueurs membres sans aucune war', 'AFtt11, Louloutre, Zρh (3931) ; Nvga (4642) ; Yotano (4217)', 'CT-25.25'),
    ('Joueur remplacé après 4 courses', 'Tag `REMPL-LARII-SORT` (3931)', 'CT-25.1, CT-25.4, CT-25.26, CT-13.10'),
    ('Joueur entrant en cours de war', 'Tag `REMPL-LARII-ENTRE` (3931)', 'CT-25.27'),
    ('Double remplacement (jamais triple)', 'Tags `REMPL-DOUBLE` (3931, 4642, 4217, 4031) ; wars libres doubles', 'CT-10.12, CT-25.28'),
    ('Remplaçant ne courant qu\'une course', 'Tag `REMPL-1COURSE` (3931)', 'CT-25.28, CT-14.18'),
    ('Nul sans pénalité (492 – 492)', 'Tags `NUL-A` (3931 S1, 4642 S2, 4031 S1)', 'CT-6.19, CT-14.13, CT-25.18'),
    ('Nul après pénalité, nul en tête de série (ignoré)', 'Tags `NUL-B` (3931 S3, 4217 S2, 4031 S4) ; `at=last` : dernier de la saison', 'CT-14.13, CT-25.13, CT-25.18'),
    ('Gagnée en brut, perdue après pénalité', 'Tags `FLIP-*`, `BORNE-FIN-S2`', 'CT-25.17'),
    ('Pénalités mixtes (nous + eux) et doubles', 'Tags `PEN-MIXTE`, `PEN-DOUBLE` (3931 S2)', 'CT-10.x, CT-25.16'),
    ('Repick (même circuit deux fois dans une war pénalisée)', 'Toute war à pénalité', 'CT-25.34'),
    ('Manches Top 6 / Bot 6 (dont deux Top 6 dans une war)', 'Tags `MANCHE-*` + wars libres', 'CT-14.15, CT-25.14'),
    ('War à 6 ou 7 éclairs, un éclair maximum par course', 'Tags `ECLAIRS-*`', 'CT-25.33'),
    ('Adversaire id d\'équipe historique / irrésoluble / « 6v6 Squad »', 'Tags `ADV-HISTO`, `ADV-INCONNU`, `ADV-6V6` (3931 S1)', 'CT-13.17, CT-25.20, CT-25.21'),
    ('Bornes de saison à la minute près', 'Tags `BORNE-FIN-S2` (10/05/2026 23:58), `BORNE-DEB-S3` (11/05 00:03), `BORNE-DEB-S4` (19/10 20:30)', 'CT-24.6, CT-25.29, CT-25.31'),
    ('Deux wars le même jour, résultats opposés', 'Tags `MEME-JOUR-1` (V), `MEME-JOUR-2` (D), 04/01/2026', 'CT-14.14, CT-25.30'),
    ('Circuit jamais joué, circuits à 1 ou 2 parties, favoris très rejoués', 'Profil de circuits par roster (cf. « Circuits jamais joués / joués 1 ou 2 fois »)', 'CT-14.19, CT-14.20, CT-25.22'),
    ('Positions 1 puis 2 sur un même circuit (moyenne 1,5)', 'Tags `POS-1-2-A`, `POS-1-2-B` (Larii, circuit rare joué deux fois)', 'CT-25.3'),
    ('Égalités de classement', 'Circuits à 1 partie (Flop), adversaires ponctuels à 1 war : égalités à départager', 'CT-14.20, CT-15.x (tris)'),
    ('Série en cours victoires / défaites / avec nul en tête, invaincu', 'Fin de saison de chaque roster (cf. colonnes « Série en cours » et « Invaincu depuis »)', 'CT-6.14, CT-14.13, CT-25.13'),
    ('Wars amicales / officielles par tournoi', 'Tournois ATLAS_LEAGUE, LOW_DIV_CUP, EUROLEAGUE, MKC_FRONTIER (saisons 2 à 4)', 'CT-7.8, CT-7.9, CT-25.32'),
]


def users_json(players, extra_roles, discord):
    return {str(p[0]): {'id': str(p[0]), 'role': extra_roles.get(p[0], 0), 'discordId': discord.get(p[0], ''), 'name': p[1]} for p in players}


SMALL_IDS = set(SMALL)


def check(all_wars, meta):
    """Garde-fous : propriétés exigées par le ticket (volumes, nuls, winrate, pénalités, éclairs, remplacements, circuits)."""
    teams = {'874': ['3931'], '2601': ['4642', '4217'], '3240': ['4031']}
    for t, rids in teams.items():
        ws = sorted((w for r in rids for w in all_wars[r]), key=lambda w: w['id'])
        assert 400 <= len(ws) <= 500, (t, len(ws))
        assert sum(1 for w in ws if out_of(w) == 'N') == 2, t
    for rid, ws in all_wars.items():
        for si in range(1, 5):
            sw = [w for w in ws if season_of(w['id']) == si]
            if rid in SMALL_IDS or not sw: continue
            rate = sum(1 for w in sw if out_of(w) == 'V') / len(sw)
            assert .42 <= rate <= .58, (rid, si, rate)
            assert sum(len(w.get('penalties', [])) for w in sw) <= 5, (rid, si)
            assert all(p['amount'] in (10, 15, 20) for w in sw for p in w.get('penalties', []))
        for w in ws:
            sh = [sum(x['count'] for x in t.get('shocks', [])) for t in w['tracks']]
            assert max(sh) <= 1 and sum(sh) <= 7, (rid, w['id'])
            ids = [frozenset(p['playerId'] for p in t['positions']) for t in w['tracks']]
            assert len(frozenset.union(*ids)) - 6 <= 2, ('remplacements triples', rid, w['id'])
            if w.get('penalties'):
                idxs = [t['index'][0] for t in w['tracks']]
                assert len(set(idxs)) < 12, ('pénalité sans repick', rid, w['id'])
        if rid not in SMALL_IDS:
            cs = circuit_stats(ws)
            assert len(cs) < 48 and any(len(v) <= 2 for v in cs.values()), rid


# Fixtures : wars explicites (sans aléa) importées à la demande (`rtdb.py fixtures`) pour que les cas de lecture
# partent de l'état final sans saisie. Hors wars.json : les volumes d'ATTENDUS.md restent ceux du jeu de base.
FIX_SIX = [23402, 6108, 5052, 18595, 13963, 17470]   # Aiko, Arthug, Guyal, Larii, Marss, Vava
FIX_REPL = 23217                                       # Chris remplace Vava
POS_A, POS_B = [1, 3, 5, 8, 10, 12], [2, 4, 6, 7, 9, 11]


def fix_war(tag, wid, opp, pos, pens=(), shocks=(), repl_at=None):
    """pos : positions des 6 joueurs par course (liste de 12) ; repl_at : course où Vava cède sa place à Chris."""
    tracks = []
    for t in range(12):
        ids = [FIX_REPL if repl_at is not None and t >= repl_at and p == 17470 else p for p in FIX_SIX]
        tid = wid + 240000 * (t + 1)
        tr = {'id': tid, 'index': [str(t)], 'positions': [{'id': tid + j, 'playerId': str(ids[j]), 'position': pos[t][j]} for j in range(6)]}
        if t in shocks: tr['shocks'] = [{'playerId': str(ids[0]), 'count': 1}]
        tracks.append(tr)
    war = {'id': wid, 'teamHost': '3931', 'teamOpponent': [opp], 'tracks': tracks,
           'scores': [{'teamId': '3931', 'score': sum(PTS[p] for r in pos for p in r)}]}
    if pens: war['penalties'] = [{'teamId': '3931' if side == 'host' else opp, 'amount': a} for side, a in pens]
    return tag, war


def fixtures():
    d = lambda h: ms(2026, 12, 18, h)
    return [fix_war('CT-24.7 / CT-24.9 : 504 – 480, aucune pénalité', d(10), '4086', [POS_A] * 12),
            fix_war('CT-12.4 : nul 492 – 492', d(11), '4575', [POS_A] * 6 + [POS_B] * 6),
            fix_war('CT-24.3 : pénalité 15 de chaque camp, Vava → Chris à la course 5, 4 éclairs', d(12), '3929', [POS_A] * 12,
                    pens=[('host', 15), ('opp', 15)], shocks=(0, 1, 2, 3), repl_at=4),
            fix_war('CT-22.3 : maximum 732 – 252', d(13), '3221', [[1, 2, 3, 4, 5, 6]] * 12),
            fix_war('CT-22.3 : minimum 252 – 732', d(14), '4919', [[7, 8, 9, 10, 11, 12]] * 12)]


def main():
    global CIRC
    CIRC = {rid: circuit_profile(rid) for rid in list(PROFILES) + list(SMALL)}
    all_wars, metas = {}, {}
    for rid, prof in PROFILES.items():
        all_wars[rid], metas[rid] = gen_roster(rid, prof)
    for rid, cfg in SMALL.items():
        all_wars[rid] = gen_small(rid, cfg)
        metas[rid] = {w['id']: [] for w in all_wars[rid]}
    check(all_wars, metas)
    dump = lambda name, obj: (OUT / name).write_text(json.dumps(obj, ensure_ascii=False, separators=(',', ':')))
    order = ['3931', '4642', '4217', '4031', '4076']
    dump('wars.json', {r: {str(w['id']): w for w in all_wars[r]} for r in order})
    seasons = [{k: v for k, v in s.items() if v is not None} for s in SEASONS]
    dump('seasons.json', {'874': seasons, '2601': seasons, '3240': seasons, '3266': seasons})
    disc = {}  # discordId laissé vide : renseigné par l'app à la connexion (upsertUser)
    dump('users.json', {'874': users_json(P3931, {18595: 2, 13963: 2, 5052: 1, 26648: 1}, disc),
                        '2601': users_json(P4642 + P4217 + P3963, {28695: 2, 20230: 1, 8787: 2}, disc),
                        '3240': users_json(P4031, {16304: 2}, disc),
                        '3266': users_json(P4076, {62790: 2}, disc)})
    dump('newAllies.json', {'874': users_json(A874, {}, {}), '2601': users_json(A2601, {}, {}), '3240': users_json(A3240, {}, {}),
                            '3266': users_json(A3266, {}, {})})
    names = {p[0]: p[1] for p in P3931 + A874 + P4642 + P4217 + P3963 + A2601 + P4031 + A3240 + P4076 + A3266}
    opp_names = {o[0]: o[1] for o in OPP3931 + OPP4642 + OPP4217 + OPP4031 + OPP4076 + POOL}
    opp_names.update({'3176': 'Hades (id d\'équipe historique)', '99999': 'Équipe inconnue (id irrésoluble)', '123456789': '6v6 Squad'})
    doc = ['# Données de test RTDB : valeurs de référence\n',
           'Calculées **indépendamment de l\'app** par `gen_rtdb.py` à partir des JSON générés. Elles servent à vérifier les stats affichées. '
           'Fichier régénéré à chaque exécution : ne pas éditer à la main.\n',
           'Définitions : score brut = points de nos 6 joueurs (somme du barème 15/12/10/9/8/7/6/5/4/3/2/1) ; **net** = pénalités déduites ; écart net = `2 × brut − 984 − pénalités nous + pénalités eux` ; résultat = signe de l\'écart net ; '
           '« Score moyen » = partie entière de la moyenne (l\'app affiche une décimale au plus et calcule l\'écart sur la moyenne non tronquée) ; régularité = écart-type de population des scores bruts de war, arrondi ; marges = moyenne entière des écarts nets des victoires / des défaites ; '
           'Top 6 / Bot 6 = manche à 61 / 21 points exactement ; « manche gagnée » = score de manche > 41 ; position moyenne = moyenne réelle sur les manches courues ; une war « entière » pour un joueur = il figure dans les 12 manches ; '
           'contribution = points du joueur dans ses wars entières / points de l\'équipe dans ces mêmes wars ; éclairs : toutes les courses disputées, wars partielles comprises (éclairs / war = ses éclairs / wars avec ≥ 1 course ; part = ses éclairs / éclairs de l\'équipe sur ces wars) ; série en cours : un nul en tête est ignoré, un nul dans la série la coupe ; '
           '« invaincu depuis » = wars consécutives sans défaite jusqu\'à la plus récente. Heure en Europe/Paris.\n',
           '## Situations de données et cas du cahier\n',
           'Chaque situation exigée par un cas du cahier est portée par une war « scénario » (tag) ou une propriété du jeu, retrouvable ci-dessous (sections « Wars scénario » de chaque roster).\n',
           '| Situation de données | Donnée traçable | Cas du cahier |', '|---|---|---|'] + \
          [f'| {a} | {b} | {c} |' for a, b, c in SITUATIONS] + ['']
    doc += [team_block('Roster 3931 (équipe 874) — joueur de référence Larii 18595', '3931', all_wars['3931'], metas['3931'], names, opp_names, [18595], P3931 + A874),
            team_block('Roster 4642 (équipe 2601) — joueur de référence Sheidow 28695', '4642', all_wars['4642'], metas['4642'], names, opp_names, [28695], P4642 + A2601),
            team_block('Roster 4217 (équipe 2601) — joueur de référence Fraude 20230', '4217', all_wars['4217'], metas['4217'], names, opp_names, [20230], P4217 + A2601)]
    both = sorted(all_wars['4642'] + all_wars['4217'], key=lambda w: w['id'])
    doc.append('## Équipe 2601, multi-roster (4642 + 4217)\n')
    doc.append('| Période | Wars (4642 / 4217) | V-N-D | Winrate | Score moyen (brut, ent.) |')
    doc.append('|---|---|---|---|---|')
    for name, ws in groups(both):
        s = team_stats(ws)
        doc.append(f'| {name} | {len(ws)} ({sum(1 for w in ws if w["teamHost"]=="4642")} / {sum(1 for w in ws if w["teamHost"]=="4217")}) | {s["V"]}-{s["N"]}-{s["D"]} | {pct(s["V"], s["n"])} | {s["avg"]} |')
    doc.append('')
    doc.append(team_block('Roster 4031 (équipe 3240) — joueurs de référence Hope 16304 (sans avatar MKCentral, sans Discord) ; mattias08 54894 (sans avatar)', '4031', all_wars['4031'], metas['4031'], names, opp_names, [16304, 54894], P4031 + A3240))
    doc.append('## Roster 4076 (équipe 3266, 3 membres) — cas limites\n')
    doc.append('| Saison | Wars | V-N-D |')
    doc.append('|---|---|---|')
    for name, ws in groups(all_wars['4076']):
        s = team_stats(ws) if ws else None
        doc.append(f'| {name} | {len(ws)} | {s["V"]}-{s["N"]}-{s["D"]} |' if s else f'| {name} | 0 | — |')
    doc.append('\n### Chronologie\n')
    doc += WAR_HEAD
    for n, w in enumerate(all_wars['4076'], 1): doc.append(war_row(n, w, names, opp_names))
    fx = fixtures()
    dump('fixtures.json', {'wars/3931': {str(w['id']): w for _, w in fx}})
    s4 = [w for w in all_wars['3931'] if season_of(w['id']) == 4]
    st, sa = team_stats(s4 + [w for _, w in fx]), team_stats(all_wars['3931'] + [w for _, w in fx])
    doc.append('## Fixtures (`rtdb.py fixtures --allow-team 874`) : wars ajoutées à /wars/3931\n')
    doc += WAR_HEAD
    for (tag, w) in fx: doc.append(war_row(tag.split(' :')[0], w, names, opp_names))
    doc.append(f'\nAprès import des 5 fixtures : saison 4 = {st["n"]} wars, {st["V"]}-{st["N"]}-{st["D"]}, score moyen {st["avg"]} ; '
               f'tout l\'historique = {sa["n"]} wars, {sa["V"]}-{sa["N"]}-{sa["D"]}.\n')
    (OUT / 'ATTENDUS.md').write_text('\n'.join(doc) + '\n')
    print({r: len(w) for r, w in all_wars.items()})
    return all_wars, metas


if __name__ == '__main__':
    main()
