"""Diagrama de flujo PRISMA 2020 de la revisión (estructura de Page et al., 2021).
Edite el diccionario N con sus conteos reales (None se dibuja como [  ]) y ejecute:
    python prisma_diagrama.py
Sale: figura_prisma.png"""
import matplotlib
matplotlib.rcParams["font.family"] = "Liberation Sans"
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch

N = {
    # Identificación
    "scopus": 714, "sciencedirect": 153, "duplicados": 15, "otras_razones": 0,
    # Cribado (hoja "Conteos Figura 1" de Lectura_texto_completo_RSL_final.xlsx)
    "cribados": 852, "no_seleccionados_tc": 802, "buscados": 50,
    "no_recuperados": 35, "evaluados": 15, "excluidos": 2, "elegibles_bd": 13,
    # Otros métodos
    "otros": 18, "otros_no_recuperados": 3, "otros_evaluados": 15, "otros_excluidos": 3, "otros_elegibles": 12,
    # Incluidos
    "elegibles": 25, "fuera_limite": 5,
    "incluidos": 20, "incluidos_bd": 13, "otros_incluidos": 7, "primarios": 19, "revisiones": 1,
}

def v(k):
    return "[  ]" if N[k] is None else f"{N[k]:,}".replace(",", " ")
def suma(*ks):
    return "[  ]" if any(N[k] is None for k in ks) else f"{sum(N[k] for k in ks):,}".replace(",", " ")

NAVY, TEAL, TEAL_BG = "#1B365D", "#2C6E7F", "#E8F1F3"
AMBER, AMBER_BG = "#B7791F", "#FDF6E9"
GREY, GREY_BG, TXT, ARROW = "#94A3B8", "#F5F7FA", "#1F2937", "#475569"

W, H = 1000, 830
fig = plt.figure(figsize=(10, 8.3), dpi=220)
ax = fig.add_axes([0, 0, 1, 1])
ax.set_xlim(0, W); ax.set_ylim(H, 0); ax.axis("off")

def box(x, y, w, h, lines, edge=NAVY, fill="white", bold_first=0):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0,rounding_size=6",
                                lw=1.4, edgecolor=edge, facecolor=fill))
    yy = y + 13
    for i, ln in enumerate(lines):
        b = i < bold_first
        ind = ln.startswith("  ")
        ax.text(x + (22 if ind else 12), yy, ln.strip(), fontsize=8.6 if not b else 9.2,
                fontweight="bold" if b else "normal", color=TXT, va="top")
        yy += 17

def arrow(x1, y1, x2, y2):
    ax.annotate("", xy=(x2, y2), xytext=(x1, y1),
                arrowprops=dict(arrowstyle="-|>", color=ARROW, lw=1.2, mutation_scale=11, shrinkA=0, shrinkB=0))

def phase(y1, y2, label):
    ax.add_patch(FancyBboxPatch((14, y1), 28, y2 - y1, boxstyle="round,pad=0,rounding_size=5",
                                lw=1.2, edgecolor=TEAL, facecolor=TEAL_BG))
    ax.text(28, (y1 + y2) / 2, label, rotation=90, ha="center", va="center",
            fontsize=10, fontweight="bold", color=NAVY)

# Columnas
X1, W1 = 62, 300     # bases de datos
X2, W2 = 392, 300    # excluidos
X3, W3 = 722, 264    # otros métodos

ax.text(X1, 30, "Búsqueda en bases de datos", fontsize=11, fontweight="bold", color=TEAL, va="center")
ax.text(X3, 30, "Otros métodos", fontsize=11, fontweight="bold", color=AMBER, va="center")

# --- Identificación ---
y, h = 52, 112
box(X1, y, W1, h, [f"Registros identificados (n = {suma('scopus', 'sciencedirect')})",
                   f"  Scopus: {v('scopus')} (1 cadena)",
                   f"  ScienceDirect: {v('sciencedirect')} (7 cadenas, 2 sin resultados)",
                   "  2020–2026; inglés o español",
                   "  artículos, congresos y revisiones"])
box(X2, y, W2, h, ["Eliminados antes del cribado",
                   f"  duplicados (n = {v('duplicados')})",
                   f"  otras razones (n = {v('otras_razones')})"])
