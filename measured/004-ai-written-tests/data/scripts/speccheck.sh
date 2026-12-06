#!/bin/bash
# speccheck.sh <run> <base>: run the run's suspected-bugs tests alone against unchanged sources
M=$(cd "$(dirname "$0")" && pwd); R=$1; B=$2
W=$M/work-spec-$R; rm -rf $W; cp -r $M/$B $W; rm -rf $W/src/test; mkdir -p $W/src/test/kotlin
cp $M/runs/$R/proj/suspected-bugs/*.kt $W/src/test/kotlin/
(cd $W && gradle test --offline -q --continue > $M/results/spec-$R.log 2>&1)
python3 - $W $R $M <<'P'
import sys,glob,xml.etree.ElementTree as ET,json
W,R,M=sys.argv[1:]
out=[]
for f in glob.glob(W+'/build/test-results/test/*.xml'):
  for tc in ET.parse(f).getroot().iter('testcase'):
    out.append({"test":tc.get('classname').split('.')[-1]+"."+tc.get('name'),"fails":tc.find('failure') is not None or tc.find('error') is not None})
json.dump(out,open(f"{M}/results/spec-{R}.json","w"),indent=1)
print(R,sum(o['fails'] for o in out),"/",len(out),"fail")
P
