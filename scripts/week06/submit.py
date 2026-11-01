#!/usr/bin/env python3
"""Stage only Week06 deliverables after real validation and screenshots exist."""
from pathlib import Path
import json,subprocess,sys
ROOT=Path(__file__).resolve().parents[2]
def git(*args,**kw):return subprocess.run(['git','--no-pager',*args],cwd=ROOT,check=True,**kw)
def main():
    if not (ROOT/'.week06-verified.json').is_file():raise RuntimeError('先执行 bash scripts/smoke-test.sh 并通过全部验证。')
    names=['12-code','12-compose','12-health','12-flow','12-missing','12-unavailable']
    for name in names:
        p=ROOT/'docs/homework/week-06/screenshots'/(name+'.png')
        if not p.is_file() or p.read_bytes()[:8]!=b'\x89PNG\r\n\x1a\n':raise RuntimeError('请保存本人实际截图：'+str(p))
    branch=subprocess.check_output(['git','branch','--show-current'],cwd=ROOT,text=True).strip()
    if branch!='main':raise RuntimeError('当前不是 main 分支，请先检查。')
    staged=subprocess.check_output(['git','diff','--cached','--name-only','-z'],cwd=ROOT)
    paths=json.loads((ROOT/'scripts/week06/changed-files.json').read_text())
    allowed=set(paths)
    for raw in staged.split(b'\0'):
        if not raw:continue
        name=raw.decode()
        if name not in allowed and not name.startswith('docs/homework/week-06/'):
            raise RuntimeError('暂存区含其他作业文件，已停止：'+name)
    # Generated logs/images belong to this week; root .env is never added.
    git('add','--',*paths,'docs/homework/week-06')
    git('diff','--cached','--check')
    git('diff','--cached','--stat')
    if subprocess.run(['git','diff','--cached','--quiet'],cwd=ROOT).returncode:
        git('commit','-m','feat: split boardgame system into week 06 microservices')
    git('push','origin','main')
if __name__=='__main__':
    try:main()
    except Exception as e:print('停止：'+str(e),file=sys.stderr);sys.exit(1)
