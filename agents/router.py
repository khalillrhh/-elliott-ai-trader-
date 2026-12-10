def route(text: str) -> str:
    t = text.lower()
    mapping = {
        "video": ["video", "youtube", "clip", "فيديو", "الفيديو", "فيلم"],
        "website": ["website", "site", "موقع", "متجر", "e-commerce", "landing page"],
        "app": ["android app", "ios app", "mobile app", "تطبيق", "application"],
        "trading": ["trading", "forex", "xauusd", "elliott", "تداول", "ذهب", "فوركس"],
        "research": ["research", "search", "بحث", "قلب", "معلومة", "قارن", "analyse", "analyze"],
        "marketing": ["marketing", "seo", "ads", "تسويق", "إعلانات"],
        "automation": ["automation", "workflow", "أتمتة", "خدمة تلقائية"],
        "desktop": ["open file", "create folder", "desktop", "pc", "الحاسوب", "الكمبيوتر", "ملف"],
    }
    for name, words in mapping.items():
        if any(w in t for w in words):
            return name
    return "general"
