import json,sys
from pathlib import Path
def metric(p,n,k):
    return json.loads(Path(p).read_text())["metrics"][n]["values"][k]
a,b=sys.argv[1:3]
if 'search' in a:
    x,y=[metric(p,'http_req_duration','p(95)') for p in (a,b)]
    print(f"p95 baseline={x:.3f}ms optimized={y:.3f}ms reduction={(x-y)/x*100:.2f}%" if x else "No baseline latency")
else:
    x,y=[metric(p,'confirmed_orders','rate') for p in (a,b)]
    print(f"confirmed orders/s baseline={x:.3f} optimized={y:.3f} ratio={y/x:.3f}x" if x else "No baseline confirmations")
