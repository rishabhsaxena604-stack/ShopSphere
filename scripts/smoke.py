#!/usr/bin/env python3
"""Real API smoke test; requires a running isolated Compose stack."""
import json, os, time, uuid, urllib.request, urllib.error
BASE=os.getenv("BASE_URL","http://localhost:8080")+"/api"
def call(path,method="GET",data=None,token=None,key=None,expected=(200,)):
    headers={"Content-Type":"application/json"}
    if token: headers["Authorization"]="Bearer "+token
    if key: headers["Idempotency-Key"]=key
    req=urllib.request.Request(BASE+path,data=json.dumps(data).encode() if data is not None else None,headers=headers,method=method)
    try:
        with urllib.request.urlopen(req,timeout=15) as r: status,raw=r.status,r.read()
    except urllib.error.HTTPError as e: status,raw=e.code,e.read()
    assert status in expected,(path,status,raw)
    return json.loads(raw) if raw else None
for i in range(90):
    try:
        products=call("/products"); assert products;break
    except Exception:
        time.sleep(3)
else: raise RuntimeError("Catalog never became ready")
product=products[0]["id"]
email=f"smoke-{uuid.uuid4()}@example.test"
creds={"email":email,"password":"TestPass123!","name":"Smoke test"}
for _ in range(60):
    try:
        account=call("/auth/register","POST",creds);break
    except Exception:
        time.sleep(2)
else: raise RuntimeError("Auth never became ready")
token=account["accessToken"]
token=call("/auth/login","POST",{"email":email,"password":creds["password"]})["accessToken"]
call("/admin/analytics",token=token,expected=(403,))
call("/users/addresses","POST",{"label":"Home","line":"Test street","city":"Pune","postalCode":"411001"},token)
call("/wishlist/"+product,"PUT",token=token)
assert call("/wishlist",token=token)[0]["product_id"]==product
call("/cart","PUT",{"productId":product,"quantity":1},token)
assert call("/cart",token=token)[0]["quantity"]==1
def checkout(mode,expected):
    payload={"items":[{"productId":product,"quantity":1}],"address":"Test address Pune 411001","paymentMode":mode}
    key=str(uuid.uuid4())
    order=call("/orders","POST",payload,token,key)
    again=call("/orders","POST",payload,token,key)
    assert order["id"]==again["id"]
    call("/orders","POST",{**payload,"address":"Different delivery address"},token,key,expected=(409,))
    for _ in range(60):
        result=call("/orders/"+order["id"],token=token)["order"]
        if result["status"] in ("CONFIRMED","CANCELLED"):
            assert result["status"]==expected,result
            return order["id"]
        time.sleep(1)
    raise AssertionError("Saga timeout")
checkout("SANDBOX_SUCCESS","CONFIRMED")
checkout("SANDBOX_FAIL","CANCELLED")
call("/products/"+product+"/reviews","POST",{"rating":5,"comment":"Smoke test review"},token)
assert call("/products/"+product+"/reviews")
call("/cart","DELETE",token=token)
assert not call("/cart",token=token)
refreshed=call("/auth/refresh","POST",{"refreshToken":account["refreshToken"]})
assert refreshed["accessToken"]
print("PASS: registration, login, role separation, addresses, wishlist, cart, idempotency, success/failure saga, reviews, refresh")
