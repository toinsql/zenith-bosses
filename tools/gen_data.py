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

B10 = ['vesper', 'heliarch', 'orogath', 'maravel', 'ignaroth', 'zephyra', 'sylvaris', 'noctavar', 'kronvael', 'mordrake']
def both(k, en, pt): EN[k] = en; PT[k] = pt
# name, line under the name, name of the place, riddle of the place, damage type, relic
NEW = {
 'maravel': (('Maravel, Queen of the Drowned', 'Maravel, Rainha dos Afogados'), ('Her throat shines before the great jet', 'A garganta brilha antes do grande jato')),
 'ignaroth': (('Ignaroth, the Living Forge', 'Ignaroth, a Forja Viva'), ('Red-hot iron cannot be cut. Cool it', 'Ferro em brasa não se corta. Esfrie')),
 'zephyra': (('Zephyra, Empress of the Storm', 'Zephyra, Imperatriz da Tormenta'), ('Strike her own thunder back', 'Devolva o trovão que é dela')),
 'sylvaris': (('Sylvaris, the Hungry Bloom', 'Sylvaris, a Flor Faminta'), ('Four roots feed her', 'Quatro raízes a alimentam')),
 'noctavar': (('Noctavar, the Mirror Duelist', 'Noctavar, o Duelista do Espelho'), ('Mark the hand that holds the rapier', 'Repare na mão que segura o florete')),
 'kronvael': (('Kronvael, Keeper of the Last Hour', 'Kronvael, Guardião da Última Hora'), ('Break the hourglasses or time turns back', 'Quebre as ampulhetas ou o tempo volta')),
 'mordrake': (('Captain Mordrake', 'Capitão Mordrake'), ('Only lantern light makes him flesh', 'Só a luz da lanterna o faz de carne')),
 'ismare': (('Ismaré, Mother of the Flood', 'Ismaré, Mãe do Dilúvio'), ('She who sank the world', 'Aquela que afundou o mundo')),
 'titan': (('Ismaré, Mother of the Flood', 'Ismaré, Mãe do Dilúvio'), ('Break the seals on her hands', 'Quebre os selos das mãos dela')),
}
for k, ((a, b), (c, d)) in NEW.items(): both(f'entity.zenith.{k}', a, b); both(f'title.zenith.{k}', c, d)
both('entity.zenith.prop', 'Relic of the Fight', 'Relíquia da Luta'); both('entity.zenith.crew', 'Drowned Sailor', 'Marujo Afogado'); both('entity.zenith.fallen', 'Fallen Angel', 'Anjo Caído')
PLACES = {
 'vesper': ('Shrine of the Eclipse', 'Santuário do Eclipse', 'By night, lay a hand on the one who kneels', 'De noite, toque em quem está ajoelhada'),
 'heliarch': ('Court of Noon', 'Pátio do Meio-Dia', 'While the sun is up, turn the four mirrors to the heart of the dial', 'Com o sol no céu, vire os quatro espelhos pro centro do relógio de sol'),
 'orogath': ('Valley of the Sleeper', 'Vale do Adormecido', 'The mountain sleeps. Strike it until it feels you', 'A montanha dorme. Bata nela até ela sentir'),
 'maravel': ('The Drowned Bell', 'O Sino Afogado', 'Ring three times, and let each echo die before the next', 'Toque três vezes, e espere cada eco sumir antes do próximo'),
 'ignaroth': ('The Cold Forge', 'A Forja Fria', 'Light the four fires, then strike the iron', 'Acenda as quatro fogueiras e depois bata no ferro'),
 'zephyra': ('Throne of the Wind', 'Trono do Vento', 'Touch the heart of the floor, listen, and answer with the same notes', 'Toque no centro do chão, escute e responda com as mesmas notas'),
 'sylvaris': ('Garden of the Hungry Bloom', 'Jardim da Flor Faminta', 'The bud is starving. Feed it bone meal', 'O botão está faminto. Dê farinha de osso pra ele'),
 'noctavar': ('Hall of Mirrors', 'Salão dos Espelhos', 'Hold your own gaze in the great mirror, and do not look away', 'Encare o próprio olhar no grande espelho, sem desviar'),
 'kronvael': ('The Stopped Clock', 'O Relógio Parado', 'Touch the dial to move the hour (sneak for a shorter turn). Bring it to twelve', 'Toque no mostrador pra mover a hora (agachado anda menos). Leve até o meio-dia'),
 'mordrake': ('Wreck of the Black Gull', 'Naufrágio da Gaivota Negra', 'The X marks a grave. Dig three times with a shovel', 'O X marca um túmulo. Cave três vezes com uma pá'),
 'ismare': ('Island of the Flood', 'Ilha do Dilúvio', 'The sea holds its breath', 'O mar prende a respiração'),
}
for k, (a, b, c, d) in PLACES.items(): both(f'shrine.zenith.place.{k}', a, b); both(f'shrine.zenith.hint.{k}', c, d); both(f'structure.zenith.{k}', a, b)
for k, a, b in (
 ('quiet', 'This place rests. Come back later', 'Este lugar descansa. Volte mais tarde'), ('resting', 'This place rests for about %s more min', 'Este lugar descansa por mais uns %s min'), ('listen', 'Listen...', 'Escute...'),
 ('vesper.struck', 'The blade passes through a shadow. Not like this', 'O golpe atravessa uma sombra. Não é assim'), ('vesper.day', 'She does not hear you while the sun is up', 'Ela não te escuta enquanto tem sol'),
 ('heliarch.night', 'There is no light to turn', 'Não tem luz pra virar'), ('heliarch.count', '%s of 4 mirrors reach the heart', '%s de 4 espelhos alcançam o centro'),
 ('ignaroth.cold', 'The iron is cold. %s of 4 fires burn', 'O ferro está frio. %s de 4 fogueiras acesas'), ('ignaroth.strike', 'The iron is hot. Strike it', 'O ferro está quente. Bata nele'),
 ('sylvaris.hungry', 'The bud shivers. It wants bone meal', 'O botão estremece. Quer farinha de osso'), ('sylvaris.more', 'It swallows. %s more', 'Ele engole. Mais %s'),
 ('orogath.touch', 'Stone, but warm', 'Pedra, mas quente'), ('orogath.stir1', 'A pebble rolls down', 'Uma pedrinha rola'), ('orogath.stir2', 'Something breathes', 'Alguma coisa respira'), ('orogath.stir3', 'The ground answers', 'O chão responde'), ('orogath.stir4', 'Once more', 'Mais uma'),
 ('zephyra.wrong', 'The wind laughs. Start again', 'O vento ri. Comece de novo'), ('zephyra.notes', '%s of %s', '%s de %s'),
 ('maravel.fast', 'Too soon. The echo breaks', 'Cedo demais. O eco se parte'), ('maravel.echo1', 'The sea hears one', 'O mar ouviu uma'), ('maravel.echo2', 'Something rises to listen', 'Algo sobe pra escutar'),
 ('noctavar.look', 'Your reflection did not blink', 'Seu reflexo não piscou'), ('mordrake.dig1', 'Wet sand', 'Areia molhada'), ('mordrake.dig2', 'The shovel hits wood', 'A pá bate em madeira')): both('shrine.zenith.' + k, a, b)
