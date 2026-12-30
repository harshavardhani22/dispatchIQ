import os
import re
from pathlib import Path
from typing import List
from fastapi import FastAPI
from pydantic import BaseModel, Field

app = FastAPI(title="DispatchIQ AI Service", version="1.0.0")
DOCS_DIR = Path(__file__).parent / "docs"
STOP = {"what","when","where","which","should","could","would","there","their","about","with","from","this","that","have","does","delivery","shipment","need","your","how","for","the","and","are"}

class AskRequest(BaseModel):
    question: str = Field(min_length=3, max_length=1200)
    top_k: int = Field(default=3, ge=1, le=6)

class Source(BaseModel):
    title: str
    section: str
    excerpt: str

class AskResponse(BaseModel):
    answer: str
    sources: List[Source]
    mode: str

class RiskRequest(BaseModel):
    days_until_due: int
    status: str = "IN_TRANSIT"
    exception_count: int = 0
    missed_scan_hours: int = 0

def load_chunks():
    chunks = []
    for path in DOCS_DIR.glob("*.md"):
        text = path.read_text(encoding="utf-8")
        current = "General"
        buffer = []
        for line in text.splitlines():
            if line.startswith("#"):
                if buffer:
                    chunks.append({"title": path.stem.replace("_", " ").title(), "section": current,
                                   "text": " ".join(buffer).strip()})
                    buffer = []
                current = line.lstrip("#").strip()
            elif line.strip():
                buffer.append(line.strip())
        if buffer:
            chunks.append({"title": path.stem.replace("_", " ").title(), "section": current,
                           "text": " ".join(buffer).strip()})
    return chunks

CHUNKS = load_chunks()

def terms(text):
    return [w for w in re.findall(r"[a-zA-Z0-9]+", text.lower()) if len(w) > 2 and w not in STOP]

def retrieve(question, top_k=3):
    q = set(terms(question))
    scored = []
    for c in CHUNKS:
        words = terms(c["section"] + " " + c["text"])
        if not words:
            continue
        unique = set(words)
        overlap = len(q & unique)
        # Small phrase and title bonuses; simple lexical retrieval for a transparent starter.
        title_terms = set(terms(c["title"] + " " + c["section"]))
        score = overlap / max(1, len(q)) + 0.2 * len(q & title_terms)
        if score > 0:
            scored.append((score, c))
    return [c for _, c in sorted(scored, key=lambda x: x[0], reverse=True)[:top_k]]

@app.get("/health")
def health():
    return {"status": "ok", "documents_loaded": len(CHUNKS), "llm_enabled": bool(os.getenv("OPENAI_API_KEY"))}

@app.post("/ask", response_model=AskResponse)
def ask(req: AskRequest):
    found = retrieve(req.question, req.top_k)
    if not found:
        return AskResponse(answer="I couldn't find relevant guidance in the included logistics SOPs. Please consult an operations lead or add a policy document that covers this scenario.", sources=[], mode="retrieval-only")
    sources = [Source(title=c["title"], section=c["section"], excerpt=c["text"][:420]) for c in found]
    api_key = os.getenv("OPENAI_API_KEY")
    if api_key:
        try:
            from openai import OpenAI
            client = OpenAI(api_key=api_key)
            context = "\n\n".join(f"[{i+1}] {c['title']} / {c['section']}: {c['text']}" for i,c in enumerate(found))
            completion = client.chat.completions.create(
                model=os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
                temperature=0.1,
                messages=[
                    {"role":"system","content":"You are a logistics operations assistant. Answer only using the provided policy excerpts. Cite supporting sources using [1], [2], etc. If evidence is insufficient, say so. Do not claim to have changed shipment data or taken actions."},
                    {"role":"user","content":f"Question: {req.question}\n\nPolicy excerpts:\n{context}"}
                ]
            )
            answer = completion.choices[0].message.content or "No answer returned."
            return AskResponse(answer=answer, sources=sources, mode="llm+rAG")
        except Exception as exc:
            # Fall through to a transparent retrieval-only answer; do not expose secrets or provider details.
            pass
    answer = "I found the following policy guidance relevant to your question:\n\n" + "\n\n".join(
        f"• {c['section']}: {c['text']}" for c in found
    ) + "\n\nThis is a retrieval-only response, not a generated operational decision. Verify the policy and shipment facts before acting."
    return AskResponse(answer=answer, sources=sources, mode="retrieval-only")

@app.post("/risk")
def risk(req: RiskRequest):
    # Transparent heuristic baseline. Not a trained predictive model.
    score = 10
    score += max(0, min(35, -req.days_until_due * 12))
    score += min(25, req.exception_count * 12)
    score += min(25, int(req.missed_scan_hours / 2))
    if req.status.upper() == "DELAYED": score += 25
    if req.status.upper() == "EXCEPTION": score += 30
    if req.status.upper() == "DELIVERED": score = 0
    score = min(100, max(0, score))
    band = "HIGH" if score >= 65 else "MEDIUM" if score >= 35 else "LOW"
    return {"score": score, "band": band, "method": "rule-based baseline", "warning": "Not a trained ML prediction; validate against real historical data before operational use."}
