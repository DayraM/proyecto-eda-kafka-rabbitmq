"""Libro de lectura a texto completo: 50 de la búsqueda + 18 de otros métodos."""
import pandas as pd, csv
from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.worksheet.datavalidation import DataValidation
from openpyxl.utils import get_column_letter

d = pd.read_pickle('/tmp/ranked.pkl')
T5 = {'10.1109/access.2022.3152803': 'Blinowski et al. (2022)', '10.3390/app12126242': 'Daraghmi et al. (2022)',
      '10.1007/s10664-022-10162-1': 'Henning y Hasselbring (2022)', '10.3390/telecom4020018': 'Maharjan et al. (2023)',
      '10.1016/j.jss.2023.111879': 'Henning y Hasselbring (2024)'}
doi = d['DOI'].fillna('').str.lower()
prev = d[doi.isin(T5)].copy(); prev['Origen'] = 'Candidato previo (Tabla 5)'
top = d[~doi.isin(T5)].head(45).copy(); top['Origen'] = 'Mayor puntaje automático'
sel = pd.concat([prev, top]).sort_values(['Puntaje', 'Year'], ascending=False).reset_index(drop=True)
assert len(sel) == 50

mat = {}
for r in csv.DictReader(open('/home/claude/work/rsl/matriz_calificacion.csv', encoding='utf8')):
    mat[r['documento'].split(' · ')[0].strip()] = [x if x in ('Sí', 'No') else None for x in (r[f'R{q}'] for q in range(1, 6))]
def prelim(name):
    for nm, rv in mat.items():
        if name and nm.split()[0] == name.split()[0] and nm[-5:-1] == name[-5:-1]:
            return rv
    return [None] * 5

F = 'Arial'; NAVY = '1B365D'
hfont = Font(name=F, bold=True, color='FFFFFF', size=10); hfill = PatternFill('solid', fgColor=NAVY)
inp = PatternFill('solid', fgColor='FFF9DB'); thin = Side(style='thin', color='CBD5E1')
bd = Border(left=thin, right=thin, top=thin, bottom=thin); body = Font(name=F, size=9)
wb = Workbook()

# Instrucciones
wi = wb.active; wi.title = 'Instrucciones'
txt = [('Lectura a texto completo · Revisión sistemática (PRISMA 2020)', True),
 ('', False),
 ('Qué documentos se leen', True),
 ('Hoja "Búsqueda (50)": la columna C dice si el registro viene de Scopus o de ScienceDirect (ahí conviene buscarlo). Son los 5 candidatos previos de la Tabla 5 que aparecieron en Scopus o ScienceDirect, más los 45 registros con mayor puntaje automático (palabras clave en título, resumen y palabras clave). Los otros 802 registros cribados no pasan a texto completo por tener menor puntaje.', False),
 ('Hoja "Otros métodos (18)": documentos que no vinieron de las bases de datos (15 de la Tabla 5 y 3 de búsqueda manual).', False),
 ('', False),
 ('Qué llenar (solo celdas amarillas)', True),
 ('1. ¿Texto completo conseguido?: Sí o No. Busquen el PDF por el DOI con el acceso de la ESPE. Si no lo consiguen, no llenen nada más en esa fila.', False),
 ('2. Decisión: Incluir o Excluir según los criterios C1–C4 (Tabla 4 del informe). Muchos de los 45 se descartan con solo leer el resumen: si es de otro tema, Excluir con "C2 Fuera de tema".', False),
 ('3. Si excluyen: el criterio que no cumple. Si incluyen: el tipo de estudio y R1–R5 (Sí o No).', False),
 ('4. La columna "¿Entra en los 20?" se calcula sola: si hay más de 20 incluidos, quedan los de mayor puntaje R (desempate: el más reciente).', False),
 ('5. Cuando "Pendientes" quede en 0 en la hoja "Conteos Figura 1", pásenle esa hoja a Claude.', False),
 ('', False),
 ('En la hoja "Otros métodos (18)", la calificación R1–R5 viene prellenada de forma preliminar: confírmenla al leer.', False)]
for i, (t, b) in enumerate(txt, 1):
    c = wi.cell(row=i, column=1, value=t); c.font = Font(name=F, size=12 if i == 1 else 10, bold=b, color=NAVY if b else '000000')
    c.alignment = Alignment(wrap_text=True, vertical='top')
wi.column_dimensions['A'].width = 120

CRIT = '"C1 Tipo de fuente o año,C2 Fuera de tema,C3 Sin método explícito,C4 Sin resultados verificables"'
R = ['R1 Compara brokers', 'R2 Integridad o concurrencia', 'R3 Rendimiento bajo carga', 'R4 Entorno reproducible', 'R5 Declara brechas']
LIM = "'Conteos Figura 1'!$B$2"

