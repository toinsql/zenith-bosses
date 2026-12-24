"""Test runs only: fetches the mods named on the command line, and what they require, from Modrinth. Nothing here enters the jar."""
import json, os, sys, urllib.parse, urllib.request
OUT = sys.argv[1]; want = sys.argv[2:]; seen = set(); os.makedirs(OUT, exist_ok=True)
def get(u):
    return urllib.request.urlopen(urllib.request.Request(u, headers={'User-Agent': 'mod-test-runner'}), timeout=60).read()
def fetch(p, vid=None):
    if p in seen: return
    seen.add(p); q = urllib.parse.urlencode({'loaders': '["neoforge"]', 'game_versions': '["1.21.1"]'})
    v = json.loads(get(f'https://api.modrinth.com/v2/project/{p}/version?{q}'))
    if not v: print('NONE', p); return
    v = next((x for x in v if x['id'] == vid), None) or next((x for x in v if x['version_type'] == 'release'), v[0]); f = next((x for x in v['files'] if x['primary']), v['files'][0])
    open(os.path.join(OUT, f['filename']), 'wb').write(get(f['url'])); print('GOT', p, v['version_number'], f['filename'], f['url'])
    for d in v['dependencies']:
        if d['dependency_type'] == 'required' and d.get('project_id'): fetch(d['project_id'], d.get('version_id'))
for p in want:
    try: fetch(p)
    except Exception as e: print('FAIL', p, e)
