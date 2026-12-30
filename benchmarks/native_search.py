#!/usr/bin/env python3
"""Compare two real catalog instances, same DB/seed. No HTTP mocks or synthetic timings."""
import argparse, concurrent.futures, json, random, statistics, time, urllib.parse, urllib.request
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('--baseline',required=True);p.add_argument('--cached',required=True)
p.add_argument('--rounds',type=int,default=5);p.add_argument('--requests',type=int,default=60);p.add_argument('--workers',type=int,default=4);p.add_argument('--out',required=True)
a=p.parse_args()
queries=['studio','canvas','classic','camera','cotton','everyday']
def request(base,i):
    query=urllib.parse.urlencode({'q':queries[i%len(queries)],'size':12})
    start=time.perf_counter()
    with urllib.request.urlopen(base.rstrip('/')+'/api/products?'+query,timeout=20) as r:
        payload=json.loads(r.read())
        assert r.status==200 and isinstance(payload,list) and payload
    return (time.perf_counter()-start)*1000
def run(base):
    with concurrent.futures.ThreadPoolExecutor(max_workers=a.workers) as ex:
        return list(ex.map(lambda i:request(base,i),range(a.requests)))
def stats(values):
    ordered=sorted(values)
    return {'count':len(values),'median_ms':round(statistics.median(values),3),'p95_ms':round(ordered[int(.95*(len(ordered)-1))],3),'mean_ms':round(statistics.mean(values),3)}
for base in (a.baseline,a.cached):
    for i in range(12):request(base,i)
samples={'baseline':[],'cached':[]}
for round_id in range(a.rounds):
    arms=[('baseline',a.baseline),('cached',a.cached)]
    if round_id%2:arms.reverse()
    for name,url in arms:samples[name].extend(run(url))
report={'method':'Real HTTP; warmed repeated search terms; same database; alternating arms; no gateway','rounds':a.rounds,'requests_per_round':a.requests,'concurrency':a.workers,'baseline':stats(samples['baseline']),'cached':stats(samples['cached']),'samples_ms':samples}
report['p95_reduction_pct']=round(100*(1-report['cached']['p95_ms']/report['baseline']['p95_ms']),2)
Path(a.out).parent.mkdir(parents=True,exist_ok=True);Path(a.out).write_text(json.dumps(report,indent=2));print(json.dumps({k:v for k,v in report.items() if k!='samples_ms'},indent=2))
