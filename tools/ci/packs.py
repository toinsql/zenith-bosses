"""Test runs only: Iris, Sodium and the shader packs of the modpack, each checked against its sha512. Extra packs come from Modrinth by slug."""
import hashlib, json, os, sys, urllib.parse, urllib.request
OUT = sys.argv[1]
def get(u): return urllib.request.urlopen(urllib.request.Request(u, headers={'User-Agent': 'mod-test-runner'}), timeout=120).read()
def put(name, b):
    f = os.path.join(OUT, name); os.makedirs(os.path.dirname(f), exist_ok=True); open(f, 'wb').write(b); print('GOT', name, len(b))
for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'shaderpacks.tsv'), encoding='utf8'):
    if l.startswith('#'): continue
    name, sha, url = l.rstrip('\n').split('\t'); b = get(url)
    if hashlib.sha512(b).hexdigest() != sha: print('BAD', name); continue
    put(name, b)
for slug, key in (('complementary-reimagined', 'complementary'), ('bsl-shaders', 'bsl')):
    try:
        v = json.loads(get(f'https://api.modrinth.com/v2/project/{slug}/version?' + urllib.parse.urlencode({'game_versions': '["1.21.1"]'})))
        f = next((x for x in v[0]['files'] if x['primary']), v[0]['files'][0]); b = get(f['url'])
        if hashlib.sha512(b).hexdigest() == f['hashes']['sha512']: put(f'shaderpacks/{key}.zip', b); print(slug, v[0]['version_number'])
    except Exception as e: print('FAIL', slug, e)
# The software renderer of the test machine has too little shared memory for this one compute pass, so the pack's own switch turns it off.
open(os.path.join(OUT, 'shaderpacks/photon.zip.txt'), 'w').write('SH_SKYLIGHT=false\n')
