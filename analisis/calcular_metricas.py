"""Calcula las métricas de una corrida a partir de la tabla saga.transaccion exportada a CSV.

Uso: python calcular_metricas.py experimentos/resultados/R01/saga_transaccion.csv 180

Columnas esperadas: transaction_id, estado, inicio_ms, fin_ms, tipo_error
Estados finales: COMPLETADO, RECHAZADO, CANCELADO (rechazos de negocio) y FALLIDO (error técnico).
"""
import sys
import pandas as pd
import numpy as np

archivo, duracion_s = sys.argv[1], float(sys.argv[2])
df = pd.read_csv(archivo)
df["latencia_ms"] = df["fin_ms"] - df["inicio_ms"]
ok = df[df["estado"] == "COMPLETADO"]

# Concurrencia real: compras ya iniciadas y aún sin terminar en cada instante
eventos = pd.concat([
    pd.DataFrame({"t": df["inicio_ms"], "d": 1}),
    pd.DataFrame({"t": df["fin_ms"].dropna(), "d": -1}),
]).sort_values(["t", "d"])          # en un mismo instante, primero los cierres
concurrencia = eventos["d"].cumsum()

res = {
    "tx_iniciadas": len(df),
    "tx_exitosas": len(ok),
    "tps_exito": round(len(ok) / duracion_s, 2),
    "p95_ms": round(np.percentile(ok["latencia_ms"], 95), 1) if len(ok) else None,  # percentil 'linear'
    "p99_ms": round(np.percentile(ok["latencia_ms"], 99), 1) if len(ok) else None,
    "fallo_tecnico_pct": round(100 * (df["estado"] == "FALLIDO").mean(), 2),
    "rechazos_negocio": int(df["estado"].isin(["RECHAZADO", "CANCELADO"]).sum()),
    "inconclusas": int(df["fin_ms"].isna().sum()),
    "concurrencia_max": int(concurrencia.max()) if len(concurrencia) else 0,
}
for k, v in res.items():
    print(f"{k}: {v}")