for k, a, b in (('won', 'The sea is calm again', 'O mar voltou a ser calmo'), ('back', 'The way back opens in %s', 'O caminho de volta abre em %s')): both('trial.zenith.' + k, a, b)
SIG = {'maravel': ('of the Deep', 'do Abismo'), 'ignaroth': ('of the Forge', 'da Forja'), 'zephyra': ('of the Storm', 'da Tormenta'), 'sylvaris': ('of the Bloom', 'da Flor'), 'noctavar': ('of the Mirror', 'do Espelho'), 'kronvael': ('of the Hour', 'da Hora'), 'mordrake': ('of the Black Gull', 'da Gaivota Negra'), 'ismare': ('of the Flood', 'do Dilúvio')}
for k, (a, b) in SIG.items(): both(f'item.zenith.{k}_sigil', 'Sigil ' + a, 'Selo ' + b); n = NEW[k][0]; both(f'item.zenith.{k}_sigil.desc', 'Creative only. Calls ' + n[0].split(',')[0] + ' at once', 'Só no criativo. Chama ' + n[1].split(',')[0] + ' na hora')
for k in ('vesper', 'heliarch', 'orogath'): both(f'item.zenith.{k}_sigil.desc', f'Creative only. Calls {k.capitalize()} at once', f'Só no criativo. Chama {k.capitalize()} na hora')
RELICS = {
 'tide_horn': ('Horn of Maravel', 'Trompa de Maravel', 'Use: a wave that sweeps everything ahead', 'Usar: uma onda que varre tudo na frente'),
 'ember_hammer': ('Ignaroth\'s Hammer', 'Martelo de Ignaroth', 'Use: a line of fire runs over the ground', 'Usar: uma linha de fogo corre pelo chão'),
 'storm_plume': ('Plume of Zephyra', 'Pluma de Zephyra', 'Use: a leap on the wind, with lightning', 'Usar: um salto no vento, com raios'),
 'bloom_heart': ('Heart of Sylvaris', 'Coração de Sylvaris', 'Use: heals you and your friends, and thorns hold the rest', 'Usar: cura você e os amigos, e espinhos prendem o resto'),
 'mirror_rapier': ('Noctavar\'s Rapier', 'Florete de Noctavar', 'Use: step through a mirror and cut what is in between', 'Usar: atravessa um espelho e corta o que estiver no meio'),
 'last_hour': ('The Last Hour', 'A Última Hora', 'Use: back to where and how you were five seconds ago', 'Usar: volta pra onde e como você estava cinco segundos atrás'),
 'captain_lantern': ('The Captain\'s Lantern', 'Lanterna do Capitão', 'Use: a broadside falls where you look', 'Usar: uma salva de canhões cai onde você olha'),
 'flood_scepter': ('Scepter of the Flood', 'Cetro do Dilúvio', 'Use: twelve lights that hunt your enemies', 'Usar: doze luzes que caçam seus inimigos')}
