export type Session={accessToken:string;refreshToken:string;role:string;userId:string}
let session:Session|null=null;try{session=JSON.parse(sessionStorage.getItem('ss-session')||'null')}catch{}
let refreshInFlight:Promise<void>|null=null
export const getSession=()=>session;
export function setSession(s:Session|null){session=s;if(s)sessionStorage.setItem('ss-session',JSON.stringify(s));else sessionStorage.removeItem('ss-session');window.dispatchEvent(new Event('ss-auth'))}
async function refresh(){if(!session)throw Error('Please sign in');const r=await fetch('/api/auth/refresh',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({refreshToken:session.refreshToken})});if(!r.ok){setSession(null);throw Error('Session expired. Please sign in.')}setSession(await r.json())}
export async function api<T=unknown>(path:string,opts:RequestInit={},retry=true):Promise<T>{
 const headers=new Headers(opts.headers);headers.set('Content-Type','application/json');if(session)headers.set('Authorization','Bearer '+session.accessToken);
 const r=await fetch('/api'+path,{...opts,headers});
 if(r.status===401&&session&&retry&&!path.startsWith('/auth/')){if(!refreshInFlight)refreshInFlight=refresh().finally(()=>refreshInFlight=null);await refreshInFlight;return api<T>(path,opts,false)}
 if(!r.ok){let msg='Request failed ('+r.status+')';try{const x=await r.json();msg=x.error||x.message||msg}catch{}throw Error(msg)}
 const raw=await r.text();return (raw?JSON.parse(raw):undefined) as T
}
export const body=(method:string,data?:unknown):RequestInit=>({method,...(data===undefined?{}:{body:JSON.stringify(data)})})
