#!/bin/bash
# fixcheck.sh <V run>: does the suite fail once the real increment bug is fixed? (killed = it locks the bug in)
M=$(cd "$(dirname "$0")" && pwd); R=$1
r=$(BUGS_JSON=$M/bugs/fix.json $M/bugs/check-bugs.sh $M/base-V $M/runs/$R/proj/src/test/kotlin FIX)
echo "$R $r" >> $M/results/fixcheck.txt
