import csv
from pathlib import Path

REQUIRED = {"timestamp", "open", "high", "low", "close"}

def load_candles(filename):
    path = Path(filename)
    if not path.exists():
        raise FileNotFoundError(f"CSV not found: {path}")
    with path.open(newline="", encoding="utf-8-sig") as f:
        reader = csv.DictReader(f)
        if not reader.fieldnames:
            raise ValueError("CSV has no header.")
        cols = {x.strip().lower(): x for x in reader.fieldnames}
        missing = REQUIRED - set(cols)
        if missing:
            raise ValueError("Missing columns: " + ", ".join(sorted(missing)))
        candles = []
        for n, row in enumerate(reader, 2):
            try:
                c = {"timestamp": row[cols["timestamp"]].strip()}
                for k in ("open", "high", "low", "close"):
                    c[k] = float(row[cols[k]])
            except (TypeError, ValueError) as e:
                raise ValueError(f"Bad values at CSV line {n}: {e}")
            if c["high"] < max(c["open"], c["close"], c["low"]) or c["low"] > min(c["open"], c["close"], c["high"]):
                raise ValueError(f"Invalid OHLC range at CSV line {n}")
            candles.append(c)
    if len(candles) < 80:
        raise ValueError(f"At least 80 candles required; found {len(candles)}.")
    return candles
