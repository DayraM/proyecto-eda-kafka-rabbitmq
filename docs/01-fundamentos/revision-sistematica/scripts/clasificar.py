import pandas as pd, re
sc = pd.read_csv('scopus_2026-11-30.csv'); sc['Base'] = 'Scopus'; sc['Archivo'] = 'scopus_2026-11-30.csv'
sd = pd.read_pickle('sd_raw.pkl'); sd['Base'] = 'ScienceDirect'; sd['Archivo'] = 'ScienceDirect, búsqueda ' + sd['archivo']
df = pd.concat([sc, sd], ignore_index=True)
txt = (df['Title'].fillna('') + ' ' + df['Abstract'].fillna('') + ' ' + df['Author Keywords'].fillna('') + ' ' + df['Index Keywords'].fillna('')).str.lower()
title = df['Title'].fillna('').str.lower()
G = {
 'broker': r'kafka|rabbitmq|message broker|message queu|message-oriented|pulsar|activemq|\bnats\b|\bamqp\b|publish.?subscribe|pub/sub|event bus|event streaming',
 'transaccion': r'\bsaga\b|distributed transaction|two-phase commit|\b2pc\b|idempot|outbox|compensat|oversell|inventory|concurrency control|contention|data consistency|eventual consistency|transactional',
 'arquitectura': r'microservice|event-driven|event driven|event-based|distributed system',
 'evaluacion': r'benchmark|experiment|evaluat|latenc|throughput|load test|stress test|empirical|comparative|comparison',
 'fuera': r'\biot\b|internet of things|sensor|vehic|\buav|drone|satellite|medical|health|hospital|patient|smart grid|power system|energy|agricultur|blockchain|neuromorphic|quantum|fpga|\bgpu|image|video|\bllm|large language|deep learning|machine learning|neural|anomaly detection|forecast|e-learning|education|\b5g\b|\b6g\b|network slicing|wireless|radar|robot|railway|smart city|traffic|federated|autoscal|serverless|edge computing|\bfog\b',
}
hits = {k: txt.str.contains(v, regex=True) for k, v in G.items()}
nfuera = txt.apply(lambda t: len(set(re.findall(G['fuera'], t))))
key = df['DOI'].fillna('').str.lower().where(df['DOI'].notna(), df['Title'].str.lower())
dup = key.duplicated() | df['Title'].str.lower().duplicated()
clas, motivo = [], []
for i in range(len(df)):
    b, t, a, e = (hits[k][i] for k in ['broker', 'transaccion', 'arquitectura', 'evaluacion'])
    m = [k for k in ['broker', 'transaccion', 'arquitectura', 'evaluacion'] if hits[k][i]]
    if dup[i]:
        clas.append('Duplicado'); motivo.append('Repetido: ya aparece en un registro anterior (misma base o Scopus)'); continue
    tb = bool(re.search(G['broker'], title[i])); tt = bool(re.search(G['transaccion'], title[i]))
    sc = 3*tb + 3*tt + b + t + a + e - nfuera[i]
    if sc >= 5 or (tb or tt) and sc >= 3:
        c = 'Probablemente relevante'
    elif sc <= 1:
        c = 'Probablemente fuera de tema'
    else:
        c = 'Dudoso'
    clas.append(c)
    mm = 'Menciona: ' + (', '.join(m) if m else 'ninguno de los temas clave')
    if nfuera[i]: mm += f' · otros dominios: {nfuera[i]}'
    motivo.append(mm)
df['Clasificación automática'] = clas; df['Motivo'] = motivo
print(df['Clasificación automática'].value_counts())
df.to_pickle('clasificado.pkl')
print(pd.crosstab(df['Base'], df['Clasificación automática']))
for c in []:
    print('\n==', c)
    for t in df[df['Clasificación automática'] == c].sample(12, random_state=1)['Title']: print('  -', t[:110])