arrow(X1 + W1, y + h / 2, X2, y + h / 2)
box(X3, y, W3, h, [f"Identificados por otros métodos (n = {v('otros')})",
                   "  candidatos previos y búsqueda manual",
                   f"  no recuperados: {v('otros_no_recuperados')}"], edge=AMBER, fill=AMBER_BG)
phase(y, y + h, "Identificación")
arrow(X1 + W1 / 2, y + h, X1 + W1 / 2, 206)
arrow(X3 + W3 / 2, y + h, X3 + W3 / 2, 206)

# --- Cribado ---
y, h = 206, 130
box(X1, y, W1, h, [f"Registros cribados (n = {v('cribados')})",
                   "  puntaje automático por palabras clave",
                   "  (Python) en título, resumen y palabras clave"])
box(X2, y, W2, h, [f"No seleccionados para texto completo (n = {v('no_seleccionados_tc')})",
                   "  menor puntaje automático"])
arrow(X1 + W1, y + h / 2, X2, y + h / 2)
box(X3, y, W3, h, [f"Evaluados a texto completo (n = {v('otros_evaluados')})",
                   f"  excluidos, no cumplen C1–C4: {v('otros_excluidos')}",
                   f"  elegibles: {v('otros_elegibles')}"], edge=AMBER, fill=AMBER_BG)
arrow(X1 + W1 / 2, y + h, X1 + W1 / 2, 376)

y, h = 376, 72
box(X1, y, W1, h, [f"Buscados para texto completo (n = {v('buscados')})",
                   "  5 candidatos previos + 45 de mayor puntaje"])
box(X2, y, W2, h, [f"No recuperados (n = {v('no_recuperados')})",
                   "  sin acceso al texto completo"])
arrow(X1 + W1, y + h / 2, X2, y + h / 2)
arrow(X1 + W1 / 2, y + h, X1 + W1 / 2, 488)

y, h = 488, 112
box(X1, y, W1, h, [f"Evaluados a texto completo (n = {v('evaluados')})",
                   f"  elegibles: {v('elegibles_bd')}"])
box(X2, y, W2, h, [f"Excluidos (n = {v('excluidos')})",
                   "  no cumplen C1–C4"])
arrow(X1 + W1, y + h / 2, X2, y + h / 2)
phase(206, 600, "Cribado")

# --- Incluidos ---
y, h = 650, 140
arrow(X1 + W1 / 2, 600, X1 + W1 / 2, y)
# línea desde otros métodos
xo = X3 + W3 / 2
ax.plot([xo, xo], [336, 625], color=ARROW, lw=1.2)
ax.plot([xo, 330], [625, 625], color=ARROW, lw=1.2)
arrow(330, 625, 330, y)
box(X1, y, 360, h, [f"Documentos incluidos en la síntesis (n = {v('incluidos')})",
                    f"  elegibles en total: {v('elegibles')}; fuera del límite de 20: {v('fuera_limite')}",
                    f"  de la búsqueda: {v('incluidos_bd')}",
                    f"  de otros métodos: {v('otros_incluidos')}",
                    f"  estudios primarios: {v('primarios')}",
                    f"  revisiones: {v('revisiones')}"], edge=TEAL, fill=TEAL_BG, bold_first=1)
box(462, y, 524, h, ["Uso de los documentos incluidos",
                     "  Tabla 5: ficha de cada estudio (método, aporte y uso)",
                     "  Figura 2: calificación con los criterios R1–R5",
                     "  Tabla 6: brechas tomadas de su trabajo futuro"], edge=GREY, fill=GREY_BG)
phase(y, y + h, "Incluidos")

ax.text(14, 806, "C1–C4 y R1–R5 se definen en la Tabla 4. Con más de 20 elegibles, se sintetizan los 20 de mayor puntaje R1–R5.",
        fontsize=7.8, color="#64748B", va="top")

fig.savefig("figura_prisma.png", dpi=220, facecolor="white")
matplotlib.rcParams["svg.fonttype"] = "none"
fig.savefig("figura_prisma.svg", facecolor="white")
print("ok")
