#!/usr/bin/env python3
"""Execute real Docker/API checks; preserve actual output; never generate images."""
from pathlib import Path
import contextlib,json,os,subprocess,sys,time,urllib.request,urllib.error
ROOT=Path(__file__).resolve().parents[2]
os.chdir(ROOT)
DOC=ROOT/'docs/homework/week-06'
PROOF=ROOT/'.week06-verified.json'
STATE=ROOT/'.week06-state.json'
EVIDENCE=DOC/'after-class/evidence'
CLASS=DOC/'in-class'
BASE={'member':'http://127.0.0.1:8091','activity':'http://127.0.0.1:8092','registration':'http://127.0.0.1:8093'}

def now():return time.strftime('%Y-%m-%d %H:%M:%S %z')
class Tee:
    def __init__(self,*streams):self.streams=streams
    def write(self,s):
        for x in self.streams:x.write(s);x.flush()
        return len(s)
    def flush(self):
        for x in self.streams:x.flush()
@contextlib.contextmanager
def log(path):
    path.parent.mkdir(parents=True,exist_ok=True)
    with path.open('w') as f,contextlib.redirect_stdout(Tee(sys.stdout,f)):
        print('Week06 | 2412190325 施晨煜 | '+now(),flush=True)
        yield

def run(*args):
    print('$ '+' '.join(args),flush=True)
    env=os.environ.copy();env['COMPOSE_PARALLEL_LIMIT']='1';env['BUILDKIT_PROGRESS']='plain'
    p=subprocess.Popen(args,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,errors='replace',env=env)
    for line in p.stdout:print(line,end='',flush=True)
    if p.wait():raise RuntimeError('Command failed: '+' '.join(args))

def request(service,method,path,body=None,expected=200):
    url=BASE[service]+path
    print('\n'+method+' '+url,flush=True)
    if body is not None:print('Request: '+json.dumps(body,ensure_ascii=False))
    req=urllib.request.Request(url,data=None if body is None else json.dumps(body).encode(),method=method,headers={'Content-Type':'application/json'})
    try:
        with urllib.request.urlopen(req,timeout=15) as res:code,raw=res.status,res.read().decode()
    except urllib.error.HTTPError as e:code,raw=e.code,e.read().decode()
    print('HTTP '+str(code));print(raw)
    if code!=expected:raise RuntimeError('Expected HTTP %s, got %s'%(expected,code))
    return json.loads(raw)

def wait(url):
    print('Waiting for '+url,flush=True)
    deadline=time.monotonic()+240
    while time.monotonic()<deadline:
        try:
            with urllib.request.urlopen(url,timeout=5) as r:
                if r.status==200 and json.load(r).get('status')=='UP':print('Ready: '+url);return
        except Exception:pass
        time.sleep(2)
    raise RuntimeError('Health check timed out: '+url)

def snapshot():
    rows=request('registration','GET','/api/registrations')
    activity=request('activity','GET','/api/activities/'+str(json.loads(STATE.read_text())['activityId']))
    return {'rows':sorted(rows,key=lambda r:r['id']),'activity':activity}

