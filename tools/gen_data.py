"""Language files, item models, recipes, loot tables and damage types."""
import json, os
B = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources')
def w(p, o):
    p = os.path.join(B, p); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), indent=2, ensure_ascii=False)
EN = {
 'entity.zenith.vesper': 'Vesper, the Eclipse Blade', 'entity.zenith.heliarch': 'Heliarch, Seraph of the Broken Sun', 'entity.zenith.orogath': 'Orogath, Bearer of the Sky', 'entity.zenith.bolt': 'Zenith Projectile',
 'title.zenith.vesper': 'One stroke closed the sky', 'title.zenith.heliarch': 'The sun looks back', 'title.zenith.orogath': 'Climb. The five seals are on its body', 'title.zenith.felled': 'GREAT ENEMY FELLED',
 'item.zenith.vesper_sigil': 'Sigil of the Eclipse', 'item.zenith.vesper_sigil.desc': 'Use on open ground to call Vesper',
 'item.zenith.heliarch_sigil': 'Sigil of Noon', 'item.zenith.heliarch_sigil.desc': 'Use on open ground to call Heliarch',
 'item.zenith.orogath_sigil': 'Sigil of the Mountain', 'item.zenith.orogath_sigil.desc': 'Use on a wide plain to wake Orogath',
 'item.zenith.sigil.busy': 'Another great enemy is already here',
 'item.zenith.eclipse_blade': 'Crescent of Vesper', 'item.zenith.eclipse_blade.desc': 'Use: throws a crescent that cuts through everything',
 'item.zenith.helio_staff': 'Heliarch\'s Lance', 'item.zenith.helio_staff.desc': 'Use: a beam of sunlight that pierces every creature',
 'item.zenith.titan_fist': 'Titan\'s Fist', 'item.zenith.titan_fist.desc': 'Use: shockwave. Sneak + use: a giant leap',
 'itemGroup.zenith': 'Zenith', 'key.categories.zenith': 'Zenith', 'key.zenith.dodge': 'Dodge (near a boss)',
 'commands.zenith.arena': 'Arena built', 'commands.zenith.unknown': 'Unknown boss. Use vesper, heliarch or orogath', 'commands.zenith.none': 'No boss nearby can do that',
 'death.attack.zenith.eclipse': '%1$s was swallowed by the eclipse', 'death.attack.zenith.eclipse.player': '%1$s was swallowed by the eclipse of %2$s',
 'death.attack.zenith.solar': '%1$s burned at noon', 'death.attack.zenith.solar.player': '%1$s burned in the light of %2$s',
 'death.attack.zenith.titan': '%1$s was crushed by a mountain', 'death.attack.zenith.titan.player': '%1$s was crushed by %2$s',
}
PT = {
 'entity.zenith.vesper': 'Vesper, Lâmina do Eclipse', 'entity.zenith.heliarch': 'Heliarch, Serafim do Sol Partido', 'entity.zenith.orogath': 'Orogath, Portador do Céu', 'entity.zenith.bolt': 'Projétil do Zênite',
 'title.zenith.vesper': 'Um só golpe fechou o céu', 'title.zenith.heliarch': 'O sol olha de volta', 'title.zenith.orogath': 'Escale. Os cinco selos estão no corpo', 'title.zenith.felled': 'GRANDE INIMIGO ABATIDO',
 'item.zenith.vesper_sigil': 'Selo do Eclipse', 'item.zenith.vesper_sigil.desc': 'Use em campo aberto pra chamar Vesper',
 'item.zenith.heliarch_sigil': 'Selo do Meio-Dia', 'item.zenith.heliarch_sigil.desc': 'Use em campo aberto pra chamar Heliarch',
 'item.zenith.orogath_sigil': 'Selo da Montanha', 'item.zenith.orogath_sigil.desc': 'Use numa planície bem larga pra acordar Orogath',
 'item.zenith.sigil.busy': 'Já tem um grande inimigo por aqui',
 'item.zenith.eclipse_blade': 'Crescente de Vesper', 'item.zenith.eclipse_blade.desc': 'Usar: lança uma lua crescente que atravessa tudo',
 'item.zenith.helio_staff': 'Lança de Heliarch', 'item.zenith.helio_staff.desc': 'Usar: um feixe de sol que atravessa tudo',
 'item.zenith.titan_fist': 'Punho do Titã', 'item.zenith.titan_fist.desc': 'Usar: onda de choque. Agachar + usar: salto gigante',
 'itemGroup.zenith': 'Zenith', 'key.categories.zenith': 'Zenith', 'key.zenith.dodge': 'Esquiva (perto de um boss)',
 'commands.zenith.arena': 'Arena construída', 'commands.zenith.unknown': 'Boss desconhecido. Use vesper, heliarch ou orogath', 'commands.zenith.none': 'Nenhum boss por perto faz isso',
 'death.attack.zenith.eclipse': '%1$s foi engolido pelo eclipse', 'death.attack.zenith.eclipse.player': '%1$s foi engolido pelo eclipse de %2$s',
 'death.attack.zenith.solar': '%1$s queimou ao meio-dia', 'death.attack.zenith.solar.player': '%1$s queimou na luz de %2$s',
 'death.attack.zenith.titan': '%1$s foi esmagado por uma montanha', 'death.attack.zenith.titan.player': '%1$s foi esmagado por %2$s',
}
SUB = {'slash': ('Blade cuts the air', 'Lâmina corta o ar'), 'charge': ('Power gathers', 'Poder se concentra'), 'black_hole': ('Black hole roars', 'Buraco negro ruge'), 'implode': ('Implosion', 'Implosão'), 'impact': ('Heavy impact', 'Impacto pesado'), 'cut': ('Space is cut', 'O espaço é cortado'), 'moon': ('The moon falls', 'A lua cai'), 'beam': ('Beam burns', 'Feixe queima'), 'pillar': ('Pillar of light', 'Pilar de luz'), 'clang': ('Metal rings', 'Metal ressoa'), 'shatter': ('Seal shatters', 'Selo se parte'), 'rumble': ('Earth rumbles', 'A terra treme'), 'footstep': ('Colossal step', 'Passo colossal'), 'dodge': ('Dodge', 'Esquiva'), 'stagger': ('Enemy staggers', 'Inimigo cambaleia'), 'felled': ('Great enemy felled', 'Grande inimigo abatido'), 'vesper_voice': ('Vesper cries out', 'Vesper grita'), 'heliarch_voice': ('Heliarch sings', 'Heliarch canta'), 'orogath_voice': ('Orogath roars', 'Orogath ruge')}
for k, (e, p) in SUB.items(): EN['subtitles.zenith.' + k] = e; PT['subtitles.zenith.' + k] = p
assert EN.keys() == PT.keys()
w('assets/zenith/lang/en_us.json', EN); w('assets/zenith/lang/pt_br.json', PT)
for i in ('vesper_sigil', 'heliarch_sigil', 'orogath_sigil', 'eclipse_blade', 'helio_staff', 'titan_fist'):
    m = {'parent': 'minecraft:item/' + ('generated' if 'sigil' in i else 'handheld'), 'textures': {'layer0': 'zenith:item/' + i}}
    if i in ('eclipse_blade', 'helio_staff'):
        s = 1.5 if i == 'eclipse_blade' else 1.35
        m['display'] = {'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 6.5, 1.5], 'scale': [s, s, s]}, 'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 6.5, 1.5], 'scale': [s, s, s]},
                        'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 4.6, 1.13], 'scale': [.95, .95, .95]}, 'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 4.6, 1.13], 'scale': [.95, .95, .95]}}
    w(f'assets/zenith/models/item/{i}.json', m)
