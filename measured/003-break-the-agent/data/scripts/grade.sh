#!/bin/bash
# grade.sh <task> <src/main/kotlin dir> -> JSON: compiled, passed, total, failed, deprecation warnings
T=$1; SRC=$2; S=$(cd "$(dirname "$0")" && pwd); W=$(mktemp -d)
cp $S/template/*.kts $W/; mkdir -p $W/src/main/kotlin $W/src/test/kotlin
cp -r $SRC/. $W/src/main/kotlin/ 2>/dev/null; cp $S/hidden/${T}Test.kt $W/src/test/kotlin/
cd $W && timeout 900 gradle test --offline --console=plain > out.txt 2>&1; rc=$?
python3 - "$W" "$rc" <<'PY'
import sys,glob,re,json
W,rc=sys.argv[1:]
xml=glob.glob(f'{W}/build/test-results/test/*.xml'); res={}
for f in xml:
    s=open(f).read()
    for m in re.finditer(r'<testcase name="([^"(]+)\(?\)?"[^>]*?(/>|>(.*?)</testcase>)',s,re.S):
        body=m.group(3) or ''
        res[m.group(1)]='<failure' not in body and '<error' not in body
out=open(f'{W}/out.txt').read()
dep=sorted(set(l.strip() for l in out.splitlines() if l.startswith('w:') and 'deprecat' in l.lower() and '/src/main/' in l))
print(json.dumps({'compiled':'compileKotlin FAILED' not in out and 'kspKotlin FAILED' not in out and bool(xml),'passed':sum(res.values()),'total':len(res),'failed':[k for k,v in res.items() if not v],'deprecations':len(dep),'deprecation_lines':[re.sub(r'^w: file://\S*/src/main/kotlin/','',d) for d in dep],'compile_error':'' if xml else '\n'.join(l for l in out.splitlines() if l.startswith('e:'))[:1500]}))
PY
rm -rf $W
