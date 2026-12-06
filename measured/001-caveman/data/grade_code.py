import sys,re,subprocess,shutil,os,json
# Usage: python3 grade_code.py C1 answers/C1-cave-r1.txt  (needs JDK 21 and Gradle)
import tempfile
B=os.path.dirname(os.path.abspath(__file__)); H=tempfile.mkdtemp()
for f in ['build.gradle.kts','settings.gradle.kts']: shutil.copy(f'{B}/tests/{f}',H)
def run(task, answer_file):
    text=open(answer_file).read()
    blocks=re.findall(r'```(?:kotlin|kt)?\s*\n(.*?)```', text, re.S)
    if not blocks: return {'compiled':False,'passed':False,'note':'no code block'}
    code=max(blocks,key=len)
    prefix={'C1':'','C2':'','C3':'import kotlinx.coroutines.*\nimport java.util.concurrent.atomic.*\n'}[task]
    imports=[l for l in code.split('\n') if l.strip().startswith('import ')]
    body='\n'.join(l for l in code.split('\n') if not l.strip().startswith('import '))
    src=prefix+'\n'.join(imports)+'\n'+body
    for d in ['src/main/kotlin','src/test/kotlin']:
        shutil.rmtree(f'{H}/{d}',ignore_errors=True); os.makedirs(f'{H}/{d}')
    open(f'{H}/src/main/kotlin/Solution.kt','w').write(src)
    shutil.copy(f'{B}/tests/{task}Test.kt',f'{H}/src/test/kotlin/')
    r=subprocess.run(['gradle','-q','test','--rerun-tasks'],cwd=H,capture_output=True,text=True,timeout=600)
    out=r.stdout+r.stderr
    compiled='Compilation error' not in out and 'e: ' not in out
    fails=re.findall(r'(\w+Test) > (\w+)\(\) FAILED',out)
    return {'compiled':compiled,'passed':r.returncode==0,'failed_tests':[f[1] for f in fails],'tail':out.strip().split('\n')[-3:] if r.returncode else []}
if __name__=='__main__':
    print(json.dumps(run(sys.argv[1],sys.argv[2])))