for k, (a, b, c, d) in RELICS.items(): both(f'item.zenith.{k}', a, b); both(f'item.zenith.{k}.desc', c, d)
both('item.zenith.zenith_compass', 'Zenith Compass', 'Bússola do Zênite'); both('item.zenith.zenith_compass.desc', 'Use: shows the way. Sneak + use: next boss', 'Usar: mostra o caminho. Agachar + usar: próximo boss')
both('item.zenith.compass.choose', 'Now seeking %s', 'Agora procurando %s'); both('item.zenith.compass.now', 'Seeking %s', 'Procurando %s'); both('item.zenith.compass.none', 'No sign of %s in this world', 'Nenhum sinal de %s neste mundo'); both('item.zenith.compass.far', '%s rests about %s blocks away', '%s descansa a uns %s blocos')
for k, a, b in (('shrine', 'Heart of a Shrine', 'Coração de Santuário'), ('sun_mirror', 'Sun Mirror', 'Espelho do Sol'), ('wind_chime', 'Wind Chime', 'Sino dos Ventos'), ('drowned_bell', 'Drowned Bell', 'Sino Afogado'), ('harpoon', 'Harpoon', 'Arpão'), ('x_mark', 'X Mark', 'Marca do X')): both('block.zenith.' + k, a, b)
both('block.zenith.harpoon.empty', 'It is still winding back', 'Ainda está recarregando')
both('commands.zenith.unknown', 'Unknown boss', 'Boss desconhecido'); both('commands.zenith.throne', 'The goddess will wake here, on open ground of radius %s', 'A divindade vai despertar aqui, num espaço aberto de raio %s'); both('commands.zenith.throne.none', 'Choose a place first with /zenith goddess here', 'Primeiro escolha o lugar com /zenith goddess here')
both('commands.zenith.scatter', 'Looking for ten good places. This can take a while', 'Procurando dez lugares bons. Pode demorar um pouco'); both('commands.zenith.scatter.done', '%s: %s %s %s', '%s: %s %s %s'); both('commands.zenith.scatter.fail', 'No good ground found for %s', 'Não achei um lugar bom pra %s')
DEATH = {'tide': ('was dragged to the deep', 'foi arrastado pro abismo'), 'forge': ('was hammered into shape', 'foi forjado a marteladas'), 'storm': ('met the storm', 'encontrou a tormenta'), 'bloom': ('fed the flower', 'virou adubo da flor'), 'mirror': ('lost to a reflection', 'perdeu pra um reflexo'), 'time': ('ran out of time', 'ficou sem tempo'), 'ghost': ('joined the crew', 'entrou pra tripulação'), 'flood': ('was taken by the flood', 'foi levado pelo dilúvio'), 'cosmos': ('became a star', 'virou estrela')}
for k, (a, b) in DEATH.items(): both(f'death.attack.zenith.{k}', '%1$s ' + a, '%1$s ' + b); both(f'death.attack.zenith.{k}.player', '%1$s ' + a + ' (%2$s)', '%1$s ' + b + ' (%2$s)')
ADV = {'root': ('Zenith', 'Zênite', 'Ten enemies sleep in this world', 'Dez inimigos dormem neste mundo'), 'all': ('Zenith Reached', 'No Zênite', 'Fell all ten', 'Derrote os dez'), 'titan': ('After the Flood', 'Depois do Dilúvio', 'Fell the Mother of the Flood', 'Derrote a Mãe do Dilúvio')}
for k, (a, b, c, d) in ADV.items(): both(f'advancements.zenith.{k}.title', a, b); both(f'advancements.zenith.{k}.desc', c, d)
for k in B10: both(f'advancements.zenith.{k}.title', EN['entity.zenith.' + k].split(',')[0], PT['entity.zenith.' + k].split(',')[0]); both(f'advancements.zenith.{k}.desc', EN['title.zenith.' + k], PT['title.zenith.' + k])
both('entity.zenith.echo', 'Echo of the Wings', 'Eco das Asas')
for k, a, b in (
 ('ismare.wake', 'I know this weight. These are my wings.', 'Conheço esse peso. São as minhas asas.'), ('ismare.sea', 'I made the sea to have silence.', 'Eu fiz o mar para ter silêncio.'), ('ismare.below', 'You will stay down there, with the others.', 'Vão ficar lá embaixo, com os outros.'),
 ('ismare.wings', 'The wings still remember me.', 'As asas ainda lembram de mim.'), ('ismare.fallen', 'My wings...', 'Minhas asas...'), ('ismare.enough', 'Enough.', 'Basta.'),
 ('ismare.drink', 'You have wounded the sea. Now drink.', 'Vocês feriram o mar. Agora bebam.'), ('ismare.seals', 'Not even your pain reaches me.', 'Nem a dor de vocês me alcança.'), ('ismare.fury', 'Then come down with me.', 'Então desçam comigo.'), ('ismare.small', 'This world is too small for me.', 'Este mundo é pequeno demais para mim.'),
 ('ismare.kneel', 'Here, even the dragon kneels.', 'Aqui, até o dragão se ajoelha.'), ('ismare.chains', 'He serves me. Everything that dies serves me.', 'Ele me serve. Tudo que morre me serve.'), ('ismare.again', 'The chain remembers.', 'A corrente lembra.'), ('ismare.free', 'No... he was mine.', 'Não... ele era meu.'), ('ismare.bottom', 'No. You should have stayed at the bottom!', 'Não. Vocês deviam ter ficado no fundo!'),
 ('ismare.whirl', 'Come closer.', 'Cheguem mais perto.'), ('ismare.stare', 'Look at me.', 'Olhem para mim.'), ('ismare.weight', 'Carry it, if you can.', 'Carreguem, se puderem.'), ('ismare.prison', 'You breathe too loudly.', 'Você respira alto demais.'),
 ('titan.look', 'Look at me. I am the silence between the stars.', 'Olhem para mim. Eu sou o silêncio entre as estrelas.'), ('titan.star', 'I lit the stars. I can put you out with one.', 'Eu acendi as estrelas. Posso apagar vocês com uma.'), ('titan.mine', 'This... is... not... yours!', 'Isso... não... é... seu!'), ('titan.kneel', 'On your knees.', 'De joelhos.'),
 ('titan.stop', 'I only wanted to stop hearing.', 'Eu só queria parar de ouvir.'), ('titan.again', 'Somebody was missing.', 'Faltou alguém.'), ('titan.noise', 'What a beautiful noise you make.', 'Que barulho bonito vocês fazem.'), ('titan.yours', 'It is yours now.', 'Agora é com vocês.'),
): both('say.zenith.' + k, a, b)
for k, a, b in (
 ('echoes', 'Defeat the four Echoes to tear off her wings', 'Derrotem os quatro Ecos pra arrancar as asas dela'), ('strike', 'She has fallen. Strike now!', 'Ela caiu. Batam agora!'), ('seals', 'Break the seals before she drinks them', 'Quebrem os selos antes que ela os beba'),
 ('chains', 'Break the chains of the dragon', 'Quebrem as correntes do dragão'), ('pair', 'Break its partner before the chain closes again', 'Quebrem a parceira antes que a corrente se refaça'), ('dragon', 'The Dragon is free, and on your side!', 'O Dragão está livre, e está do lado de vocês!'),
 ('whirl', 'She is pulling the water. Get away from the centre!', 'Ela está puxando a água. Afastem-se do centro!'), ('stare', 'Hide behind the stones', 'Escondam-se atrás das pedras'), ('flood', 'The water is rising. Go to the lights!', 'A água vai subir. Corram pras luzes!'),
 ('weight', 'Share the weight: gather in the golden circle', 'Dividam o peso: juntem-se no círculo dourado'), ('prison', 'Burst the bubble!', 'Estourem a bolha!'),
 ('star', 'Destroy the star before it falls!', 'Destruam a estrela antes que ela caia!'), ('heart', 'The heart is open. Strike it!', 'O coração está aberto. Batam nele!'), ('judge', 'Fill every circle', 'Ocupem todos os círculos'), ('touch', 'All together: touch the heart', 'Todos juntos: toquem no coração'),
): both('goal.zenith.' + k, a, b)
for k, a, b, c, d in (('deluge', 'The Deluge', 'O Dilúvio', 'The sea has stood up', 'O mar ficou de pé'), ('end', 'The End', 'O Fim', 'Where even the dragon kneels', 'Onde até o dragão se ajoelha'), ('silence', 'The Silence', 'O Silêncio', 'Between the stars nothing answers', 'Entre as estrelas nada responde'), ('era', 'The New Era', 'A Nova Era', 'The silence is over. The sea remains.', 'O silêncio acabou. O mar ficou.')):
    both('chapter.zenith.' + k, a, b); both('chapter.zenith.' + k + '.line', c, d)
