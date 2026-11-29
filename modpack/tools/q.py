import json,sys,urllib.request,urllib.parse
def get(u):
    return json.load(urllib.request.urlopen(urllib.request.Request(u,headers={"User-Agent":"modpack-builder/1.0"}),timeout=30))
def search(q,cat=None,ver="26.3",n=8):
    f=[["versions:"+ver],["project_type:mod"],["categories:fabric"]]
    if cat:f.append(["categories:"+cat])
    u="https://api.modrinth.com/v2/search?"+urllib.parse.urlencode({"query":q,"facets":json.dumps(f),"limit":n,"index":"downloads"})
    return get(u)["hits"]
if __name__=="__main__":
    for q in sys.argv[1:]:
        print("##",q)
        for h in search(q):
            print(f"  {h['slug']:35} {h['downloads']:>10} c={h['client_side'][0]}s={h['server_side'][0]} {h['title']}")
