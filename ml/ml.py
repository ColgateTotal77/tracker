import pandas as pd
import numpy as np
import keras
import os
import tensorflow as tf
import json
from pathlib import Path

TRAIN = True
keras.utils.set_random_seed(42),
OUT = Path(__file__).parent / "out"

def normalize(text):
	result = ""
	prev_digit = False
	prev_space = False
	for ch in text.lower():
		if ch.isdigit():
			if not prev_digit:
				result += "0"
			prev_digit = True
			prev_space = False
			continue
		prev_digit = False
		if (ch.isalpha() or ch == '%' or ch == "'"):
			result += ch
			prev_space = False
		elif not prev_space:
			result += " "
			prev_space = True
	return result		

def clues(text):
	out = []
	for word in normalize(text).split():
		out.append("w:" + word)
		with_markers = '<' + word + '>'
		for n in (2, 3, 4):
			for i in range(len(with_markers) - n + 1):
				out.append(with_markers[i:i+n])
	return out		

BUCKETS = 131072
MAX_LEN_OF_CLUES = 160

def fnv1a32(data):
    h = 0x811C9DC5
    for byte in data:
        h ^= byte
        h = (h * 0x01000193) & 0xFFFFFFFF
    return h

def page_number(clue):
    return 1 + fnv1a32(clue.encode("utf-8")) % (BUCKETS - 1)

def clue_ids(text):
	return [page_number(clue) for clue in clues(text)]

def padded_clue_ids(text):
	ids = clue_ids(text)[:MAX_LEN_OF_CLUES]
	return ids + [0] * (MAX_LEN_OF_CLUES - len(ids))

df = pd.read_parquet("/mnt/win-e/projects/tracker/my_ml/datasets/processed/dataset_best.parquet")
val_df = df.loc[df["split"] == "val"]
VAL = list(zip(val_df["text"], val_df["label"]))
categories = sorted(df["label"].unique())

def to_arrays(data):
	x = np.array([padded_clue_ids(text) for text, _ in data], dtype=np.int32)
	y = np.array([categories.index(category) for _, category in data], dtype=np.int32)
	return x, y

x_val, y_val = to_arrays(VAL)

if TRAIN:
	categories_len = len(categories)

	train_df = df.loc[df["split"] == "train"]
	DATA = list(zip(train_df["text"], train_df["label"]))
	x_train, y_train = to_arrays(DATA)

	model = keras.Sequential([
	    keras.Input((MAX_LEN_OF_CLUES,), dtype="int32"),
	    keras.layers.Embedding(BUCKETS, categories_len, mask_zero=True),
	    keras.layers.GlobalAveragePooling1D(),
	    keras.layers.Softmax(),
	])

	model.compile(keras.optimizers.Adam(0.05), "sparse_categorical_crossentropy", metrics=["accuracy"])
	model.fit(x_train, y_train, validation_data=(x_val, y_val), epochs=3, batch_size=64, verbose=2)

	os.makedirs(OUT, exist_ok=True)

	converter = tf.lite.TFLiteConverter.from_keras_model(model)
	converter.optimizations = {tf.lite.Optimize.DEFAULT}

	tflite_bytes = converter.convert()
	assert isinstance(tflite_bytes, bytes)

	with open(str(OUT / "categorizer.tflite"), "wb") as f:
		f.write(tflite_bytes)
	print("size MB:", len(tflite_bytes) / 1e6)

	with open("out/labels.json", "w", encoding="utf-8") as f:
		json.dump({"classes": categories, "buckets": BUCKETS,"max_len": MAX_LEN_OF_CLUES, "ngrams": [2, 3, 4]}, f, ensure_ascii=False, indent=1)

interpreter = tf.lite.Interpreter(model_path=str(OUT / "categorizer.tflite"))
interpreter.allocate_tensors()
inp = interpreter.get_input_details()[0]["index"]
out = interpreter.get_output_details()[0]["index"]

def predict(row):
    interpreter.set_tensor(inp, row[None])
    interpreter.invoke()
    return interpreter.get_tensor(out)[0]

def accuracy(x, y):
    best = np.array([predict(row).argmax() for row in x])

    per_category = { category: float((best[y == i] == i).mean()) for i, category in enumerate(categories) }

    return {
        "overall": float((best == y).mean()),
        "category": per_category,
    }

print(accuracy(x_val, y_val))