for i, (a, b) in enumerate((('The Goddess', 'A Divindade'), ('The Deluge', 'O Dilúvio'), ('The End', 'O Fim'), ('The Silence', 'O Silêncio'))): both(f'phase.zenith.{i + 1}', a, b)
both('phase.zenith.fury', 'Abyss', 'Abismo'); both('trial.zenith.era', 'The silence is over. The sea remains. They made it so: %s', 'O silêncio acabou. O mar ficou. Foi graças a: %s'); both('trial.zenith.era.quiet', 'The silence is over. The sea remains.', 'O silêncio acabou. O mar ficou.')
SUB = {'slash': ('Blade cuts the air', 'Lâmina corta o ar'), 'charge': ('Power gathers', 'Poder se concentra'), 'black_hole': ('Black hole roars', 'Buraco negro ruge'), 'implode': ('Implosion', 'Implosão'), 'impact': ('Heavy impact', 'Impacto pesado'), 'cut': ('Space is cut', 'O espaço é cortado'), 'moon': ('The moon falls', 'A lua cai'), 'beam': ('Beam burns', 'Feixe queima'), 'pillar': ('Pillar of light', 'Pilar de luz'), 'clang': ('Metal rings', 'Metal ressoa'), 'shatter': ('Seal shatters', 'Selo se parte'), 'rumble': ('Earth rumbles', 'A terra treme'), 'footstep': ('Colossal step', 'Passo colossal'), 'dodge': ('Dodge', 'Esquiva'), 'stagger': ('Enemy staggers', 'Inimigo cambaleia'), 'felled': ('Great enemy felled', 'Grande inimigo abatido'), 'vesper_voice': ('Vesper cries out', 'Vesper grita'), 'heliarch_voice': ('Heliarch sings', 'Heliarch canta'), 'orogath_voice': ('Orogath roars', 'Orogath ruge'),
 'thunder': ('Thunder cracks', 'Trovão estala'), 'wave': ('A great wave', 'Uma onda enorme'), 'splash': ('Water bursts', 'Água explode'), 'bell': ('A bell tolls', 'Um sino toca'), 'chime': ('Chimes ring', 'Sinos tilintam'), 'glass': ('Glass rings', 'Vidro ressoa'), 'tick': ('A clock ticks', 'Um relógio bate'), 'cannon': ('Cannons fire', 'Canhões disparam'), 'fire': ('Fire roars', 'Fogo ruge'), 'hiss': ('Steam hisses', 'Vapor chia'), 'vine': ('Vines creak', 'Cipós rangem'), 'heart': ('A heart beats under the sea', 'Um coração bate no fundo do mar'), 'gust': ('Wind howls', 'Vento uiva'), 'rift': ('A rift opens', 'Uma fenda se abre'),
 'maravel_voice': ('Maravel bellows', 'Maravel brada'), 'ignaroth_voice': ('Ignaroth groans', 'Ignaroth geme'), 'zephyra_voice': ('Zephyra screams', 'Zephyra grita'), 'sylvaris_voice': ('Sylvaris sighs', 'Sylvaris suspira'), 'noctavar_voice': ('Noctavar laughs', 'Noctavar ri'), 'kronvael_voice': ('Kronvael chimes', 'Kronvael badala'), 'mordrake_voice': ('Mordrake snarls', 'Mordrake rosna'), 'ismare_voice': ('Ismaré sings', 'Ismaré canta')}
