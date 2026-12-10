# Kiska code khula hai, kya copy ho sakta hai, aur Nijatva aage kya banaye

Yeh file ek imaandar naksha hai: kaun sa app pattern kahan se lena hai, kaun sa code legally
le sakte hain, aur kya cheez bina backend ke ban hi nahi sakti.

## 1. Pehle sach: "source code" ka matlab

| Product | App ka source | Jo asli mein khula hai |
|---|---|---|
| ChatGPT | band (proprietary) | API docs, aur kuch open models/tools (Whisper jaise) |
| Gemini | band | API docs, aur Gemma open-weight models |
| Claude | band | API docs, aur MCP (Model Context Protocol) ka spec + SDK |
| Indus / Sarvam | band | API docs, aur kuch open-weight models Hugging Face par |

Matlab: in chaaron ka app code kahin public nahi hai. Jo "source" milta hai woh teen tarah ka hai —
(1) unke **API ka shape**, (2) unke **open-weight models**, (3) unke **public UI patterns** (jo
dekh kar samajh sakte hain, copy nahi kar sakte).

Jo cheez **sach mein** copy ki ja sakti hai woh hai open-source projects ka code — aur wahi asli
leverage hai (section 4).

## 2. Licence ki seedhi baat

- **MIT / Apache-2.0** (Open WebUI, LibreChat, AnythingLLM, llama.cpp, Continue, Cline): code le
  sakte hain, bas attribution aur licence copy rakhni padegi. Nijatva Apache-2.0 hai, to seedha fit.
- **AGPL** (Jan, SillyTavern jaise): code le kar app bechna matlab poora source publish karna —
  isliye inhe sirf **padhne** ke liye rakhein, copy karne ke liye nahi.
- **Proprietary** (ChatGPT, Gemini, Claude, Indus apps): code nahi, sirf pattern. Unka UI dekh kar
  apna implementation likhna theek hai; unka code/asset uthana nahi.

## 3. Kaun sa pattern kahan se

| Pattern | Kahan se seekha | Nijatva mein halat |
|---|---|---|
| Chat shell: drawer + threads + composer | ChatGPT | ban chuka (0.13) |
| Streaming, stop, regenerate, edit-and-resend | ChatGPT | ban chuka (0.14, 0.20) |
| Attachment sheet (Camera/Photos/Files) | ChatGPT | ban chuka (0.7) |
| "Think harder" jaise per-message effort | ChatGPT | ban chuka (0.18) |
| Model picker + "why this model" | Open WebUI / Perplexity | Auto routing ban chuka (0.17) |
| Multi-provider profiles | LibreChat / Jan | ban chuka (0.12) |
| Local model hub (download, hash, licence, RAM) | Jan / LM Studio | ban chuka (0.15) |
| On-device OCR | koi bhi (Tesseract) | ban chuka (0.23) |
| Projects / library / export | Claude Projects | aadha (folders + export) |
| MCP tools (user-approved) | Claude ka MCP spec | nahi bana — bada kaam, par rasta saaf |
| Deep research with citations | Gemini / Perplexity | nahi bana — search API chahiye |

## 4. Wo projects jinka code sach mein padhna chahiye

| Project | Licence | Kya seekhne ko milega |
|---|---|---|
| **llama.cpp** | MIT | on-device inference; hamara `LlamaRuntime` isi ke upar baithna hai |
| **Open WebUI** | BSD-3 | multi-provider UI, model switch, tools |
| **LibreChat** | MIT | conversation schema, provider adapters |
| **AnythingLLM** | MIT | documents + RAG ka dhaancha |
| **Cline / Continue** | Apache-2.0 | agent loop, diff preview, approval gates |
| **MCP servers** | MIT | tool calling ka standard |

Inmein se har ek ka code padh kar hum **pattern** le sakte hain, aur MIT/Apache wale ka code seedha
bhi (attribution ke saath).

## 5. Kya bana sakte hain, kya nahi

**Bana sakte hain (client-side, aaj ke architecture mein):**
- llama.cpp se on-device inference (sabse bada gap)
- BYOK search (user ki apni Brave/Tavily key) + citations
- PDF/DOCX text extraction
- MCP client (tools, user approval ke saath)
- Landscape/tablet layout, in-thread search, export-all
- Usage/cost estimate, per-chat model, memory (local, user-controlled)

**Backend ke bina nahi bana sakte:**
- Accounts, cross-device sync, shared links
- Server-side web research (bina user ki key ke)
- Image/video generation, voice cloning
- Billing, usage limits, teams
- Multi-agent orchestration (bina server ke bharosemand nahi)

**Kabhi nahi bana sakte (ya nahi banana chahiye):**
- Apna frontier model train karna — solo developer ke budget se bahar
- Play Services wale SDK — store index reject karta hai
- Kisi ka proprietary code/assets uthana

## 6. Nijatva ke liye kram (jo bacha hai)

1. **llama.cpp** — `LlamaRuntime` ke peeche asli engine. Iske bina "model download karke chalao" adhoora hai.
2. **BYOK search** — ek provider (Brave ya Tavily), citations ke saath.
3. **PDF/DOCX** — asli files jo log paste karte hain.
4. **MCP client** — tools, har call par user ki manzoori.
5. **Release** — keystore, tag, signed APK, phir store index entry.
6. **UI polish** — landscape, in-thread search, export-all.

## 7. Ek seedhi baat

Source code milne se app banana aasan nahi hota — **pattern samajhne se** hota hai. In chaaron apps
ka asli fark unke backend, unke model aur unke data ka hai, code ka nahi. Hamare paas jo cheez unke
paas nahi hai woh yahi hai: **BYOK, no-server, offline-first, Indic-first** — aur wahi rakhna chahiye.
