import http from 'k6/http';
import {check} from 'k6';
export const options={vus:Number(__ENV.VUS||10),duration:__ENV.DURATION||'30s',summaryTrendStats:['avg','med','p(90)','p(95)','p(99)','max'],thresholds:{http_req_failed:['rate<0.01']}};
const base=__ENV.BASE_URL||'http://localhost:8080';
export default function(){const q=['','studio','canvas','classic','camera','cotton'][__ITER%6];const r=http.get(base+'/api/products?q='+q+'&size=12');check(r,{'catalog responds':x=>x.status===200});}
export function handleSummary(data){return {'stdout':JSON.stringify(data.metrics,null,2),'benchmarks/results/search-'+(__ENV.RUN||'untitled')+'.json':JSON.stringify(data,null,2)}}
