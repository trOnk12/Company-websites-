#!/bin/bash
# check-bugs.sh <base dir> <test file(s) dir> <bug ids...>: prints "id killed|survived|compile-error|green-on-original"
M=$(cd "$(dirname "$0")/.." && pwd); BASE=$1; TESTS=$2; shift 2
W=$(mktemp -d); cp -r $BASE/. $W/; rm -rf $W/src/test/kotlin; mkdir -p $W/src/test/kotlin; cp -r $TESTS/. $W/src/test/kotlin/
cd $W; timeout 600 gradle test --offline -q > /dev/null 2>&1 || { echo "original FAILED"; rm -rf $W; exit 1; }
for id in "$@"; do
  rm -rf $W/src/main; cp -r $BASE/src/main $W/src/main
  python3 - "${BUGS_JSON:-$M/bugs/bugs.json}" "$id" "$W" <<'PY'
import json,sys
b=json.load(open(sys.argv[1]))[sys.argv[2]]; p=sys.argv[3]+'/src/main/kotlin/io/github/z4kn4fein/semver/'+b[0]
s=open(p).read(); assert s.count(b[1])==1; open(p,'w').write(s.replace(b[1],b[2]))
PY
  timeout 600 gradle test --offline -q > out.txt 2>&1; rc=$?
  if grep -q "compileKotlin FAILED" out.txt; then echo "$id compile-error"; elif [ $rc -ne 0 ]; then echo "$id killed"; else echo "$id survived"; fi
done
rm -rf $W
