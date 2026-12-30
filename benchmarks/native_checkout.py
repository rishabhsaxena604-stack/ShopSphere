#!/usr/bin/env python3
"""Measure end-to-end order confirmation throughput on a real stack. Use only a disposable sandbox."""
import argparse, concurrent.futures, json, statistics, time, urllib.request, uuid
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--auth',required=True);p.add_argument('--order',required=True);p.add_argument('--count',type=int,default=30);p.add_argument('--workers',type=int,default=10);p.add_argument('--out',required=True)
a=p.parse_args()
def call(base,path,method='GET',data=None,token=None,key=None):
    h={'Content-Type':'application/json'}
    if token:h['Authorization']='Bearer '+token
    if key:h['Idempotency-Key']=key
    with urllib.request.urlopen(urllib.request.Request(base.rstrip('/')+'/api'+path,data=json.dumps(data).encode() if data else None,headers=h,method=method),timeout=20) as r:return json.loads(r.read())
tokens=[]
for i in range(a.workers):tokens.append(call(a.auth,'/auth/register','POST',{'email':str(uuid.uuid4())+'@example.test','password':'BenchPass123!','name':'Benchmark user'})['accessToken'])
product='10000000-0000-0000-0000-000000000001'
def order(i):
    token=tokens[i%len(tokens)];started=time.perf_counter()
    try:
        response=call(a.order,'/orders','POST',{'items':[{'productId':product,'quantity':1}],'address':'Benchmark address','paymentMode':'SANDBOX_SUCCESS'},token,str(uuid.uuid4()))
        while time.perf_counter()-started<45:
            status=call(a.order,'/orders/'+response['id'],token=token)['order']['status']
            if status in ('CONFIRMED','CANCELLED'):return {'status':status,'seconds':time.perf_counter()-started}
            time.sleep(.4)
        return {'status':'TIMEOUT','seconds':time.perf_counter()-started}
    except Exception as e:return {'status':'ERROR','error':str(e),'seconds':time.perf_counter()-started}
# Warmup outside measured interval.
warm=order(0);assert warm['status']=='CONFIRMED',warm
started=time.perf_counter()
with concurrent.futures.ThreadPoolExecutor(max_workers=a.workers) as ex:results=list(ex.map(order,range(a.count)))
elapsed=time.perf_counter()-started;confirmed=[r['seconds'] for r in results if r['status']=='CONFIRMED'];ordered=sorted(confirmed)
report={'method':'Real HTTP to order service; real Kafka saga; real PostgreSQL and Redis; gateway bypassed','orders':a.count,'concurrency':a.workers,'confirmed':len(confirmed),'failed':a.count-len(confirmed),'elapsed_s':round(elapsed,3),'confirmed_per_s':round(len(confirmed)/elapsed,3),'median_terminal_ms':round(statistics.median(confirmed)*1000,3) if confirmed else None,'p95_terminal_ms':round(ordered[int(.95*(len(ordered)-1))]*1000,3) if confirmed else None,'individual':results}
Path(a.out).parent.mkdir(parents=True,exist_ok=True);Path(a.out).write_text(json.dumps(report,indent=2));print(json.dumps({k:v for k,v in report.items() if k!='individual'},indent=2))
assert report['failed']==0,report
