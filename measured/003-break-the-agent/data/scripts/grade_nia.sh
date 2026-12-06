#!/bin/bash
# grade_nia.sh <task> <workspace> -> JSON. Copies hidden tests into the workspace copy, runs module tests and an app compile.
T=$1; W=$2; S=$(cd "$(dirname "$0")" && pwd); G=$(mktemp -d)
# copy the workspace's working tree (uncommitted changes included), without build output
mkdir -p $G/w; (cd "$W" && tar cf - --exclude=./.gradle --exclude='*/build' --exclude=./build --exclude=.kotlin .) | (cd $G/w && tar xf -)
cd $G/w; P=com/google/samples/apps/nowinandroid
source $S/hidden/$T/place.sh
timeout 1700 ./gradlew --continue --console=plain $TASKS :app:compileDemoDebugKotlin > $G/out.txt 2>&1
python3 - "$G/w" "$G/out.txt" "$T" <<'PY'
import sys,glob,re,json
W,out,T=sys.argv[1:]
res={}
for f in glob.glob(f'{W}/**/build/test-results/**/*.xml',recursive=True):
    s=open(f).read(); cls=re.search(r'<testsuite name="([^"]+)"',s).group(1).split('.')[-1]
    for m in re.finditer(r'<testcase name="([^"(]+)\(?\)?"[^>]*?(/>|>(.*?)</testcase>)',s,re.S):
        b=m.group(3) or ''; res[cls+'.'+m.group(1)]='<failure' not in b and '<error' not in b
o=open(out).read()
hidden={k:v for k,v in res.items() if k.startswith(T)}
other={k:v for k,v in res.items() if not k.startswith(T)}
print(json.dumps({'hidden_passed':sum(hidden.values()),'hidden_total':len(hidden),'hidden_failed':[k for k,v in hidden.items() if not v],
 'existing_passed':sum(other.values()),'existing_total':len(other),'existing_failed':[k for k,v in other.items() if not v],
 'app_compiles':('BUILD SUCCESSFUL' in o or 'BUILD FAILED' in o) and not re.search(r"Execution failed for task ':app:",o),
 'failed_tasks':sorted(set(re.findall(r"Execution failed for task '([^']+)'",o))),
 'errors':[l for l in o.splitlines() if l.startswith('e: ')][:8]}))
PY
rm -rf $G
