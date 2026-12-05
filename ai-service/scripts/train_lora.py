r"""
Fine-tune Qwen/Qwen3-1.7B with LoRA (PEFT) on the Karnataka-only Soil Health Card dataset.
Designed for 6 GB VRAM GPUs (e.g., RTX 4050 Laptop GPU) using bfloat16 + gradient checkpointing.

Usage:
    .venv\Scripts\python.exe scripts\train_lora.py
"""
import json
import os
import time
from typing import Dict, List

import torch
from peft import LoraConfig, TaskType, get_peft_model
from torch.utils.data import Dataset
from transformers import (
    AutoModelForCausalLM,
    AutoTokenizer,
    Trainer,
    TrainingArguments,
    modeling_utils,
)

# Windows lacks Triton; prevent transformers 5.x from auto-loading liger-kernels during model.train()
modeling_utils.PreTrainedModel.set_use_kernels = lambda self, *args, **kwargs: None

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TRAIN_FILE = os.path.join(ROOT, "data", "karnataka_soil_train.jsonl")
VAL_FILE = os.path.join(ROOT, "data", "karnataka_soil_val.jsonl")
OUTPUT_DIR = os.path.join(ROOT, "models", "karnataka-qwen3-1.7b-lora")
BASE_MODEL = os.environ.get("QWEN_MODEL_NAME", "Qwen/Qwen3-1.7B")
MAX_SEQ_LEN = int(os.environ.get("TRAIN_MAX_LEN", "1024"))
EPOCHS = int(os.environ.get("TRAIN_EPOCHS", "4"))


class ChatJsonlDataset(Dataset):
    def __init__(self, path: str, tokenizer, max_len: int):
        self.samples: List[Dict[str, torch.Tensor]] = []
        with open(path, "r", encoding="utf-8") as f:
            rows = [json.loads(line) for line in f if line.strip()]

        for row in rows:
            msgs = row["messages"]
            prompt_msgs = msgs[:-1]
            full_text = tokenizer.apply_chat_template(
                msgs, tokenize=False, add_generation_prompt=False, enable_thinking=False
            )
            prompt_text = tokenizer.apply_chat_template(
                prompt_msgs, tokenize=False, add_generation_prompt=True, enable_thinking=False
            )

            full_ids = tokenizer(
                full_text, truncation=True, max_length=max_len, add_special_tokens=False
            )["input_ids"]
            prompt_ids = tokenizer(
                prompt_text, truncation=True, max_length=max_len, add_special_tokens=False
            )["input_ids"]

            prompt_len = min(len(prompt_ids), len(full_ids))
            labels = [-100] * prompt_len + full_ids[prompt_len:]

            self.samples.append({
                "input_ids": torch.tensor(full_ids, dtype=torch.long),
                "attention_mask": torch.ones(len(full_ids), dtype=torch.long),
                "labels": torch.tensor(labels, dtype=torch.long),
            })

    def __len__(self):
        return len(self.samples)

    def __getitem__(self, idx):
        return self.samples[idx]


def collate_fn(batch: List[Dict[str, torch.Tensor]], pad_token_id: int) -> Dict[str, torch.Tensor]:
    max_len = max(item["input_ids"].size(0) for item in batch)
    input_ids, attention_mask, labels = [], [], []
    for item in batch:
        pad_len = max_len - item["input_ids"].size(0)
        input_ids.append(torch.cat([item["input_ids"], torch.full((pad_len,), pad_token_id, dtype=torch.long)]))
        attention_mask.append(torch.cat([item["attention_mask"], torch.zeros(pad_len, dtype=torch.long)]))
        labels.append(torch.cat([item["labels"], torch.full((pad_len,), -100, dtype=torch.long)]))
    return {
        "input_ids": torch.stack(input_ids),
        "attention_mask": torch.stack(attention_mask),
        "labels": torch.stack(labels),
    }


def main():
    started = time.time()
    use_cuda = torch.cuda.is_available()
    dtype = torch.bfloat16 if use_cuda else torch.float32
    print(f"Loading base model '{BASE_MODEL}' (cuda={use_cuda}, dtype={dtype})...")

    tokenizer = AutoTokenizer.from_pretrained(BASE_MODEL)
    if tokenizer.pad_token_id is None:
        tokenizer.pad_token = tokenizer.eos_token

    model = AutoModelForCausalLM.from_pretrained(
        BASE_MODEL,
        dtype=dtype,
        low_cpu_mem_usage=True,
    )
    if use_cuda:
        model.to("cuda")

    model.config.use_cache = False
    model.gradient_checkpointing_enable()
    model.enable_input_require_grads()

    lora_config = LoraConfig(
        task_type=TaskType.CAUSAL_LM,
        r=16,
        lora_alpha=32,
        lora_dropout=0.05,
        target_modules=["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"],
        bias="none",
    )
    model = get_peft_model(model, lora_config)
    model.print_trainable_parameters()

    train_ds = ChatJsonlDataset(TRAIN_FILE, tokenizer, MAX_SEQ_LEN)
    val_ds = ChatJsonlDataset(VAL_FILE, tokenizer, MAX_SEQ_LEN)
    print(f"Dataset loaded: {len(train_ds)} train, {len(val_ds)} val samples")

    args = TrainingArguments(
        output_dir=OUTPUT_DIR,
        num_train_epochs=EPOCHS,
        per_device_train_batch_size=1,
        per_device_eval_batch_size=1,
        gradient_accumulation_steps=4,
        learning_rate=2e-4,
        lr_scheduler_type="cosine",
        warmup_steps=6,
        logging_steps=10,
        eval_strategy="epoch",
        save_strategy="no",
        bf16=use_cuda,
        fp16=False,
        optim="adamw_torch",
        report_to="none",
        dataloader_pin_memory=False,
    )

    trainer = Trainer(
        model=model,
        args=args,
        train_dataset=train_ds,
        eval_dataset=val_ds,
        data_collator=lambda b: collate_fn(b, tokenizer.pad_token_id),
    )

    train_result = trainer.train()
    eval_metrics = trainer.evaluate()
    print(f"Training complete in {time.time() - started:.1f}s | train_loss={train_result.training_loss:.4f} | eval_loss={eval_metrics['eval_loss']:.4f}")

    os.makedirs(OUTPUT_DIR, exist_ok=True)
    model.save_pretrained(OUTPUT_DIR)
    tokenizer.save_pretrained(OUTPUT_DIR)
    print(f"Saved Karnataka LoRA adapter to: {OUTPUT_DIR}")


if __name__ == "__main__":
    main()
