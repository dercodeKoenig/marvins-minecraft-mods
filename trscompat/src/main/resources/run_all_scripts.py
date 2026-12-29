"""Run every script in scripts/ (recipe generation, tag/recipe removal, ...).

The scripts use paths relative to the resources dir, so this chdirs there
first — it can be run from anywhere:
    python run_all_scripts.py
"""
import importlib
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
os.chdir(HERE)
sys.path.insert(0, os.path.join(HERE, "scripts"))

for fname in sorted(os.listdir(os.path.join(HERE, "scripts"))):
    if fname.endswith(".py"):
        importlib.import_module(fname[:-3])
