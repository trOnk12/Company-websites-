import subprocess, os
from playwright.sync_api import sync_playwright
FPS=30
with sync_playwright() as p:
    b=p.chromium.launch(executable_path='/opt/pw-browsers/chromium-1243/chrome-linux64/chrome')
    pg=b.new_page(viewport={"width":1280,"height":720})
    pg.goto("file:///home/claude/anim/scene.html"); pg.evaluate("document.fonts.ready"); pg.wait_for_timeout(400)
    durs=pg.evaluate("SCENES.map(s=>s.dur)")
    files=[]
    for i,d in enumerate(durs):
        n=int(round(d*FPS)); tmp=f"part{i}.tmp.mp4"; out=f"part{i}.mp4"
        fade=f"fade=t=in:st=0:d=0.25,fade=t=out:st={d-0.3:.2f}:d=0.3" if 0<i<len(durs)-1 else (f"fade=t=out:st={d-0.3:.2f}:d=0.3" if i==0 else "fade=t=in:st=0:d=0.25")
        ff=subprocess.Popen(["ffmpeg","-y","-loglevel","error","-f","image2pipe","-framerate",str(FPS),"-c:v","mjpeg","-i","-","-vf",f"{fade},format=yuv420p","-c:v","libx264","-crf","20","-preset","veryfast","-pix_fmt","yuv420p","-movflags","+faststart",tmp],stdin=subprocess.PIPE)
        for f in range(n):
            pg.evaluate(f"render({i},{f/FPS})")
            ff.stdin.write(pg.screenshot(type="jpeg",quality=92))
        ff.stdin.close(); assert ff.wait()==0
        os.replace(tmp,out); files.append(out); print("scene",i,n,"frames")
    b.close()
open("list.txt","w").write("".join(f"file '{f}'\n" for f in files))
subprocess.check_call(["ffmpeg","-y","-loglevel","error","-f","concat","-safe","0","-i","list.txt","-c","copy","-movflags","+faststart","automatyzacje-w-akcji.mp4"])
