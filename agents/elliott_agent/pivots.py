def confirmed_pivots(candles, left=3, right=3):
    """Fractal pivots confirmed by candles on both sides; no unconfirmed edge pivot."""
    if left < 1 or right < 1:
        raise ValueError("left/right must be >= 1")
    found = []
    for i in range(left, len(candles) - right):
        w = candles[i-left:i+right+1]
        h, lo = candles[i]["high"], candles[i]["low"]
        is_h = all(h >= x["high"] for j, x in enumerate(w) if j != left)
        is_l = all(lo <= x["low"] for j, x in enumerate(w) if j != left)
        if is_h and not is_l:
            found.append({"index": i, "type": "H", "price": h})
        elif is_l and not is_h:
            found.append({"index": i, "type": "L", "price": lo})
    compact = []
    for p in found:
        if not compact or compact[-1]["type"] != p["type"]:
            compact.append(p)
        elif p["type"] == "H" and p["price"] > compact[-1]["price"]:
            compact[-1] = p
        elif p["type"] == "L" and p["price"] < compact[-1]["price"]:
            compact[-1] = p
    return compact