for k, (e, p) in SUB.items(): EN['subtitles.zenith.' + k] = e; PT['subtitles.zenith.' + k] = p
assert EN.keys() == PT.keys()
w('assets/zenith/lang/en_us.json', EN); w('assets/zenith/lang/pt_br.json', PT)
HAND = ('eclipse_blade', 'helio_staff', 'titan_fist', 'ember_hammer', 'mirror_rapier', 'flood_scepter')
BIG = {'eclipse_blade': 1.5, 'helio_staff': 1.35, 'ember_hammer': 1.4, 'mirror_rapier': 1.35, 'flood_scepter': 1.5}
for i in [k + '_sigil' for k in B10 + ['ismare']] + ['eclipse_blade', 'helio_staff', 'titan_fist', 'zenith_compass'] + list(RELICS):
    m = {'parent': 'minecraft:item/' + ('handheld' if i in HAND else 'generated'), 'textures': {'layer0': 'zenith:item/' + i}}
    if i in BIG:
        s = BIG[i]
        m['display'] = {'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 6.5, 1.5], 'scale': [s, s, s]}, 'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 6.5, 1.5], 'scale': [s, s, s]},
                        'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 4.6, 1.13], 'scale': [.95, .95, .95]}, 'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 4.6, 1.13], 'scale': [.95, .95, .95]}}
    w(f'assets/zenith/models/item/{i}.json', m)