def sheet(name, info_cols, rows, other):
    w = wb.create_sheet(name)
    inp_cols = [('¿Texto completo conseguido?', 13), ('Decisión', 11), ('Criterio no cumplido', 24), ('Tipo de estudio', 15)] + [(x, 11) for x in R]
    calc = [('Puntaje R', 9), ('clave', 6), ('Puesto', 8), ('¿Entra en los 20?', 16), ('Comentario', 30)]
    cols = info_cols + inp_cols + calc
    for j, (h, wd) in enumerate(cols, 1):
        c = w.cell(row=1, column=j, value=h); c.font = hfont; c.fill = hfill; c.border = bd
        c.alignment = Alignment(wrap_text=True, vertical='center'); w.column_dimensions[get_column_letter(j)].width = wd
    w.row_dimensions[1].height = 34
    n0 = len(info_cols)
    L = lambda k: get_column_letter(n0 + k)          # k = 1..9 input cols
    sc_, key, pos, ent = (get_column_letter(n0 + 10 + q) for q in range(4))
    last = len(rows) + 1
    for i, (vals, pre) in enumerate(rows, 2):
        for j, v in enumerate(vals, 1):
            c = w.cell(row=i, column=j, value=v); c.font = body; c.border = bd
            c.alignment = Alignment(wrap_text=True, vertical='top')
        for k in range(1, 10):
            v = pre[k - 5] if k >= 5 else None
            c = w.cell(row=i, column=n0 + k, value=v); c.fill = inp; c.font = body; c.border = bd
        yr = info_cols.index(('Año', 7)) + 1
        f = [f'=IF({L(2)}{i}="Incluir",COUNTIF({L(5)}{i}:{L(9)}{i},"Sí"),"")',
             f'=IF({L(2)}{i}="Incluir",{sc_}{i}*10000+{get_column_letter(yr)}{i}+ROW()/1000000{"+0.0000005" if other else ""},"")',
             None, f'=IF({pos}{i}="","",IF({pos}{i}<={LIM},"Sí","No: fuera del límite"))', None]
        for q, v in enumerate(f):
            c = w.cell(row=i, column=n0 + 10 + q, value=v); c.font = body; c.border = bd
            if q == 4: c.fill = inp
        w.row_dimensions[i].height = 60
    w.column_dimensions[key].hidden = True
    for col, lst in [(L(1), '"Sí,No"'), (L(2), '"Incluir,Excluir"'), (L(3), CRIT), (L(4), '"Estudio primario,Revisión"')]:
        dv = DataValidation(type='list', formula1=lst, allow_blank=True); w.add_data_validation(dv); dv.add(f'{col}2:{col}{last}')
    dv = DataValidation(type='list', formula1='"Sí,No"', allow_blank=True); w.add_data_validation(dv); dv.add(f'{L(5)}2:{L(9)}{last}')
    w.freeze_panes = 'H2' if not other else 'D2'
    return w, dict(conseg=L(1), dec=L(2), crit=L(3), tipo=L(4), r1=L(5), r5=L(9), key=key, pos=pos, ent=ent, last=last)

info_b = [('N.º', 5), ('Revisora', 9), ('Base de datos', 13), ('Origen', 16), ('Puntaje automático', 10), ('Año', 7), ('Título', 48), ('Autores', 24), ('Fuente', 22), ('DOI', 22), ('Resumen', 60)]
rows_b = []
for i, r in sel.iterrows():
    t5n = T5.get(str(r['DOI']).lower(), '')
    rows_b.append(([i + 1, 'Evelyn' if i % 2 == 0 else 'Dayra', r['Base'], r['Origen'], int(r['Puntaje']), int(r['Year']), r['Title'], r['Authors'], r['Source title'],
                    r['DOI'] if isinstance(r['DOI'], str) else '', r['Abstract'] if isinstance(r['Abstract'], str) else ''],
                   prelim(t5n) if t5n else [None] * 5))
wb_, B = sheet('Búsqueda (50)', info_b, rows_b, False)

otros = ['Eismann et al. (2020)', 'Fu et al. (2021)', 'Guo et al. (2021)', 'Karabey Aksakalli et al. (2021)', 'Laigner et al. (2021)', 'Megargel et al. (2021)',
         'Camilli et al. (2022)', 'Chandramouli (2022)', 'Söylemez et al. (2022)', 'ISO/IEC 25010 (2023)', 'Dyjach y Plechawska-Wójcik (2024)', 'Laigner et al. (2024)',
         'Kamiński et al. (2025)', 'Bação y Guerreiro (2026)', 'Ramadan et al. (2026)', 'Kumar (2023)', 'Lazzari y Farias (2023)', 'Silva et al. (2025)']
info_o = [('N.º', 5), ('Revisora', 9), ('Documento', 30), ('Cómo se encontró', 22), ('Año', 7)]
rows_o = [([k + 1, 'Evelyn' if k % 2 == 0 else 'Dayra', nm, 'Búsqueda manual' if k >= 15 else 'Tabla 5 (búsqueda previa)', int(nm[-5:-1])], prelim(nm))
          for k, nm in enumerate(otros)]
wo_, O = sheet('Otros métodos (18)', info_o, rows_o, True)

