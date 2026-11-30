# Nijatva models — how a variant is actually made

The strategy asks for Nijatva-branded models: Chat, Reason, Code, Hindi, Vision, Research, Mini,
Offline, Embedding, Speech. This file is the honest path from "we want a Nijatva model" to "a file
in the catalogue with a verified hash", including what each step costs.

**The rule this file keeps:** nothing is called a Nijatva model until it exists, is evaluated, and is
distinguishable from its base. A renamed base model is not a variant.

## 1. What a "fork" can mean

| Kind | What it is | What it is good for | Effort |
|---|---|---|---|
| Quantised model | The same weights at 4 or 8 bits | Fitting a phone at all | minutes |
| LoRA adapter | A small trained delta on top of a base | Teaching one behaviour cheaply | hours of GPU |
| Merged model | Base + adapter baked into one file | Shipping the adapter | minutes |
| Fine-tuned model | Full training of the weights | New capability, not just style | days of GPU |
| Distilled model | Small model trained on a big one's outputs | Mobile-sized quality | days, plus data |
| Converted model | Same weights, different runtime format | Android/desktop parity | minutes |
| Runtime fork | Changes to llama.cpp itself | Speed, memory | weeks, C++ |

For a solo developer, **quantisation and LoRA are the only two worth starting with.** Everything
else either costs more than it returns at this scale or needs a team.

## 2. Variant to base model

Every "Nijatva" variant starts as somebody's open weights. This is the mapping that makes sense
today, with the licence that comes with it.

| Nijatva variant | Base | Method | Licence to carry |
|---|---|---|---|
| Nijatva Mini | SmolLM2-360M-Instruct | quantise Q8_0, ship as is | Apache-2.0 |
| Nijatva Chat | Qwen2.5-1.5B-Instruct | LoRA on summarise/rewrite pairs | Apache-2.0 |
| Nijatva Hindi | Project Indus 1.1B **or** Qwen2.5-1.5B | LoRA on Hindi/Hinglish pairs | Indus agreement **or** Apache-2.0 |
| Nijatva Code | Qwen2.5-Coder-1.5B | quantise only; the base is already good | Apache-2.0 |
| Nijatva Reason | Qwen2.5-1.5B | do **not** train reasoning into a 1.5B; route to a cloud reasoning model instead | — |
| Nijatva Vision | none on device | gemma4 / glm5.3-flash through the cloud provider | provider terms |
| Nijatva Embedding | bge-small-en / multilingual-e5-small | ONNX or GGUF, used for local search | MIT / Apache-2.0 |
| Nijatva Speech | whisper.cpp (tiny/base) or the platform TTS | separate module, not this app | MIT |

Two of these are honest *products* today with no training at all: a quantised SmolLM2 as "Mini", and
a quantised Qwen2.5-Coder as "Code". Start there.

## 3. The pipeline, in the order it has to happen

### 3.1 Evaluation first

Before training anything, build the harness (Task 4 of `MODEL_BUILD_PROMPT.md`): 60 golden cases,
ten per job, in English, Hindi and Hinglish, with a fabrication check that fails any answer containing
a number, date or name that is not in the input. Without this, "better" is an opinion.

### 3.2 Data

- 3,000–8,000 examples, JSONL, one object per line: `{"mode": "summarise", "input": "...", "output": "..."}`.
- Sources: public Indic news summaries, your own notes, and synthetic pairs from a strong model —
  every synthetic pair passed through the fabrication check before it is allowed in.
- Split 90/5/5. The test split never appears in training, not even once.

### 3.3 LoRA

```bash
# r=16, alpha=32, lr 1e-4, 2-3 epochs, max_len 2048 — a 1.5B model on one rented GPU
accelerate launch train_lora.py \
  --base Qwen/Qwen2.5-1.5B-Instruct \
  --data nijatva.jsonl --r 16 --alpha 32 \
  --lr 1e-4 --epochs 3 --max-len 2048 \
  --out out/nijatva-chat-lora
```

Cost, honestly: a 1.5B LoRA on 5k examples is roughly 1–3 GPU-hours on a 24 GB card — a few hundred
rupees, not thousands. A 105B model is a different budget entirely and is not a solo project.

### 3.4 Merge, convert, quantise, hash

```bash
python merge_lora.py --base Qwen/Qwen2.5-1.5B-Instruct --adapter out/nijatva-chat-lora --out merged/
python llama.cpp/convert_hf_to_gguf.py merged/ --outfile nijatva-chat-f16.gguf
llama.cpp/build/bin/llama-quantize nijatva-chat-f16.gguf nijatva-chat-q4_k_m.gguf Q4_K_M
sha256sum nijatva-chat-q4_k_m.gguf
```

The hash goes into `ModelCatalog` next to the size. A model without a hash is verified by byte count
only — acceptable for a test build, not for a release.

### 3.5 Prove it beat the base

Run the harness from 3.1 against the base and the variant, same cases, same settings. Publish both
numbers. If the variant does not win by a margin you can see, it does not ship — a model that is only
"ours" is not a product.

## 4. What goes into the app

One entry in `ModelCatalog`:

```java
new Model("nijatva-chat", "Nijatva Chat 1.5B", url, bytes, sha256,
          "1.1 GB · 3 GB RAM · summarise, rewrite, Hindi", ramBytes,
          CHATML, 2048, "Apache-2.0 (Qwen2.5 base) + Nijatva adapter", licenceUrl)
```

Nothing else changes: the licence gate, the hash check, the RAM fit check and the download pipeline
already exist.

## 5. What not to do

- **Do not ship a renamed base.** "Nijatva Hindi" that is plain Qwen is a lie the first Hindi user
  finds out.
- **Do not train reasoning into 1.5B.** Reasoning quality comes from scale; route it to a cloud model
  and say so.
- **Do not redistribute a model whose licence you have not read.** Project Indus requires the
  agreement to travel with the file; Qwen and SmolLM2 are Apache-2.0 and need attribution; Gemma has
  its own terms.
- **Do not quote benchmark numbers you did not run.**

## 6. Order of work, smallest useful first

1. Quantise SmolLM2 and Qwen2.5-Coder, ship them as Mini and Code. No training, one afternoon.
2. Build the evaluation harness. Nothing else is measurable without it.
3. LoRA for Chat on summarise/rewrite. Smallest dataset that can win.
4. Hindi LoRA — after the harness can tell Hindi quality apart.
5. Everything else (Vision, Reason, Embedding, Speech) stays a route to another model until there is
   a reason and a budget.