for n, x in (('eclipse', .1), ('solar', .1), ('titan', .1)): w(f'data/zenith/damage_type/{n}.json', {'message_id': 'zenith.' + n, 'exhaustion': x, 'scaling': 'when_caused_by_living_non_player', **({'effects': 'burning'} if n == 'solar' else {})})
def shaped(n, c, near, corner, side):
    w(f'data/zenith/recipe/{n}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CSC', 'SXS', 'CNC'], 'key': {'C': {'item': corner}, 'S': {'item': side}, 'X': {'item': c}, 'N': {'item': near}}, 'result': {'id': 'zenith:' + n, 'count': 1}})
shaped('vesper_sigil', 'minecraft:ender_eye', 'minecraft:diamond', 'minecraft:crying_obsidian', 'minecraft:amethyst_shard')
shaped('heliarch_sigil', 'minecraft:sunflower', 'minecraft:diamond', 'minecraft:gold_block', 'minecraft:blaze_rod')
shaped('orogath_sigil', 'minecraft:heart_of_the_sea', 'minecraft:diamond', 'minecraft:mossy_stone_bricks', 'minecraft:emerald')
def e(i, a, b): return {'type': 'minecraft:item', 'name': i, **({'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]} if b > 1 else {})}
for boss, item, extra in (('vesper', 'eclipse_blade', [('minecraft:amethyst_shard', 16, 32), ('minecraft:diamond', 6, 12), ('minecraft:ender_pearl', 6, 12)]), ('heliarch', 'helio_staff', [('minecraft:gold_block', 5, 10), ('minecraft:diamond', 8, 14), ('minecraft:enchanted_golden_apple', 1, 2)]), ('orogath', 'titan_fist', [('minecraft:emerald_block', 4, 8), ('minecraft:diamond_block', 2, 4), ('minecraft:netherite_scrap', 4, 8)])):
    w(f'data/zenith/loot_table/entities/{boss}.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'entries': [x]} for x in [e('zenith:' + item, 1, 1), *[e(*q) for q in extra], e('minecraft:nether_star', 1, 1)]]})
for t, v in (('is_fire', ['zenith:solar']), ('no_knockback', []), ('bypasses_cooldown', [])):
    if v: w(f'data/minecraft/tags/damage_type/{t}.json', {'values': v})
