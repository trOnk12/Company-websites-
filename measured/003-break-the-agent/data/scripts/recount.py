"""Independent token recount: groups transcript lines by requestId (not message id) and takes the largest output_tokens per request."""
import json,sys,os
X=sys.argv[1]; T=sys.argv[2]; runs=json.load(open(X+'/runs.json')); res=json.load(open(X+'/results.json'))
bad=0
for k,aid in runs.items():
    if k not in res: continue
    req={}
    for line in open(f'{T}/{aid}.output'):
        try: e=json.loads(line)
        except: continue
        if e.get('type')=='assistant':
            r=e.get('requestId') or e['message']['id']; o=e['message'].get('usage',{}).get('output_tokens',0)
            req[r]=max(req.get(r,0),o)
    tot=sum(req.values())
    flag='' if tot==res[k]['output_tokens'] else 'MISMATCH'
    if flag: bad+=1
    print(k,res[k]['output_tokens'],tot,flag)
print('mismatches',bad)