def smoke():
    PROOF.unlink(missing_ok=True)
    with log(EVIDENCE/'03-health.txt'):
        for service,base in BASE.items():wait(base+'/actuator/health');request(service,'GET','/actuator/health')
    with log(EVIDENCE/'04-flow.txt'):
        token=str(time.time_ns())
        m=request('member','POST','/api/members',{'memberNo':'scy'+token,'name':'施晨煜'},201)
        a=request('activity','POST','/api/activities',{'name':'Week06桌游之夜','location':'学生活动中心','startsAt':'2099-10-26T19:00:00','capacity':3},201)
        reg=request('registration','POST','/api/registrations',{'memberId':m['id'],'activityId':a['id']},201)
        saved=request('registration','GET','/api/registrations/'+str(reg['id']))
        assert saved==reg,'Registration response differs after database read'
        after=request('activity','GET','/api/activities/'+str(a['id']))
        assert after['reserved']==1,'Remote reservation was not committed'
        STATE.write_text(json.dumps({'memberId':m['id'],'activityId':a['id'],'registrationId':reg['id']}))
        print('FLOW PASSED: member validation -> activity reservation -> local registration; reserved=1.')
    with log(EVIDENCE/'05-missing.txt'):
        before=snapshot()
        request('registration','POST','/api/registrations',{'memberId':9223372036854775807,'activityId':a['id']},404)
        assert snapshot()==before,'Missing member changed local records or capacity'
        request('registration','POST','/api/registrations',{'memberId':m['id'],'activityId':9223372036854775807},404)
        assert snapshot()==before,'Missing activity changed records'
        print('MISSING RESOURCE PASSED: HTTP 404; registration rows and reserved capacity unchanged.')
    with log(EVIDENCE/'06-unavailable.txt'):
        before=snapshot()
        # Use another member to avoid hitting the duplicate rule before calling HTTP.
        other=request('member','POST','/api/members',{'memberNo':'fail'+token,'name':'故障验证成员'},201)
        try:
            run('docker','compose','-f','compose.week06.yaml','stop','member-service')
            request('registration','POST','/api/registrations',{'memberId':other['id'],'activityId':a['id']},503)
            assert snapshot()==before,'Unavailable dependency changed local data or capacity'
            print('UNAVAILABLE PASSED: HTTP 503; registration rows and reserved capacity unchanged.')
        finally:
            run('docker','compose','-f','compose.week06.yaml','start','member-service')
            wait(BASE['member']+'/actuator/health')
    with log(EVIDENCE/'07-database.txt'):
        run('docker','compose','-f','compose.week06.yaml','exec','-T','mysql','sh','-c',
            'MYSQL_PWD="$MEMBER_DB_PASSWORD" mysql -umember_app -e "SHOW DATABASES; SELECT id,member_no,name FROM members_db.members;"')
        run('docker','compose','-f','compose.week06.yaml','exec','-T','mysql','sh','-c',
            'MYSQL_PWD="$ACTIVITY_DB_PASSWORD" mysql -uactivity_app -e "SHOW DATABASES; SELECT id,name,reserved FROM activities_db.activities;"')
        run('docker','compose','-f','compose.week06.yaml','exec','-T','mysql','sh','-c',
            'MYSQL_PWD="$REGISTRATION_DB_PASSWORD" mysql -uregistration_app -e "SHOW DATABASES; SELECT id,member_id,activity_id FROM registrations_db.registrations;"')
    report='验证时间：'+now()+f'。成员 ID={m["id"]}，活动 ID={a["id"]}，报名 ID={reg["id"]}。三个健康接口 HTTP 200；跨服务报名 HTTP 201；依赖资源不存在 HTTP 404；停止成员服务后 HTTP 503，报名记录和活动名额均未变化，最后恢复成员服务。独立账号已查询各自数据库。'
    p=DOC/'index.md';s=p.read_text();start='<!-- RESULT-START -->';end='<!-- RESULT-END -->'
    p.write_text(s.split(start)[0]+start+'\n'+report+'\n'+end+s.split(end)[1])
    PROOF.write_text(json.dumps({'verifiedAt':now(),'activityId':a['id']}))
    print('\nWEEK06 SMOKE TEST PASSED. Actual results written to docs/homework/week-06/index.md.')

def main():
    action=sys.argv[1] if len(sys.argv)==2 else ''
    if action=='up':
        PROOF.unlink(missing_ok=True)
        with log(EVIDENCE/'02-compose.txt'):
            run('docker','compose','-f','compose.week06.yaml','config','--quiet')
            run('docker','compose','-f','compose.week06.yaml','up','-d','--build')
            for base in BASE.values():wait(base+'/actuator/health')
            run('docker','compose','-f','compose.week06.yaml','ps')
    elif action=='smoke':smoke()
    elif action=='class-up':
        with log(CLASS/'evidence/11-run.txt'):
            run('docker','compose','-f',str(CLASS/'compose.yaml'),'up','-d','--build')
            wait('http://127.0.0.1:8192/actuator/health')
            run('docker','compose','-f',str(CLASS/'compose.yaml'),'ps')
            BASE['class']='http://127.0.0.1:8192'
            request('class','GET','/actuator/health');request('class','GET','/api/courses')
            print('CLASSROOM SERVICE CHECK PASSED')
    else:raise RuntimeError('Usage: verify.py class-up|up|smoke')
if __name__=='__main__':
    try:main()
    except Exception as e:print('\nFAILED: '+str(e),file=sys.stderr);sys.exit(1)
