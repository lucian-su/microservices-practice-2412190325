#!/usr/bin/env python3
"""Real HTTP E2E. Default: Docker Compose. --local: native Java verification."""
import argparse, datetime, json, os, pathlib, subprocess, sys, time, urllib.request, urllib.error, uuid
ROOT=pathlib.Path(__file__).resolve().parents[2]
os.environ['COMPOSE_FILE']=str(ROOT/'compose.report.yaml')
p=argparse.ArgumentParser();p.add_argument('--local',action='store_true');args=p.parse_args()
if args.local: p.error('Report verification requires Docker Compose')
OUT=ROOT/'docs/report/evidence';OUT.mkdir(parents=True,exist_ok=True)
run='w08-'+uuid.uuid4().hex[:10]
def emit(message): print(message,flush=True)
def request(port,path,body=None,expected=200,trace=None):
    headers={'Content-Type':'application/json','X-Request-Id':trace or run}
    req=urllib.request.Request('http://127.0.0.1:'+str(port)+path, data=None if body is None else json.dumps(body).encode(),headers=headers)
    try:
        with urllib.request.urlopen(req,timeout=12) as res: status=res.status;raw=res.read().decode();response_headers=dict(res.headers)
    except urllib.error.HTTPError as ex: status=ex.code;raw=ex.read().decode();response_headers=dict(ex.headers)
    result=json.loads(raw) if raw else None
    if expected is not None: assert status==expected,(status,expected,result)
    return status,result,response_headers
services=['member-service','member-service-2']
restoring=set()
def control(action,names):
    if action=='stop':restoring.update(names)
    if args.local:
        subprocess.run([sys.executable,str(ROOT/'scripts/week08/local-runtime.py'),action,*names],check=True)
    else:subprocess.run(['docker','compose',action,*names],cwd=ROOT,check=True,stdout=subprocess.DEVNULL)
    if action=='start':restoring.difference_update(names)
def logs():
    if args.local:return (ROOT/'.week08-local/registration-service.log').read_text(errors='replace')
    return subprocess.check_output(['docker','compose','logs','--no-color','registration-service'],cwd=ROOT,text=True)
def ready(port):
    for _ in range(120):
        try:
            if request(port,'/actuator/health')[1]['status']=='UP':return
        except Exception:pass
        time.sleep(1)
    raise RuntimeError('Service not ready on '+str(port))
report={'run':run,'runtime':'Java25 + Nacos3.2.4 + shared H2 TCP' if args.local else 'Docker Compose + Nacos + MySQL','started':datetime.datetime.now().astimezone().isoformat()}
try:
    emit('Week08 / 2412190325 / Shi Chenyu / '+report['runtime'])
    for port in [8081,8084,8082,8083]:ready(port)
    emit('HEALTH: four service processes UP')
    activity=request(8082,'/api/activities',{'name':run,'location':'Boardgame room','startsAt':(datetime.datetime.now()+datetime.timedelta(days=7)).isoformat(timespec='seconds'),'capacity':30},201)[1]
    aid=activity['id'];records=[];traces=[]
    for i in range(8):
        mid=request(8081,'/api/members',{'memberNo':run+'-'+str(i),'name':'E2E '+str(i)},201)[1]['id']
        trace=run+'-lb-'+str(i);traces.append(trace)
        result=request(8083,'/api/registrations',{'memberId':mid,'activityId':aid},201,trace)[1];records.append(result)
        emit('REGISTER HTTP 201 member='+str(mid)+' reservation='+str(result['reservationId'])+' trace='+trace)
    log=logs();evidence=[];seen=set()
    for trace in traces:
        lines=[line for line in log.splitlines() if 'FEIGN member-service' in line and 'trace='+trace in line]
        assert len(lines)==1,('missing/duplicate caller evidence',trace,lines)
        line=lines[0];evidence.append(line)
        for identity in ['member-a','member-b']:
            if 'instance='+identity+' ' in line:seen.add(identity)
    assert seen=={'member-a','member-b'},seen
    (OUT/'02-load-balancer.log').write_text('\n'.join(evidence)+'\n')
    emit('LOAD BALANCING: actual Feign calls reached '+str(sorted(seen)))
    for line in evidence:emit(line)
    first=records[0]
    request(8083,'/api/registrations',{'memberId':first['memberId'],'activityId':aid},409)
    assert request(8082,'/api/activities/'+str(aid))[1]['reserved']==8
    # A remote retry with the SAME key returns the existing reservation.
    retry=request(8082,'/api/activities/'+str(aid)+'/reservations',{'requestKey':str(aid)+':'+str(first['memberId'])})[1]
    assert retry['reservationId']==first['reservationId']
    assert request(8082,'/api/activities/'+str(aid))[1]['reserved']==8
    emit('DUPLICATE HTTP 409; same reservation key reuses ID; reserved remains 8')
    unknown=9223372036854775807
    request(8083,'/api/registrations',{'memberId':unknown,'activityId':aid},404)
    extra=request(8081,'/api/members',{'memberNo':run+'-fault','name':'Fault probe'},201)[1]['id']
    before=len(request(8083,'/api/registrations')[1])
    control('stop',services)
    for _ in range(5):
        status,body,_=request(8083,'/api/registrations',{'memberId':extra,'activityId':aid},503)
        assert body['status']==503
        emit('MEMBER DOWN HTTP 503 '+json.dumps(body,ensure_ascii=False))
    assert len(request(8083,'/api/registrations')[1])==before
    assert request(8082,'/api/activities/'+str(aid))[1]['reserved']==8
    emit('FAILURE CHECK: local registration count unchanged; no remote seat occupied')
    control('start',services)
    ready(8081);ready(8084)
    for _ in range(90):
        status,body,_=request(8083,'/api/registrations',{'memberId':extra,'activityId':aid},None)
        if status==201:break
        assert status==503,(status,body);time.sleep(1)
    assert status==201,(status,body)
    emit('RECOVERY HTTP 201 '+json.dumps(body,ensure_ascii=False))
    # A write dependency failure must carry an uncertainty warning.
    extra2=request(8081,'/api/members',{'memberNo':run+'-write','name':'Write fault'},201)[1]['id']
    before=len(request(8083,'/api/registrations')[1]);control('stop',['activity-service'])
    status,body,_=request(8083,'/api/registrations',{'memberId':extra2,'activityId':aid},503)
    assert '结果可能未知' in body['message']
    assert len(request(8083,'/api/registrations')[1])==before
    emit('ACTIVITY DOWN HTTP 503 '+json.dumps(body,ensure_ascii=False))
    control('start',['activity-service']);ready(8082)
    report.update(passed=True,instances=sorted(seen),registrations=8,duplicate=409,member_down=503,recovery=201,activity_down=503)
    emit('E2E PASS: Feign / both instances / duplicate / outage / recovery / uncertain write')
finally:
    if restoring:control('start',sorted(restoring))
    (OUT/'result.json').write_text(json.dumps(report,indent=2,ensure_ascii=False)+'\n')
