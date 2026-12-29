import os
import subprocess
import sys
from pathlib import Path

os.environ["JAVA_HOME"] = str(Path.home() / ".jdks" / "ms-21.0.10")

# Mods to build. These are the standalone Gradle projects in this repo;
# each ships its own `gradlew` wrapper and `build.gradle`.
MOD_FOLDERS = [
    "ARLib",
    "advRocketry",
    "aos_core",
    "aos_workshop_expansion",
    "aw_generators",
    "aos_fluid_pump",
    "aos_quarry",
    "aos_steam_engine",
    "aw_vehicles",
    "better_pipes",
    "finite_water",
    "better_research_station",
    "extra_mineral_indicators",
    "oil_springs"
]

PROJECT_ROOT = Path(__file__).resolve().parent
os.chdir(PROJECT_ROOT)


def build_one(mod: str):
    wrapper_name = "gradlew.bat" if os.name == "nt" else "gradlew"
    wrapper_path = os.path.abspath(os.path.join(mod, wrapper_name))
    cmd = [wrapper_path, "clean"]
    print(f"\n=== Cleaning {mod} ===")
    result = subprocess.run(cmd, cwd=mod)


def build_all_mods():
    print(f"Project root: {PROJECT_ROOT}")
    print(f"Cleaning {len(MOD_FOLDERS)} mod(s): {', '.join(MOD_FOLDERS)}\n")
    for mod in MOD_FOLDERS:
        build_one(mod)


if __name__ == "__main__":
    build_all_mods()
