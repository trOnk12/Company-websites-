"""Grade finished runs and collect their numbers into <experiment>/results.json.

Usage: python3 analyze.py <experiment-dir> <session tasks dir with <agentId>.output files>
Needs <experiment-dir>/runs.json: {"<T>-<C>-r<N>": "<agentId>"} and <experiment-dir>/hidden/<T>Test.kt.
Safe to rerun: finished runs are skipped. Per run it records: hidden tests passed/total, billed output and
input tokens, turns, tool calls, Gradle runs, the agent's own test count, wall time, which tool files it
read, whether it thought, and its final summary.
"""
import json,os,sys,subprocess,re,datetime
KIT=os.path.dirname(os.path.abspath(__file__))
S=os.path.abspath(sys.argv[1])  # experiment dir
T=sys.argv[2]  # the session's tasks dir, holding <agentId>.output transcripts
runs=json.load(open(S+'/runs.json')); res=json.load(open(S+'/results.json')) if os.path.exists(S+'/results.json') else {}
for k,aid in runs.items():
    if k in res: continue
    p=f'{T}/{aid}.output'
    if not os.path.exists(p): continue
    per={}; tools={}; msg=None; ts=[]; reads=[]; gradle=0; think=False
    for line in open(p):
        try: e=json.loads(line)
        except: continue
        if e.get('timestamp'): ts.append(e['timestamp'])
        if e.get('type')!='assistant': continue
        m=e['message']; per[m['id']]=m.get('usage',{})
        for c in m.get('content') or []:
            if c['type']=='thinking': think=True
            if c['type']=='tool_use':
                tools[c['name']]=tools.get(c['name'],0)+1
                if c['name']=='SubagentHandback': msg=c['input'].get('message')
                if c['name']=='Read': reads.append(c['input'].get('file_path',''))
                if c['name']=='Bash':
                    cmd=c['input'].get('command','')
                    if 'gradle' in cmd: gradle+=1
                    # tool files read through the shell (cat, head, sed) count as reads too
                    reads+=[m.group(0) for m in re.finditer(r'(?<![\w.-])(?:\S*/)?tool/[\w.-]+\S*',cmd)]
    if msg is None: continue
    u=list(per.values())
    out=sum(x.get('output_tokens',0) for x in u)
    inp=sum(x.get('input_tokens',0)+x.get('cache_creation_input_tokens',0)+x.get('cache_read_input_tokens',0) for x in u)
    fresh=sum(x.get('input_tokens',0)+x.get('cache_creation_input_tokens',0) for x in u)
    t0=datetime.datetime.fromisoformat(ts[0].replace('Z','+00:00')); t1=datetime.datetime.fromisoformat(ts[-1].replace('Z','+00:00'))
    task=k.split('-')[0]; ws=f'{S}/ws/{k}'
    g=json.loads(subprocess.run([KIT+'/grade.sh',task,ws+'/src/main/kotlin'],capture_output=True,text=True,env={**os.environ,'HIDDEN':S+'/hidden'}).stdout.strip().split('\n')[-1])
    tests=sum(len(re.findall(r'@Test',open(os.path.join(d,f)).read())) for d,_,fs in os.walk(ws+'/src/test') for f in fs if f.endswith('.kt'))
    skills=sorted({os.path.basename(os.path.dirname(r)) for r in reads if '/tool/' in r or r.startswith('tool/')})
    res[k]=dict(passed=g['passed'],total=g['total'],failed=g['failed'],compiled=g['compiled'],output_tokens=out,input_tokens=inp,uncached_input=fresh,turns=len(u),
               tool_calls=sum(tools.values()),gradle_runs=gradle,own_tests=tests,seconds=round((t1-t0).total_seconds()),tool_files_read=skills,thinking=think,summary=msg)
    json.dump(res,open(S+'/results.json','w'),indent=1)
    print(k,g['passed'],'/',g['total'],'out',out,'in',inp,'tools',sum(tools.values()),'gradle',gradle,'tests',tests,'s',res[k]['seconds'],skills)
