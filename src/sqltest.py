import sqlite3,re,tempfile
sql=re.findall(r'"((?:CREATE |INSERT |SELECT |DELETE )[^"]+)"',open("Probe.kt").read())
def q(prefix):return next(x for x in sql if x.startswith(prefix))
with tempfile.TemporaryDirectory() as d:
 p=d+'/stats.db'
 db=sqlite3.connect(p)
 for x in sql:
  if x.startswith('CREATE '):db.execute(x)
 key='2222222222'
 def count(t):return db.execute(q('SELECT count'),(key,t-604800000,t)).fetchone()[0]
 for t in range(1,8):
  db.execute(q('INSERT INTO plays'),(key,'sample',t))
  if count(t)>=6:db.execute(q('INSERT OR'),(key,t))
  assert db.execute('select count(*) from pending').fetchone()[0]==int(t>=6)
 db.execute(q('INSERT INTO latch'),(key,1))
 db.commit();db.close()
 db=sqlite3.connect(p)
 assert count(604800001)==6 and count(604800007)==0
 assert db.execute(q('SELECT done'),(key,)).fetchone()==(1,)
 assert db.execute('select t from pending').fetchone()==(6,)
 print('OK')

db_m=sqlite3.connect(":memory:")
db_m.execute(q("CREATE TABLE IF NOT EXISTS plays"))
merge=re.search(r'"(INSERT INTO plays\(id,title,t\).*?)"',open('Transfer.kt').read()).group(1)
for n in [1,0]:
 assert db_m.execute(merge,('4444444444','title',99,'4444444444',99)).rowcount==n
