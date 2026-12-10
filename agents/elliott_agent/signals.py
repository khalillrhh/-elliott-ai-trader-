from .pivots import confirmed_pivots
from .elliott import detect_impulse_abc

def analyze(candles, symbol="XAUUSD", timeframe="M15", pivot_size=3):
    pivots = confirmed_pivots(candles, pivot_size, pivot_size)
    pattern = detect_impulse_abc(pivots)
    last = candles[-1]
    out = {"project":"Elliott AI Trader V1","symbol":symbol,"timeframe":timeframe,
           "mode":"SIGNALS_ONLY","decision":"WAIT",
           "reason":"No clear completed 5-wave impulse + ABC structure detected.",
           "last_candle":{"timestamp":last["timestamp"],"close":last["close"]},
           "confirmed_pivots":len(pivots),"pattern":None,
           "risk_notice":"Research candidate only; manually verify chart, spread, news and execution."}
    if not pattern:
        return out
    b, c = pattern["correction"]["B"], pattern["correction"]["C"]
    if pattern["direction"] == "BULLISH" and last["close"] > b and last["close"] > c:
        risk = last["close"] - c
        if risk > 0:
            out.update({"decision":"BUY_CANDIDATE","reason":"Bullish heuristic pattern; latest close broke above B pivot.",
                        "entry_reference":last["close"],"stop_reference":c,
                        "target_reference_1R":last["close"]+risk,"target_reference_2R":last["close"]+2*risk})
    elif pattern["direction"] == "BEARISH" and last["close"] < b and last["close"] < c:
        risk = c - last["close"]
        if risk > 0:
            out.update({"decision":"SELL_CANDIDATE","reason":"Bearish heuristic pattern; latest close broke below B pivot.",
                        "entry_reference":last["close"],"stop_reference":c,
                        "target_reference_1R":last["close"]-risk,"target_reference_2R":last["close"]-2*risk})
    out["pattern"] = pattern
    if out["decision"] == "WAIT":
        out["reason"] = "Pattern found, but confirmation condition is not met."
    return out