for n in ['eclipse', 'solar', 'titan'] + list(DEATH): w(f'data/zenith/damage_type/{n}.json', {'message_id': 'zenith.' + n, 'exhaustion': .1, 'scaling': 'when_caused_by_living_non_player', **({'effects': 'burning'} if n in ('solar', 'forge') else {})})
def shaped(n, c, near, corner, side):
    w(f'data/zenith/recipe/{n}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CSC', 'SXS', 'CNC'], 'key': {'C': {'item': corner}, 'S': {'item': side}, 'X': {'item': c}, 'N': {'item': near}}, 'result': {'id': 'zenith:' + n, 'count': 1}})
shaped('zenith_compass', 'minecraft:compass', 'minecraft:ender_pearl', 'minecraft:gold_ingot', 'minecraft:amethyst_shard')
def e(i, a, b): return {'type': 'minecraft:item', 'name': i, **({'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]} if b > 1 else {})}
for boss, item, extra in (('vesper', 'eclipse_blade', [('minecraft:amethyst_shard', 16, 32), ('minecraft:diamond', 6, 12), ('minecraft:ender_pearl', 6, 12)]), ('heliarch', 'helio_staff', [('minecraft:gold_block', 5, 10), ('minecraft:diamond', 8, 14), ('minecraft:enchanted_golden_apple', 1, 2)]), ('orogath', 'titan_fist', [('minecraft:emerald_block', 4, 8), ('minecraft:diamond_block', 2, 4), ('minecraft:netherite_scrap', 4, 8)]),
 ('maravel', 'tide_horn', [('minecraft:prismarine_crystals', 24, 48), ('minecraft:diamond', 8, 14), ('minecraft:heart_of_the_sea', 1, 2)]), ('ignaroth', 'ember_hammer', [('minecraft:netherite_scrap', 4, 8), ('minecraft:iron_block', 6, 12), ('minecraft:diamond', 8, 14)]),
 ('zephyra', 'storm_plume', [('minecraft:phantom_membrane', 8, 16), ('minecraft:diamond', 8, 14), ('minecraft:breeze_rod', 4, 10)]), ('sylvaris', 'bloom_heart', [('minecraft:golden_apple', 6, 12), ('minecraft:diamond', 8, 14), ('minecraft:enchanted_golden_apple', 1, 2)]),
 ('noctavar', 'mirror_rapier', [('minecraft:echo_shard', 3, 8), ('minecraft:diamond', 8, 14), ('minecraft:experience_bottle', 16, 32)]), ('kronvael', 'last_hour', [('minecraft:gold_block', 6, 12), ('minecraft:diamond_block', 1, 3), ('minecraft:ancient_debris', 2, 5)]),
 ('mordrake', 'captain_lantern', [('minecraft:emerald_block', 5, 10), ('minecraft:diamond', 10, 18), ('minecraft:gold_block', 4, 8)]), ('titan', 'flood_scepter', [('minecraft:netherite_ingot', 3, 6), ('minecraft:diamond_block', 6, 12), ('minecraft:enchanted_golden_apple', 3, 6), ('minecraft:totem_of_undying', 2, 3)])):
    w(f'data/zenith/loot_table/entities/{boss}.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'entries': [x]} for x in [e('zenith:' + item, 1, 1), *[e(*q) for q in extra], e('minecraft:nether_star', 1, 1)]]})
for t, v in (('is_fire', ['zenith:solar', 'zenith:forge']), ('is_lightning', ['zenith:storm']), ('no_knockback', []), ('bypasses_cooldown', [])):
    if v: w(f'data/minecraft/tags/damage_type/{t}.json', {'values': v})

# ---- worldgen ----
V = lambda *a: ['minecraft:' + x for x in a]
O = lambda *a: [{'id': x, 'required': False} for x in a]
BIOMES = {
 'vesper': V('dark_forest', 'snowy_taiga', 'taiga', 'old_growth_spruce_taiga', 'old_growth_pine_taiga') + O('tpirateswg:snowytaiganew'),
 'heliarch': V('desert', 'badlands', 'eroded_badlands', 'savanna', 'savanna_plateau'),
 'orogath': V('plains', 'meadow', 'sunflower_plains', 'savanna') + O('tpirateswg:plainsnew'),
 'maravel': V('ocean', 'deep_ocean', 'lukewarm_ocean', 'deep_lukewarm_ocean', 'cold_ocean', 'deep_cold_ocean', 'warm_ocean') + O('tpirateswg:mar_heliotropio', 'tpirateswg:mar_salmoura'),
 'ignaroth': V('stony_peaks', 'windswept_gravelly_hills', 'windswept_hills', 'badlands', 'wooded_badlands', 'stony_shore'),
 'zephyra': V('snowy_slopes', 'grove', 'jagged_peaks', 'frozen_peaks', 'windswept_forest', 'windswept_hills', 'cherry_grove'),
 'sylvaris': V('jungle', 'sparse_jungle', 'bamboo_jungle', 'flower_forest', 'swamp', 'mangrove_swamp') + O('tpirateswg:forestnew'),
 'noctavar': V('snowy_plains', 'ice_spikes', 'birch_forest', 'old_growth_birch_forest') + O('tpirateswg:birchnew'),
 'kronvael': V('forest', 'plains', 'birch_forest', 'taiga', 'windswept_savanna'),
 'mordrake': V('ocean', 'deep_ocean', 'lukewarm_ocean', 'deep_lukewarm_ocean', 'warm_ocean', 'cold_ocean'),
}
for i, (k, v) in enumerate(BIOMES.items()):
    w(f'data/zenith/tags/worldgen/biome/has_structure/{k}.json', {'values': v})
    w(f'data/zenith/worldgen/structure/{k}.json', {'type': 'zenith:site', 'boss': k, 'biomes': f'#zenith:has_structure/{k}', 'step': 'surface_structures', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': []}}, 'terrain_adaptation': 'none' if k in ('maravel', 'mordrake') else 'beard_thin'})
    w(f'data/zenith/worldgen/structure_set/{k}.json', {'structures': [{'structure': 'zenith:' + k, 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'spacing': 46, 'separation': 20, 'salt': 7310021 + i * 977}})
for k, fog, amb in (('veil', 0x1f0d33, .42), ('cosmos', 0x060818, .5)):
    w(f'data/zenith/dimension_type/{k}.json', {'ultrawarm': False, 'natural': False, 'coordinate_scale': 1.0, 'has_skylight': True, 'has_ceiling': False, 'ambient_light': amb, 'fixed_time': 18000, 'piglin_safe': False, 'bed_works': False, 'respawn_anchor_works': False, 'has_raids': False, 'logical_height': 256, 'height': 256, 'min_y': 0, 'infiniburn': '#minecraft:infiniburn_end', 'effects': 'minecraft:the_end', 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0})
    w(f'data/zenith/dimension/{k}.json', {'type': 'zenith:' + k, 'generator': {'type': 'minecraft:flat', 'settings': {'biome': 'zenith:' + k, 'lakes': False, 'features': False, 'layers': [], 'structure_overrides': []}}})
    w(f'data/zenith/worldgen/biome/{k}.json', {'has_precipitation': False, 'temperature': .5, 'downfall': 0, 'effects': {'fog_color': fog, 'sky_color': fog, 'water_color': 4159204, 'water_fog_color': 329011}, 'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': []})
# ---- advancements ----
def adv(n, icon, parent, frame, crit, req=None):
    w(f'data/zenith/advancement/{n}.json', {**({'parent': 'zenith:' + parent} if parent else {}), 'display': {'icon': {'id': 'zenith:' + icon}, 'title': {'translate': f'advancements.zenith.{n}.title'}, 'description': {'translate': f'advancements.zenith.{n}.desc'}, 'frame': frame, 'announce_to_chat': bool(parent), 'show_toast': bool(parent), **({} if parent else {'background': 'minecraft:textures/block/crying_obsidian.png'})}, 'criteria': crit})
kill = lambda k: {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'type': 'zenith:' + k}}]}}
adv('root', 'zenith_compass', None, 'task', {'has': {'trigger': 'minecraft:tick'}})
for k in B10: adv(k, k + '_sigil', 'root', 'challenge', {'kill': kill(k)})
adv('all', 'eclipse_blade', 'root', 'challenge', {k: kill(k) for k in B10}); adv('titan', 'ismare_sigil', 'all', 'challenge', {'kill': kill('titan')})
# ---- blocks ----
T = lambda n: 'zenith:block/' + n
def cube(a, b, tex, rot=None, faces='north south east west up down', uv=None, glow=False):
    d = {'from': a, 'to': b, 'faces': {f: {'texture': '#' + (tex if isinstance(tex, str) else tex.get(f, tex['*'])), **({'uv': uv} if uv else {})} for f in faces.split()}}
    if rot: d['rotation'] = rot
    if glow: d['shade'] = False; d['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    return d
def model(n, tex, el, **k): w(f'assets/zenith/models/block/{n}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'particle': T(list(tex.values())[0]), **{a: T(b) for a, b in tex.items()}}, 'elements': el, **k})
for i in range(11): w(f'assets/zenith/models/block/shrine_{i}.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': T(f'shrine_top_{i}'), 'bottom': T('shrine_side'), 'side': T(f'shrine_top_{i}' if i == 7 else 'shrine_side')}})
w('assets/zenith/blockstates/shrine.json', {'variants': {f'boss={i}': {'model': T(f'shrine_{i}')} for i in range(11)}})
w('assets/zenith/models/item/shrine.json', {'parent': T('shrine_0')})
def mirror(a):
    r = {'origin': [8, 8, 8], 'axis': 'y', 'angle': a} if a else None
    return [cube([5, 0, 5], [11, 2, 11], 'gold'), cube([7, 2, 7], [9, 5, 9], 'gold'), cube([2, 4, 7], [14, 16, 8], {'*': 'gold', 'south': 'disc'}, r, uv=None), cube([3, 5, 8], [13, 15, 8.4], 'disc', r, 'south', [0, 0, 16, 16], True), cube([1, 7, 6.8], [2, 13, 8.6], 'gold', r), cube([14, 7, 6.8], [15, 13, 8.6], 'gold', r)]
model('sun_mirror', {'gold': 'mirror_gold', 'disc': 'mirror_disc'}, mirror(0)); model('sun_mirror_45', {'gold': 'mirror_gold', 'disc': 'mirror_disc'}, mirror(-45))
w('assets/zenith/blockstates/sun_mirror.json', {'variants': {f'turn={i}': {'model': T('sun_mirror' + ('_45' if i % 2 else '')), 'y': (i // 2) * 90} for i in range(8)}})
w('assets/zenith/models/item/sun_mirror.json', {'parent': T('sun_mirror')})
for i in range(4):
    model(f'wind_chime_{i}', {'copper': 'chime_copper', 'pipe': f'chime_{i}'}, [cube([3, 13, 3], [13, 15, 13], 'copper'), cube([7, 15, 7], [9, 16, 9], 'copper'), cube([4, 4, 4], [6, 13, 6], 'pipe', None, uv=[0, 0, 4, 16], glow=True), cube([10, 1, 4], [12, 13, 6], 'pipe', None, uv=[4, 0, 8, 16], glow=True), cube([4, 2, 10], [6, 13, 12], 'pipe', None, uv=[8, 0, 12, 16], glow=True), cube([10, 5, 10], [12, 13, 12], 'pipe', None, uv=[12, 0, 16, 16], glow=True), cube([7, 0, 7], [9, 13, 9], 'copper')])
w('assets/zenith/blockstates/wind_chime.json', {'variants': {f'note={i}': {'model': T(f'wind_chime_{i}')} for i in range(4)}}); w('assets/zenith/models/item/wind_chime.json', {'parent': T('wind_chime_0')})
model('drowned_bell', {'bell': 'bell'}, [cube([7, 14, 7], [9, 16, 9], 'bell'), cube([4, 11, 4], [12, 14, 12], 'bell'), cube([3, 5, 3], [13, 11, 13], 'bell'), cube([1.5, 2, 1.5], [14.5, 5, 14.5], 'bell'), cube([7, 0, 7], [9, 5, 9], 'bell')])
w('assets/zenith/blockstates/drowned_bell.json', {'variants': {'': {'model': T('drowned_bell')}}}); w('assets/zenith/models/item/drowned_bell.json', {'parent': T('drowned_bell')})
base = [cube([3, 0, 3], [13, 3, 13], 'iron'), cube([6, 3, 6], [10, 9, 10], 'wood'), cube([4, 9, 2], [12, 11, 14], 'wood'), cube([0, 10, 4], [16, 12, 6], 'iron')]
model('harpoon', {'iron': 'harpoon_iron', 'wood': 'harpoon_wood', 'tip': 'harpoon_tip'}, base + [cube([7.3, 11, -4], [8.7, 12.4, 14], 'iron'), cube([6, 11.4, -8], [10, 12, -3], 'tip', None, glow=True)])
model('harpoon_empty', {'iron': 'harpoon_iron', 'wood': 'harpoon_wood', 'tip': 'harpoon_tip'}, base)
w('assets/zenith/blockstates/harpoon.json', {'variants': {'loaded=true': {'model': T('harpoon')}, 'loaded=false': {'model': T('harpoon_empty')}}}); w('assets/zenith/models/item/harpoon.json', {'parent': T('harpoon')})
for i in range(4): model(f'x_mark_{i}', {'mark': f'x_mark_{i}'}, [cube([0, .2, 0], [16, .2, 16], 'mark', None, 'up down', [0, 0, 16, 16])], ambientocclusion=False)
w('assets/zenith/blockstates/x_mark.json', {'variants': {f'dug={i}': {'model': T(f'x_mark_{i}')} for i in range(4)}}); w('assets/zenith/models/item/x_mark.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': T('x_mark_0')}})
