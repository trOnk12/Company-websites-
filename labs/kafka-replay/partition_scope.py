"""Observe actual partition-local compaction and replay conflicting prices.

Use a disposable loopback Kafka 4.1.1 cluster. Keys W and Q are controls
that prove cleaning occurred in each partition, not just that C survived.
"""
import argparse
import re
from time import monotonic, sleep
from uuid import uuid4

import confluent_kafka
from confluent_kafka import KafkaError, Producer, TopicPartition
from confluent_kafka.admin import AdminClient, NewTopic
from durable_restart import check, send
from group_resume import consumer


def scan(broker,topic,part,end):
    c=consumer(broker,'course-scan-'+uuid4().hex)
    try:
        tp=TopicPartition(topic,part)
        low,high=c.get_watermark_offsets(tp,timeout=10)
        check('fixed partition end',high,end)
        c.assign([TopicPartition(topic,part,low)])
        rows=[]
        deadline=monotonic()+15
        while monotonic()<deadline:
            msg=c.poll(0.5)
            if msg is None:
                continue
            if msg.error():
                if msg.error().code()==KafkaError._PARTITION_EOF:
                    check('read reached fixed end',msg.offset(),end)
                    return rows
                raise RuntimeError(msg.error())
            check('read partition',msg.partition(),part)
            rows.append((msg.offset(),msg.key().decode(),int(msg.value())))
        raise RuntimeError('scan timed out')
    finally:
        c.close()


def run(broker,split,price):
    topic='course-scope-'+uuid4().hex
    admin=AdminClient({'bootstrap.servers':broker})
    spec=NewTopic(topic,2,1,config={'cleanup.policy':'compact','segment.ms':'1000','min.cleanable.dirty.ratio':'0.01'})
    admin.create_topics([spec],operation_timeout=15)[topic].result(20)
    try:
        producer=Producer({'bootstrap.servers':broker})
        initial=[ [('C',9),('W',1),('W',2)], [('C',price),('Q',1),('Q',2)] ] if split else [ [('C',9),('C',price),('W',1),('W',2)], [('Q',1),('Q',2)] ]
        for part,records in enumerate(initial):
            for off,(key,value) in enumerate(records):
                send(producer,topic,part,off,key,value)
        # Age and roll each segment. Separate keys prove actual cleaning on both sides.
        sleep(1.5)
        for part,records in enumerate(initial):
            send(producer,topic,part,len(records),'P'+str(part),0)
        ends=[len(records)+1 for records in initial]
        expected=[[(0,'C',9),(2,'W',2),(3,'P0',0)],[(0,'C',price),(2,'Q',2),(3,'P1',0)]] if split else [[(1,'C',price),(3,'W',2),(4,'P0',0)],[(1,'Q',2),(2,'P1',0)]]
        print(f'Produced split={split}; partition ends {ends}; initial {initial}; roll markers P0=0/P1=0',flush=True)
        deadline=monotonic()+90
        while True:
            retained=[scan(broker,topic,p,ends[p]) for p in (0,1)]
            if retained==expected:
                break
            if monotonic()>=deadline:
                raise AssertionError(f'cleaning not observed in both partitions: {retained}, expected {expected}')
            sleep(0.5)
        print(f'Actual retained rows by partition: {retained}',flush=True)
        def replay(order):
            state={}
            for p in order:
                for _,key,value in retained[p]:
                    state[key]=value
            return state['C']
        actual=[replay((0,1)),replay((1,0))]
        check('exact replay outcomes',actual,[price,9] if split else [price,price])
        print(f'C after p0 then p1: {actual[0]}; after p1 then p0: {actual[1]}',flush=True)
        check('both replays must recover newest price',actual,[price,price])
    finally:
        admin.delete_topics([topic],operation_timeout=15)[topic].result(20)


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--broker',default='127.0.0.1:9092')
    parser.add_argument('--split-key',action='store_true')
    parser.add_argument('--new-price',type=int,choices=(11,12),default=11)
    args=parser.parse_args()
    address=re.fullmatch(r'(?:127\.0\.0\.1|localhost):([0-9]{1,5})',args.broker)
    if not address or not 1<=int(address.group(1))<=65535:
        parser.error('use a disposable loopback broker')
    print(f'Python client {confluent_kafka.__version__}',flush=True)
    run(args.broker,args.split_key,args.new_price)
    print('PASS: replay order across partitions does not change C',flush=True)
