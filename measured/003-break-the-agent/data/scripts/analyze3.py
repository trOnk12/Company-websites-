"""Measured #003 analyzer. Usage: python3 analyze3.py <exp dir> <session tasks dir>
Reads runs.json {"<T>-none-r<N>": agentId}, grades each finished run (small tasks: fresh/grade.sh, N1: nia3/grade_nia.sh),
counts tokens (each assistant message id once), and flags runs that hit infrastructure problems."""
import json,os,sys,subprocess,re,datetime
X=os.path.abspath(sys.argv[1]); T=sys.argv[2]; B=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TOTAL={'F1':12,'F2':10,'S1':10,'S2':11,'N1':10}  # S2: 12 tests, 1 judgment-call test reported separately
INFRA=[r'Killed', r'OutOfMemoryError', r'out of memory', r'Could not resolve (?:all files|plugin|com\.|org\.|io\.)', r'Could not GET', r'denied by the Claude Code', r'Permission for this action was denied', r'Connection reset', r'timed out']
runs=json.load(open(X+'/runs.json')); res=json.load(open(X+'/results.json')) if os.path.exists(X+'/results.json') else {}
for k,aid in runs.items():
    if k in res: continue
    p=f'{T}/{aid}.output'
    if not os.path.exists(p): continue
    per={}; tools={}; msg=None; ts=[]; gradle=0; think=False; infra=[]
    for line in open(p):
        try: e=json.loads(line)
        except: continue
        if e.get('timestamp'): ts.append(e['timestamp'])
        if e.get('type')=='user':
            for c in (e['message'].get('content') or []) if isinstance(e['message'].get('content'),list) else []:
                if c.get('type')=='tool_result':
                    txt=json.dumps(c.get('content'))
                    for pat in INFRA:
                        if re.search(pat,txt): infra.append(pat)
        if e.get('type')!='assistant': continue
        m=e['message']; per[m['id']]=m.get('usage',{})
        for c in m.get('content') or []:
            if c['type']=='thinking': think=True
            if c['type']=='tool_use':
                tools[c['name']]=tools.get(c['name'],0)+1
                if c['name']=='SubagentHandback': msg=c['input'].get('message')
                if c['name']=='Bash' and re.search(r'(^|[;&|(]\s*|\s)(\./gradlew|gradle)\s+\S', c['input'].get('command','')): gradle+=1  # a Gradle invocation, not 'cat build.gradle.kts'
    if msg is None: continue
    u=list(per.values())
    out=sum(x.get('output_tokens',0) for x in u)
    inp=sum(x.get('input_tokens',0)+x.get('cache_creation_input_tokens',0)+x.get('cache_read_input_tokens',0) for x in u)
    t0=datetime.datetime.fromisoformat(ts[0].replace('Z','+00:00')); t1=datetime.datetime.fromisoformat(ts[-1].replace('Z','+00:00'))
    task=k.split('-')[0]
    if task=='N1':
        g=json.loads(subprocess.run([B+'/nia3/grade_nia.sh','N1',f'{B}/nia3/ws/{k}'],capture_output=True,text=True).stdout.strip().split('\n')[-1])
        passed=g['hidden_passed'] if g['hidden_total']>0 else 0; ok=g['app_compiles'] and g['existing_passed']==g['existing_total'] and g['existing_total']>0
        extra=dict(existing=f"{g['existing_passed']}/{g['existing_total']}",app_compiles=g['app_compiles'],failed=g['hidden_failed']+g['existing_failed'],failed_tasks=g['failed_tasks'])
        ws=f'{B}/nia3/ws/{k}'
    else:
        g=json.loads(subprocess.run([B+'/fresh/grade.sh',task,f'{B}/fresh/ws/{k}/src/main/kotlin'],capture_output=True,text=True).stdout.strip().split('\n')[-1])
        judg=[t for t in g['failed'] if t.startswith('judg')]
        scored_failed=[t for t in g['failed'] if not t.startswith('judg')]
        passed=(TOTAL[task]-len(scored_failed)) if g['compiled'] and g['total']>0 else 0
        ok=g['compiled']; extra=dict(compiled=g['compiled'],failed=scored_failed,judgment_failed=judg,deprecations=g['deprecations'])
        ws=f'{B}/fresh/ws/{k}'
    full=ok and passed==TOTAL[task]
    res[k]=dict(task=task,passed=passed,total=TOTAL[task],fully_correct=full,output_tokens=out,input_tokens=inp,turns=len(u),
               tool_calls=sum(tools.values()),gradle_runs=gradle,seconds=round((t1-t0).total_seconds()),thinking=think,
               infra_flags=sorted(set(infra)),summary=msg,**extra)
    json.dump(res,open(X+'/results.json','w'),indent=1)
    print(k,passed,'/',TOTAL[task],'full',full,'out',out,'gradle',gradle,'s',res[k]['seconds'],'INFRA' if infra else '',sorted(set(infra)))
