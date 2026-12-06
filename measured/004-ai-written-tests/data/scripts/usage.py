"""usage.py <m4 dir> <tasks dir>: tokens, tool calls, Gradle/PIT/JaCoCo calls and wall time per run, from the agent transcripts."""
import json,sys,re,datetime,os
M,T=sys.argv[1:3]; runs=json.load(open(M+'/agents.json')); out={}
for k,aid in runs.items():
    p=f'{T}/{aid}.output'
    if not os.path.exists(p): continue
    per={}; ts=[]; tools=0; pit=0; jac=0; gr=0; done=False
    for line in open(p):
        try: e=json.loads(line)
        except: continue
        if e.get('timestamp'): ts.append(e['timestamp'])
        if e.get('type')!='assistant': continue
        m=e['message']; per[m['id']]=m.get('usage',{})
        for c in m.get('content') or []:
            if c['type']=='tool_use':
                tools+=1
                if c['name']=='SubagentHandback': done=True
                cmd=c['input'].get('command','') if c['name']=='Bash' else ''
                if re.search(r'\bgradle\b',cmd):
                    gr+=1; pit+='pitest' in cmd; jac+='jacoco' in cmd
    if not done: continue
    u=list(per.values()); f=lambda x: datetime.datetime.fromisoformat(x.replace('Z','+00:00'))
    out[k]={'output_tokens':sum(x.get('output_tokens',0) for x in u),
            'input_tokens':sum(x.get('input_tokens',0)+x.get('cache_creation_input_tokens',0)+x.get('cache_read_input_tokens',0) for x in u),
            'tool_calls':tools,'gradle_calls':gr,'pitest_calls':pit,'jacoco_calls':jac,'minutes':round((f(ts[-1])-f(ts[0])).total_seconds()/60,1)}
json.dump(out,open(M+'/usage.json','w'),indent=1); 
for k,v in sorted(out.items()): print(k,v)
