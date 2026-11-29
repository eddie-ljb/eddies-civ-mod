import json,sys,zipfile,hashlib,urllib.parse,os,datetime
from q import get
from packlist import MODS,SHADERPACKS
GV="26.3"
cache={}
def proj(s):
    if s not in cache: cache[s]=get("https://api.modrinth.com/v2/project/"+s)
    return cache[s]
def best(slug,ptype):
    p=proj(slug)
    prm={"game_versions":json.dumps([GV])}
    if ptype=="mod": prm["loaders"]=json.dumps(["fabric"])
    vs=get("https://api.modrinth.com/v2/project/%s/version?"%slug+urllib.parse.urlencode(prm))
    if not vs: return None
    rank={"release":0,"beta":1,"alpha":2}
    vs.sort(key=lambda v:(rank[v["version_type"]],[-ord(c) for c in v["date_published"]]))
    return vs[0]
files={}   # pid -> entry
missing=[];log=[]
def env(p):
    m=lambda x:x if x in("required","optional","unsupported") else "required"
    return {"client":m(p["client_side"]),"server":m(p["server_side"])}
def add(slug,ptype="mod",why="",ver=None):
    p=proj(slug); pid=p["id"]
    if pid in files: return
    v=ver or best(slug,ptype)
    if not v: missing.append((slug,why)); return
    f=next((x for x in v["files"] if x["primary"]),v["files"][0])
    folder={"mod":"mods","shader":"shaderpacks","resourcepack":"resourcepacks"}[p["project_type"]]
    files[pid]={"path":f"{folder}/{f['filename']}","hashes":{"sha1":f["hashes"]["sha1"],"sha512":f["hashes"]["sha512"]},"env":env(p),"downloads":[f["url"]],"fileSize":f["size"],"_slug":p["slug"],"_ver":v["version_number"],"_why":why,"_type":v["version_type"]}
    for d in v["dependencies"]:
        if d["dependency_type"]=="required" and d.get("project_id"):
            try: dp=get("https://api.modrinth.com/v2/project/"+d["project_id"])
            except Exception as ex:
                missing.append((d["project_id"],"Abhängigkeit von %s unauflösbar: %s"%(slug,ex))); continue
            cache[dp["slug"]]=dp
            if dp["id"] in files: continue
            dv=None
            if d.get("version_id"):
                try: dv=get("https://api.modrinth.com/v2/version/"+d["version_id"])
                except: pass
            add(dp["slug"],"mod","Abhängigkeit von "+slug,dv)
        elif d["dependency_type"]=="incompatible" and d.get("project_id"): files[pid].setdefault("_incomp",[]).append(d["project_id"])
for cat,sl in MODS.items():
    for s in sl: add(s,"mod",cat)
for s in SHADERPACKS: add(s,"shader","Shader")
# eddies civ mod from GitHub release
jar="civ.jar";b=open(jar,"rb").read()
files["civ"]={"path":"mods/eddies-civ-mod-1.1.0.jar","hashes":{"sha1":hashlib.sha1(b).hexdigest(),"sha512":hashlib.sha512(b).hexdigest()},"env":{"client":"required","server":"required"},"downloads":["https://github.com/eddie-ljb/eddies-civ-mod/releases/download/v1.1.0/eddies-civ-mod-1.1.0.jar"],"fileSize":len(b),"_slug":"eddies-civ-mod","_ver":"1.1.0","_why":"Kern"}
# incompat check
ids=set(files)
for pid,e in files.items():
    for i in e.get("_incomp",[]):
        if i in ids: print("INKOMPATIBEL:",e["_slug"],"vs",files[i]["_slug"])
print("FEHLEND:",missing)
fab=get("https://api.modrinth.com/v2/project/fabric-api/version?"+urllib.parse.urlencode({"game_versions":json.dumps([GV]),"loaders":'["fabric"]'}))
json.dump({k:v for k,v in files.items()},open("resolved.json","w"),indent=1)
print(len(files),"Dateien")

# ---- mrpack schreiben ----
out="/home/user/eddies-civ-mod/modpack"
os.makedirs(out,exist_ok=True)
shader=[e for e in files.values() if e["path"].startswith("shaderpacks/")]
idx={"formatVersion":1,"game":"minecraft","versionId":"1.1.0","name":"Eddies Civ Welt",
 "summary":"Eddies Civ Mod 1.1.0 plus ~90 Dateien: Performance, Shader, neue Biome, Dungeons, Mobs, Essen, Technik, Skills, Magie, Dörfer, Ambiente, Deko.",
 "files":[{k:v for k,v in e.items() if not k.startswith("_")} for e in sorted(files.values(),key=lambda e:e["path"])],
 "dependencies":{"minecraft":GV,"fabric-loader":"0.19.5"}}
iris="enableShaders=true\n"+("shaderPack="+shader[0]["path"].split("/")[1]+"\n" if shader else "")
with zipfile.ZipFile(out+"/Eddies-Civ-Welt-1.1.0.mrpack","w",zipfile.ZIP_DEFLATED) as z:
    z.writestr("modrinth.index.json",json.dumps(idx,indent=1))
    z.writestr("overrides/config/iris.properties",iris)
print("OK",len(idx["files"]))

from collections import defaultdict
by={e["_slug"]:e for e in files.values()}
L=["# Modliste – Eddies Civ Welt 1.1.0","","Minecraft 26.3 · Fabric Loader 0.19.5 · Eddies Civ Mod 1.1.0 · %d Mods + %d Bibliotheken/Shader = %d Dateien"%(sum(len(v) for v in MODS.values())+1,len(files)-sum(len(v) for v in MODS.values())-1,len(files)),"","Automatisch erzeugt (`modpack/tools/build.py`).",""]
named={"eddies-civ-mod"}
L+=["## Eddies Civ Mod","- Eddies Civ Mod 1.1.0 ([GitHub](https://github.com/eddie-ljb/eddies-civ-mod))",""]
for c,sl in MODS.items():
    L.append("## "+c.replace("-"," / "))
    for s in sl:
        e=by.get(s)
        if e: L.append(f"- [{s}](https://modrinth.com/project/{s}) {e['_ver']}"+(" _(beta)_" if e['_type']!="release" else "")); named.add(s)
    L.append("")
L.append("## Bibliotheken (automatisch)")
L+=[f"- {s} {e['_ver']}" for s,e in sorted(by.items()) if s not in named and e['path'].startswith('mods/')]
L+=["","## Shader","- Complementary Reimagined (vorausgewählt in Iris)",""]
open(out+"/MODLISTE.md","w").write("\n".join(L))
