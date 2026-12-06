import json,sys,statistics as st
d=json.load(open(sys.argv[1]))
C=['none','tdd','sp','sploaded']; T=['T1','T2','T3','T4','T5','T6']
def runs(c,t=None): return [v for k,v in d.items() if k.split('-')[1]==c and (t is None or k.startswith(t+'-'))]
print('cond n passed/total out in sec gradle owntests skillread')
for c in C:
  r=runs(c)
  print(c,len(r),sum(x['passed'] for x in r),'/',sum(x['total'] for x in r),sum(x['output_tokens'] for x in r),sum(x['input_tokens'] for x in r),sum(x['seconds'] for x in r),sum(x['gradle_runs'] for x in r),sum(x['own_tests'] for x in r),sum(1 for x in r if x['skills_read']))
print('per task output tokens (r1+r2)')
for t in T:
  print(t,*[sum(x['output_tokens'] for x in runs(c,t)) for c in C])
print('per task seconds')
for t in T:
  print(t,*[sum(x['seconds'] for x in runs(c,t)) for c in C])
print('per task own tests')
for t in T:
  print(t,*[[x['own_tests'] for x in runs(c,t)] for c in C])
print('variance ratio max/min output within cell')
rs=[]
for t in T:
  for c in C:
    o=[x['output_tokens'] for x in runs(c,t)]
    if len(o)==2: rs.append((max(o)/min(o),t,c))
print(sorted(rs)[-5:])
print('skills read detail',{k:v['skills_read'] for k,v in d.items() if v['skills_read']})
print('thinking',{c:sum(1 for x in runs(c) if x['thinking']) for c in C})
print('uncached',{c:sum(x['uncached_input'] for x in runs(c)) for c in C})
