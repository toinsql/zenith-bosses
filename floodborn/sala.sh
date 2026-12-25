#!/usr/bin/env bash
# Abre o pacote FLOODBORN inteiro, com os JARs de verdade, e obedece a floodborn/roteiro/<sala>.txt da branch telas-ordens ao vivo.
set -uo pipefail
RAIZ=$PWD; SAIDA=$RAIZ/saida; P=$RAIZ/jogo; LAR=$RAIZ/lar; mkdir -p $SAIDA $P
REPO=https://x-access-token:$TOKEN@github.com/$GITHUB_REPOSITORY.git
cd $SAIDA; git init -q -b saida; git config user.name ci; git config user.email ci@users.noreply.github.com; cd $RAIZ
manda() { cd $SAIDA; git add -A; if ! git diff --cached --quiet 2>/dev/null; then git commit -q -m "sala $SALA"; git push -q -f "$REPO" saida:refs/heads/telas-saida-$SALA; fi; cd $RAIZ; }
diz() { echo "$(date +%T) $*" | tee -a $SAIDA/estado.txt; }
diz baixando; manda
(python3 floodborn/abrir.py instala $LAR > instala.log 2>&1; echo "saiu $?" >> instala.log) &
git clone -q --depth 1 https://github.com/toinsql/FLOODBORN.git fb
for i in 1 2 3 4 5 6; do (cd principal && bash tools/nuvem/preparar.sh tudo $RAIZ/pacote) > baixa.log 2>&1 && break; tail -3 baixa.log | tee -a $SAIDA/estado.txt; sleep 20; done
[ $(ls pacote/mods | wc -l) -gt 200 ] || { diz "pacote incompleto"; manda; exit 1; }
wait; tail -3 instala.log
cp -rl pacote/. $P/; cp -r fb/arquivos/. $P/
novos() { rm -f $P/mods/Toin-Pirate-Sable-Seas-*.jar $P/mods/fighting-arts-*.jar $P/mods/tpirateswg-*.jar
cp floodborn/jars/*.jar tp/tpirateswg-2.0.0.jar $P/mods/
[ "${SEM_ZENITH:-}" = 1 ] && rm -f $P/mods/zenith-*.jar
diz "mods $(ls $P/mods | wc -l)"; }
[ "${VELHO:-}${PUBLICADO:-}" = "" ] && novos
cp pacote/mods/Toin-Pirate-Sable-Seas-0.5.0.jar fb_velho.jar
sed -i '/earlyWindowControl/d' $P/config/fml.toml; sed -i '1i earlyWindowControl = false' $P/config/fml.toml
sed -i '/^renderDistance/d' $P/options.txt; printf 'renderDistance:6\nsimulationDistance:5\nmaxFps:20\nenableVsync:false\npauseOnLostFocus:false\nsoundCategory_master:0.0\n' >> $P/options.txt
sudo apt-get update -qq && sudo apt-get install -y -qq xvfb libgl1-mesa-dri libglx-mesa0 mesa-utils libopenal1 imagemagick >/dev/null
export MALLOC_ARENA_MAX=2 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe ALSOFT_DRIVERS=null MESA_GL_VERSION_OVERRIDE=4.6 MESA_GLSL_VERSION_OVERRIDE=460
[ "${COMO_JOGADOR:-}" = 1 ] || export PIRATES_QA=zenith
if [ "${VELHO:-}" = 1 ]; then
  # Mundo nascido e jogado no pacote publicado, para depois abrir com o novo.
  export LAR P SAIDA; bash floodborn/servidor.sh velho; mkdir -p $P/saves; cp -r srv/world $P/saves/velho; manda
  diz "abrindo o pacote publicado"; manda; cp floodborn/velho.txt antes.txt
  timeout 1500 xvfb-run -a -s "-screen 0 1280x720x24" python3 floodborn/abrir.py joga $LAR $P ${HEAP:-4g} -Dtpirateswg.roteiro=$RAIZ/antes.txt > antes.log 2>&1
  grep -a ROTEIRO antes.log | cut -c1-900 > $SAIDA/antes.txt; for f in $P/screenshots/*.png; do convert "$f" -quality 90 $SAIDA/antes_$(basename $f .png).jpg; rm "$f"; done; manda
  novos
fi
if [ "${APERTADO:-}" = 1 ]; then
  # Como um notebook de 8 GB: sem troca em disco e com o resto da memoria ocupado.
  M=$(( $(free -m | awk '/^Mem/{print $2}') - 7900 )); sudo mkdir -p /peso; sudo mount -t tmpfs -o size=${M}m x /peso; sudo dd if=/dev/zero of=/peso/a bs=1M count=$M status=none; diz "memoria livre $(free -m | awk '/^Mem/{print $7}') MB"
fi
touch ordens.txt; diz abrindo; manda
timeout ${LIMITE:-4200} xvfb-run -a -s "-screen 0 1280x720x24" python3 floodborn/abrir.py joga $LAR $P ${HEAP:-4g} -Dtpirateswg.roteiro=$RAIZ/ordens.txt > jogo.log 2>&1 &
JOGO=$!
git init -q -b x controle; declare -A FEITO; n=0
troca() {
  J=$(pgrep -f tpirateswg.roteiro | xargs -r ps -o pid=,comm= -p | awk '$2=="java"{print $1;exit}')
  [ -n "$J" ] && echo "$(date +%T) $(awk '/VmRSS|RssAnon|VmSwap/{printf "%s %d ",$1,$2/1024}' /proc/$J/status) $(jstat -gc $J 2>/dev/null | awk 'NR==1{for(i=1;i<=NF;i++)h[i]=$i} NR==2{for(i=1;i<=NF;i++)v[h[i]]=$i; printf "heap %d/%d meta %d gcs %s pausa %s", (v["EU"]+v["OU"]+v["S0U"]+v["S1U"])/1024,(v["EC"]+v["OC"]+v["S0C"]+v["S1C"])/1024,v["MU"]/1024,v["YGC"]+v["FGC"],v["GCT"]}')" >> $SAIDA/mem.txt
  if git -C controle fetch -q --depth 1 "$REPO" telas-ordens 2>/dev/null; then
    git -C controle show FETCH_HEAD:$SALA.txt > novas.txt 2>/dev/null && [ $(wc -l < novas.txt) -gt $(wc -l < ordens.txt) ] && tail -n +$(($(wc -l < ordens.txt)+1)) novas.txt >> ordens.txt
  fi
  for f in $P/screenshots/*.png; do [ -f "$f" ] || continue; b=$(basename $f .png); [ -n "${FEITO[$b]:-}" ] && continue; sleep 1; convert "$f" -quality 90 $SAIDA/$b.jpg && FEITO[$b]=1; done
  grep -aE 'ROTEIRO|floodborn\]|FALHA|Exception|Caused by|OutOfMemory|zenith.*(ERROR|WARN)|tpirateswg.*(ERROR|WARN)' jogo.log | tail -500 | cut -c1-2500 > $SAIDA/diario.txt
  { free -m | sed -n 2,3p; uptime; ps -C java -o rss=,vsz= --sort=-rss | head -1 | awk '{print "java MB", int($1/1024)}'; tail -4 jogo.log | cut -c1-300; } > $SAIDA/maquina.txt
}
while kill -0 $JOGO 2>/dev/null; do sleep 6; n=$((n+1)); troca; [ $((n % 2)) = 0 ] && manda; done
troca; diz "jogo fechou"; if [ "${VELHO:-}" = 1 ]; then rm -rf srv/world; cp -r $P/saves/velho srv/world; bash floodborn/servidor.sh novo; fi; gzip -c $P/logs/latest.log > $SAIDA/latest.log.gz; tail -40 jogo.log | cut -c1-500 > $SAIDA/fim.txt; cp $P/crash-reports/*.txt $SAIDA/ 2>/dev/null; manda
