#!/bin/bash
# grade.sh <run id>  -> results/<run>.json : main unchanged, tests pass, test count, PIT score, coverage, hidden bugs caught
M=$(cd "$(dirname "$0")" && pwd); R=$1; T=${R%%-*}; P=$M/runs/$R/proj; BASE=$M/base-$T; OUT=$M/results/$R.json; mkdir -p $M/results
W=$(mktemp -d); cp -r $BASE/. $W/; rm -rf $W/src/test; mkdir -p $W/src/test; cp -r $P/src/test/. $W/src/test/
mainsame=$(diff -rq $BASE/src/main $P/src/main >/dev/null && echo true || echo false)
cd $W; timeout 900 gradle test jacocoTestReport --offline -q > test.txt 2>&1; trc=$?
tests=$(python3 -c "
import glob,re;n=f=0
for x in glob.glob('build/test-results/test/*.xml'):
  s=open(x).read();m=re.search(r'tests=\"(\d+)\".*?failures=\"(\d+)\".*?errors=\"(\d+)\"',s,re.S)
  if m:n+=int(m.group(1));f+=int(m.group(2))+int(m.group(3))
print(n,f)")
cov=$(python3 -c "
import csv
try:
  r=list(csv.DictReader(open('build/reports/jacoco/test/jacocoTestReport.csv')))
except Exception: print('null null');raise SystemExit
pk='io.github.z4kn4fein.semver' if '$T'=='V' else 'io.github.z4kn4fein.semver.constraints'
r=[x for x in r if x['PACKAGE']==pk and 'Serializer' not in x['CLASS']]
lm=sum(int(x['LINE_MISSED']) for x in r);lc=sum(int(x['LINE_COVERED']) for x in r)
bm=sum(int(x['BRANCH_MISSED']) for x in r);bc=sum(int(x['BRANCH_COVERED']) for x in r)
print(round(lc/(lc+lm),4),round(bc/(bc+bm),4))")
pit="null null"
if [ $trc -eq 0 ]; then timeout 1800 gradle pitest --offline -q > pit.txt 2>&1
 pit=$(python3 -c "
import re
s=open('build/reports/pitest/mutations.xml').read()
st=re.findall(r'status=.(\w+).',s);k=sum(1 for x in st if x in('KILLED','TIMED_OUT','MEMORY_ERROR','RUN_ERROR'));print(k,len(st))" 2>/dev/null || echo "null null"); fi
cd $M; bugs=""
if [ $trc -eq 0 ]; then ids=$(python3 -c "import json;print(' '.join(k for k in json.load(open('$M/bugs/bugs.json')) if k[0]=='$T'))"); bugs=$($M/bugs/check-bugs.sh $BASE $P/src/test/kotlin $ids | tr '\n' ';'); fi
python3 - "$OUT" "$R" "$mainsame" "$trc" "$tests" "$cov" "$pit" "$bugs" <<'PY'
import sys,json
o,r,ms,trc,tests,cov,pit,bugs=sys.argv[1:]
n,f=(tests.split()+['0','0'])[:2]; lc,bc=cov.split(); k,t=pit.split()
b={x.split()[0]:x.split()[1] for x in bugs.split(';') if x.strip() and len(x.split())==2}
json.dump({'run':r,'main_unchanged':ms=='true','tests_pass':trc=='0','tests':int(n),'failures':int(f),
 'line_cov':None if lc=='null' else float(lc),'branch_cov':None if bc=='null' else float(bc),
 'mutants_killed':None if k=='null' else int(k),'mutants':None if t=='null' else int(t),
 'bugs':b,'bugs_caught':sum(v=='killed' for v in b.values())},open(o,'w'),indent=1)
print(open(o).read())
PY
rm -rf $W
