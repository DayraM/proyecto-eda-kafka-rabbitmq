"""Calcula las métricas de una corrida a partir del log del orquestador.

Uso: python calcular_metricas.py experimentos/resultados/R01/saga_log.csv 180

El log debe tener columnas: transaction_id, inicio_ms, fin_ms, estado_final, tipo_error
(estado_final: COMPLETADA, CANCELADA_NEGOCIO, FALLO_TECNICO).
"""
import sys
import pandas as pd
import numpy as np

log, duracion_s = sys.argv[1], float(sys.argv[2])
df = pd.read_csv(log)
df["latencia_ms"] = df["fin_ms"] - df["inicio_ms"]
ok = df[df["estado_final"] == "COMPLETADA"]

res = {
    "tx_iniciadas": len(df),
    "tx_exitosas": len(ok),
    "tps_exito": round(len(ok) / duracion_s, 2),
    # Percentil por método 'linear' (declararlo en el informe)
    "p95_ms": round(np.percentile(ok["latencia_ms"], 95), 1) if len(ok) else None,
    "p99_ms": round(np.percentile(ok["latencia_ms"], 99), 1) if len(ok) else None,
    "fallo_tecnico_pct": round(100 * (df["estado_final"] == "FALLO_TECNICO").mean(), 2),
    "rechazos_negocio": int((df["estado_final"] == "CANCELADA_NEGOCIO").sum()),
}
for k, v in res.items():
    print(f"{k}: {v}")
