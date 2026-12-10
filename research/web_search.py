def search_web(query: str, limit: int = 8):
    try:
        from duckduckgo_search import DDGS
    except Exception:
        try:
            from ddgs import DDGS
        except Exception:
            return {"ok": False, "error": "Install optional search package: python -m pip install ddgs", "results": []}
    results = []
    try:
        with DDGS() as ddgs:
            for item in ddgs.text(query, max_results=max(1, min(limit, 12))):
                results.append({
                    "title": item.get("title", ""),
                    "url": item.get("href", item.get("url", "")),
                    "snippet": item.get("body", "")
                })
        return {"ok": True, "results": results}
    except Exception as e:
        return {"ok": False, "error": str(e), "results": []}
