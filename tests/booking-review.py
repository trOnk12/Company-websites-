"""Lokalny przykład. Python 3, wyłącznie biblioteka standardowa.
Uruchom: python3 tests/booking-review.py. Każda próba dotyczy jednej wyłącznej rezerwacji.
Dwie osoby najpierw widzą ten sam wolny termin. Potem próbują go zapisać.
Oddzielne połączenia, współdzielony plik. Test nie symuluje odpowiedzi sieci ani płatności.
"""
from pathlib import Path
from tempfile import TemporaryDirectory
import sqlite3
from threading import Barrier
from concurrent.futures import ThreadPoolExecutor

def attempt(db, buyer, gate, fixed):
    conn=sqlite3.connect(db,timeout=5,isolation_level=None)
    try:
        shown_free=conn.execute('SELECT owner IS NULL FROM slots WHERE id=1').fetchone()[0]
        gate.wait(5)
        if not shown_free: return False
        sql='UPDATE slots SET owner=? WHERE id=1'
        if fixed: sql+=' AND owner IS NULL'
        written=conn.execute(sql,(buyer,)).rowcount
        assert not conn.in_transaction
        return written==1
    finally:
        conn.close()

def run(db,workers,fixed,names=('A','B'),initial=None):
    con=sqlite3.connect(db,isolation_level=None)
    try:
        con.execute('UPDATE slots SET owner=? WHERE id=1',(initial,))
        gate=Barrier(len(names))
        jobs=[workers.submit(attempt,db,b,gate,fixed) for b in names]
        confirmations=[name for name,job in zip(names,jobs) if job.result()]
        owner=con.execute('SELECT owner FROM slots WHERE id=1').fetchone()[0]
        return confirmations,owner
    finally:con.close()
if __name__=='__main__':
    with TemporaryDirectory() as folder,ThreadPoolExecutor(2) as workers:
        path=Path(folder)/"slots.sqlite"
        c=sqlite3.connect(path,isolation_level=None)
        c.execute('CREATE TABLE slots (id INTEGER PRIMARY KEY, owner TEXT)')
        c.execute('INSERT INTO slots VALUES (1,NULL)')
        c.close()
        for fixed in (False,True):
            results=[]
            for _ in range(100):
                ids,owner=run(path,workers,fixed)
                assert len(ids)==(1 if fixed else 2) and owner in ids
                results.append(len(ids))
            print('po zmianie' if fixed else 'przed zmianą',len(results),'prób, za każdym razem',results[0],'potwierdzeń')
        assert run(path,workers,True,('A',))==(['A'],'A')
        assert run(path,workers,True,initial='C')==([],'C')
        print('Zwykła rezerwacja i próba zajęcia zarezerwowanego terminu: OK')
