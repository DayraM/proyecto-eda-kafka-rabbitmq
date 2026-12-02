"""Mapa de calificación de los estudios (criterios C1-C4 y R1-R5), diseño propio.
Edite matriz_calificacion.csv con Sí / No / ? y ejecute: python matriz_figura.py"""
import csv
import matplotlib.pyplot as plt

rows = list(csv.DictReader(open("matriz_calificacion.csv", encoding="utf-8")))
C = ["C1", "C2", "C3", "C4"]; R = ["R1", "R2", "R3", "R4", "R5"]
score = lambda r: sum(r[k].strip() == "Sí" for k in R)
rows.sort(key=lambda r: (-score(r), r["documento"]))
n = len(rows)
TEAL, ORANGE, GRAY = "#0F766E", "#C2410C", "#CBD5E1"
fig, ax = plt.subplots(figsize=(12.5, 0.4 * n + 3.2), dpi=160)
xC = [0, 1.5, 3, 4.5]; xR = [7, 8.5, 10, 11.5, 13]; xS = 15
ax.set_xlim(-9.5, 19.6); ax.set_ylim(n + 1.6, -3.4); ax.axis("off")
for i in range(n):
    if i % 2 == 0:
        ax.add_patch(plt.Rectangle((-9.5, i - 0.5), 29.1, 1, color="#F1F5F9", lw=0, zorder=0))
def mark(x, y, val):
    val = val.strip() or "?"
    if val == "Sí":
        ax.scatter(x, y, s=130, color=TEAL, zorder=3)
    elif val == "No":
        ax.scatter(x, y, s=130, facecolor="white", edgecolor=GRAY, lw=1.4, zorder=3)
    else:
        ax.scatter(x, y, s=130, facecolor="white", edgecolor=ORANGE, lw=1.6, zorder=3)
        ax.text(x, y, "?", ha="center", va="center", fontsize=7.5, color=ORANGE, fontweight="bold", zorder=4)
for i, r in enumerate(rows):
    ax.text(-0.7, i, r["documento"].split(" · ")[0], ha="right", va="center", fontsize=9, color="#1F2937")
    for x, k in zip(xC, C): mark(x, i, r[k])
    for x, k in zip(xR, R): mark(x, i, r[k])
    s = score(r)
    ax.barh(i, s * 0.7, left=xS, height=0.5, color=TEAL, alpha=0.85)
    ax.text(xS + s * 0.7 + 0.2, i, f"{s}/5", va="center", fontsize=8.5, color="#334155")
labels = {0: "año", 1.5: "tema", 3: "método", 4.5: "resultados", 7: "brokers", 8.5: "integridad", 10: "carga", 11.5: "entorno", 13: "brechas"}
for x, k in zip(xC + xR, C + R):
    ax.text(x, -0.95, f"{k}\n{labels[x]}", ha="center", va="bottom", fontsize=8, color="#334155", linespacing=1.1)
ax.text(2.25, -2.35, "Elegibilidad", ha="center", fontsize=10, fontweight="bold", color="#334155")
ax.text(10, -2.35, "Relevancia", ha="center", fontsize=10, fontweight="bold", color="#334155")
ax.text(xS + 1.7, -2.35, "Puntaje R", ha="center", fontsize=10, fontweight="bold", color="#334155")
ax.text(-9.5, -3.3, "Calificación de relevancia de los 20 documentos incluidos", fontsize=14, fontweight="bold", color="#134E4A", va="top")
ly = n + 0.4
ax.scatter(-9.2, ly, s=90, color=TEAL); ax.text(-8.8, ly, "Cumple", va="center", fontsize=8.5)
ax.scatter(-6.6, ly, s=90, facecolor="white", edgecolor=GRAY, lw=1.4); ax.text(-6.2, ly, "No cumple", va="center", fontsize=8.5)
if any("?" in [r[k] for k in r] for r in rows): ax.scatter(-3.4, ly, s=90, facecolor="white", edgecolor=ORANGE, lw=1.6); ax.text(-3.0, ly, "Por verificar a texto completo", va="center", fontsize=8.5)
ax.text(-9.5, ly + 0.95, "Ordenado por puntaje de relevancia. Fuente: matriz_calificacion.csv. Elaboración propia.", fontsize=8.3, color="#64748B", va="center")
plt.savefig("figura_matriz_calificacion.png", bbox_inches="tight", facecolor="white")
print("ok")