# fórmulas de puesto (necesitan las dos hojas)
SB, SO = "'Búsqueda (50)'", "'Otros métodos (18)'"
KB = f"{SB}!${B['key']}$2:${B['key']}${B['last']}"; KO = f"{SO}!${O['key']}$2:${O['key']}${O['last']}"
for w, S in [(wb_, B), (wo_, O)]:
    for i in range(2, S['last'] + 1):
        w[f"{S['pos']}{i}"] = f'=IF({S["key"]}{i}="","",1+COUNTIF({KB},">"&{S["key"]}{i})+COUNTIF({KO},">"&{S["key"]}{i}))'

# Conteos
wc = wb.create_sheet('Conteos Figura 1')
def rng(S, sh, c): return f"{sh}!${S[c]}$2:${S[c]}${S['last']}"
items = [
 ('h', 'Recuadro de la Figura 1', 'Valor', 'Cómo se calcula'),
 ('lim', 'Límite de documentos en la síntesis', 20, 'Definido en el protocolo'),
 ('id', 'Registros identificados', 867, 'Scopus 714 + ScienceDirect 153'),
 ('dup', 'Duplicados', 15, ''),
 ('crib', 'Registros cribados', 852, ''),
 ('nosel', 'No seleccionados para texto completo', '={crib}-{busc}', 'Menor puntaje automático'),
 ('busc', 'Buscados para texto completo', 50, '5 candidatos previos + 45 de mayor puntaje'),
 ('norec', 'No recuperados', f'=COUNTIF({rng(B, SB, "conseg")},"No")', ''),
 ('eval', 'Evaluados a texto completo', f'=COUNTIF({rng(B, SB, "conseg")},"Sí")', ''),
 ('exc', 'Excluidos (no cumplen C1–C4)', f'=COUNTIF({rng(B, SB, "dec")},"Excluir")', ''),
 ('incb', 'Elegibles de la búsqueda', f'=COUNTIF({rng(B, SB, "dec")},"Incluir")', ''),
 ('oid', 'Otros métodos: identificados', 18, ''),
 ('oev', 'Otros métodos: evaluados a texto completo', f'=COUNTIF({rng(O, SO, "conseg")},"Sí")', ''),
 ('oex', 'Otros métodos: excluidos', f'=COUNTIF({rng(O, SO, "dec")},"Excluir")', ''),
 ('oin', 'Otros métodos: elegibles', f'=COUNTIF({rng(O, SO, "dec")},"Incluir")', ''),
 ('eleg', 'Elegibles en total', '={incb}+{oin}', ''),
 ('inc', 'Documentos incluidos en la síntesis', '=MIN({eleg},{lim})', 'Los de mayor puntaje R'),
 ('selb', '  de la búsqueda', f'=COUNTIF({rng(B, SB, "ent")},"Sí")', ''),
 ('selo', '  de otros métodos', f'=COUNTIF({rng(O, SO, "ent")},"Sí")', ''),
 ('prim', '  estudios primarios', f'=COUNTIFS({rng(B, SB, "ent")},"Sí",{rng(B, SB, "tipo")},"Estudio primario")+COUNTIFS({rng(O, SO, "ent")},"Sí",{rng(O, SO, "tipo")},"Estudio primario")', ''),
 ('rev', '  revisiones', f'=COUNTIFS({rng(B, SB, "ent")},"Sí",{rng(B, SB, "tipo")},"Revisión")+COUNTIFS({rng(O, SO, "ent")},"Sí",{rng(O, SO, "tipo")},"Revisión")', ''),
 ('b', '', '', ''),
 ('av', 'Pendientes', '', ''),
 ('p1', 'Sin indicar si se consiguió el texto', f'=COUNTBLANK({rng(B, SB, "conseg")})+COUNTBLANK({rng(O, SO, "conseg")})', ''),
 ('p2', 'Conseguidos sin decisión', '={eval}-{exc}-{incb}+{oev}-{oex}-{oin}', ''),
 ('p3', 'Incluidos sin tipo de estudio', f'=COUNTIFS({rng(B, SB, "dec")},"Incluir",{rng(B, SB, "tipo")},"")+COUNTIFS({rng(O, SO, "dec")},"Incluir",{rng(O, SO, "tipo")},"")', ''),
]
pos = {k: i for i, (k, *_) in enumerate(items, 1)}
for i, (k, a, b, c3) in enumerate(items, 1):
    if isinstance(b, str):
        for kk, rr in pos.items(): b = b.replace('{' + kk + '}', f'B{rr}')
    for j, v in enumerate((a, b, c3), 1):
        c = wc.cell(row=i, column=j, value=v); c.font = Font(name=F, size=10)
        if i == 1: c.font = hfont; c.fill = hfill
        if k == 'av': c.font = Font(name=F, size=10, bold=True, color=NAVY)
wc.column_dimensions['A'].width = 42; wc.column_dimensions['B'].width = 10; wc.column_dimensions['C'].width = 44
wb.move_sheet('Conteos Figura 1', offset=-2)
wb.save('Lectura_texto_completo_RSL.xlsx'); print('ok')
