def detect_impulse_abc(pivots):
    """Simplified 9-pivot impulse + ABC scan. It is not full Elliott Wave analysis."""
    if len(pivots) < 9:
        return None
    for end in range(len(pivots), 8, -1):
        s = pivots[end-9:end]
        kinds = "".join(x["type"] for x in s)
        if kinds == "LHLHLHLHL":
            p0,p1,p2,p3,p4,p5,a,b,c = s
            w1=p1["price"]-p0["price"]; w3=p3["price"]-p2["price"]; w5=p5["price"]-p4["price"]
            valid = (w1>0 and w3>0 and w5>0 and p2["price"]>p0["price"] and
                     p3["price"]>p1["price"] and p4["price"]>p1["price"] and
                     p5["price"]>p3["price"] and w3>=min(w1,w5) and
                     a["price"]<p5["price"] and b["price"]<p5["price"] and c["price"]<b["price"])
            if valid:
                return {"direction":"BULLISH","wave_lengths":{"1":w1,"3":w3,"5":w5},
                        "correction":{"A":a["price"],"B":b["price"],"C":c["price"]}}
        if kinds == "HLHLHLHLH":
            p0,p1,p2,p3,p4,p5,a,b,c = s
            w1=p0["price"]-p1["price"]; w3=p2["price"]-p3["price"]; w5=p4["price"]-p5["price"]
            valid = (w1>0 and w3>0 and w5>0 and p2["price"]<p0["price"] and
                     p3["price"]<p1["price"] and p4["price"]<p1["price"] and
                     p5["price"]<p3["price"] and w3>=min(w1,w5) and
                     a["price"]>p5["price"] and b["price"]>p5["price"] and c["price"]>b["price"])
            if valid:
                return {"direction":"BEARISH","wave_lengths":{"1":w1,"3":w3,"5":w5},
                        "correction":{"A":a["price"],"B":b["price"],"C":c["price"]}}
    return None
