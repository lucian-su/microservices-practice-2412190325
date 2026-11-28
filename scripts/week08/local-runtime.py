#!/usr/bin/env python3
"""Optional verification runtime. Real Java services + Nacos + shared H2 TCP.
Needs Java25, NACOS_HOME (3.2.4), H2_JAR, and jars built with -Plocal-demo.
All data is isolated under .week08-local; never touches Docker/MySQL volumes.
"""
import json, os, pathlib, signal, subprocess, sys, time, urllib.request, shutil
ROOT=pathlib.Path(__file__).resolve().parents[2]; STATE=ROOT/'.week08-local';STATE.mkdir(exist_ok=True)
CONFIG=STATE/'config.json'
if CONFIG.exists():config=json.loads(CONFIG.read_text())
else:
    config={'java':str(pathlib.Path(os.environ['JAVA_HOME'])/'bin/java'),'nacos':os.environ['NACOS_HOME'],'h2':os.environ['H2_JAR']}
    CONFIG.write_text(json.dumps(config))
J=config['java']
services={'member-service':('services/member-service',8091,'members','member-a','BOARDGAME_GROUP'),
'member-service-2':('services/member-service',8094,'members','member-b','BOARDGAME_GROUP'),
'activity-service':('services/activity-service',8092,'activities','activity-a','BOARDGAME_GROUP'),
'registration-service':('services/registration-service',8093,'registrations','registration-a','BOARDGAME_GROUP'),
'user-service':('course-practice/week-08/user-service',18081,'students','user-a','COURSE_GROUP'),
'catalog-service':('course-practice/week-08/catalog-service',18082,'courses','catalog-a','COURSE_GROUP'),
'enrollment-service':('course-practice/week-08/enrollment-service',18083,'enrollments','enrollment-a','COURSE_GROUP')}
def alive(pid):
    try:
        os.kill(pid,0)
        stat=pathlib.Path('/proc')/str(pid)/'stat'
        return not (stat.exists() and stat.read_text().split(') ',1)[1].startswith('Z'))
    except ProcessLookupError:return False
def launch(name,cmd,env=None):
    pidfile=STATE/(name+'.pid')
    if pidfile.exists() and alive(int(pidfile.read_text())):return
    with open(STATE/(name+'.log'),'a') as log:
        child=subprocess.Popen(cmd,stdout=log,stderr=subprocess.STDOUT,env=env,start_new_session=True)
    pidfile.write_text(str(child.pid))
def wait(port,path='/actuator/health'):
    for _ in range(120):
        try:
            with urllib.request.urlopen('http://127.0.0.1:'+str(port)+path,timeout=2) as response:
                if response.status==200:return
        except Exception:pass
        time.sleep(1)
    raise RuntimeError('Readiness timeout port '+str(port)+'; see '+str(STATE))
def stop(name):
    p=STATE/(name+'.pid')
    if p.exists():
        pid=int(p.read_text())
        try:os.kill(pid,signal.SIGTERM)
        except ProcessLookupError:pass
        for _ in range(50):
            if not alive(pid):break
            time.sleep(.1)
        else:
            try:os.kill(pid,signal.SIGKILL)
            except ProcessLookupError:pass
        p.unlink()
def start(name):
    base,port,db,identity,group=services[name]
    jars=list((ROOT/base/'target').glob('*.jar'));assert len(jars)==1,jars
    env=os.environ.copy();env.update(SERVER_PORT=str(port),INSTANCE_ID=identity,NACOS_GROUP=group,NACOS_SERVER_ADDR='127.0.0.1:8848',NACOS_USERNAME='',NACOS_PASSWORD='',DB_URL='jdbc:h2:tcp://127.0.0.1:19092/./'+db+';MODE=MySQL;DB_CLOSE_DELAY=-1',DB_USER='sa',DB_PASSWORD='')
    launch(name,[J,'-Xms32m','-Xmx192m','-jar',str(jars[0]),'--server.port='+str(port),'--spring.datasource.driver-class-name=org.h2.Driver','--spring.jpa.hibernate.ddl-auto=update'],env)
action=sys.argv[1]
if action=='up':
    source=pathlib.Path(config['nacos']);home=STATE/'nacos-home';home.mkdir(exist_ok=True)
    for name in ['plugins','target']:
        if not (home/name).exists():(home/name).symlink_to(source/name,target_is_directory=True)
    if not (home/'conf').exists():shutil.copytree(source/'conf',home/'conf')
    launch('nacos',[J,'-Xms128m','-Xmx256m','--add-opens=java.base/java.lang=ALL-UNNAMED','--add-opens=java.base/java.lang.reflect=ALL-UNNAMED','--add-opens=java.base/java.util=ALL-UNNAMED','-Dnacos.standalone=true','-Dnacos.deployment.type=merged','-Dloader.path='+str(home/'plugins'),'-Dnacos.home='+str(home),'-jar',str(home/'target/nacos-server.jar'),'--spring.config.additional-location=file:'+str(home/'conf')+'/','--logging.config='+str(home/'conf/nacos-logback.xml'),'--nacos.console.port=18080','--nacos.core.auth.enabled=false','--nacos.core.auth.admin.enabled=false','--nacos.core.auth.console.enabled=false','--nacos.core.auth.server.identity.key=local','--nacos.core.auth.server.identity.value=local'])
    wait(8848,'/nacos/v3/admin/core/state/readiness')
    launch('h2',[J,'-cp',config['h2'],'org.h2.tools.Server','-tcp','-tcpPort','19092','-ifNotExists','-baseDir',str(STATE)])
    time.sleep(2)
    for name in services:start(name)
    for _,port,*_ in services.values():wait(port)
    print('READY: Nacos, shared H2 TCP, 7 real Java service processes',flush=True)
elif action=='start':
    for name in sys.argv[2:]:start(name)
elif action=='stop':
    for name in sys.argv[2:]:stop(name)
elif action=='down':
    for name in [*services,'h2','nacos']:stop(name)
else:raise SystemExit('Use up | start names... | stop names... | down')
