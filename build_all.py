import os
import subprocess
import sys
from pathlib import Path
import shutil

os.environ["JAVA_HOME"] = str(Path.home() / ".jdks" / "ms-21.0.10")

# Mods to build. These are the standalone Gradle projects in this repo;
# each ships its own `gradlew` wrapper and `build.gradle`.
# (ordered so that dependencies match)
MOD_FOLDERS = [
    "ARLib",
    "finite_water",

    "aos_core",
    "aos_workshop_expansion",
    "aw_generators",
    "aos_fluid_pump",
    "aos_quarry",
    "better_pipes",
    "aos_steam_engine",
    "aw_vehicles",
    "better_research_station",

    "advRocketry",

    "extra_mineral_indicators",
    "oil_springs"
]
TARGET_DIR = Path("./libs")

TARGET_DIR.mkdir(exist_ok=True)
PROJECT_ROOT = Path(__file__).resolve().parent
os.chdir(PROJECT_ROOT)


def build_one(mod: str):
    wrapper_name = "gradlew.bat" if os.name == "nt" else "gradlew"

    wrapper_path = os.path.abspath(os.path.join(mod, wrapper_name))

    cmd = [wrapper_path, "build"]

    print(f"\n=== Building {mod} ===")
    print(f"$ {wrapper_name} build  (in {mod})")

    result = subprocess.run(cmd, cwd=mod)

    if result.returncode == 0:
        print(f"[+] {mod} built successfully")

        source_path = Path(mod) / "build" / "libs"
        jars = sorted(source_path.glob("*.jar"),key=os.path.getmtime)
        if len(jars) > 1:
            files_to_delete = jars[:-1]
            for old_jar in files_to_delete:
                print(f"    [Deleting old] {old_jar.name}")
                old_jar.unlink()
        jar = jars[-1]
        print(f"[+] Copying: {jar.name} from {mod}")
        shutil.copy2(jar, TARGET_DIR / jar.name)

        return True

    print(f"[-] {mod} build failed (exit code {result.returncode})")
    return False


def build_all_mods():
    print(f"Project root: {PROJECT_ROOT}")
    print(f"Building {len(MOD_FOLDERS)} mod(s): {', '.join(MOD_FOLDERS)}\n")

    failures = []
    for mod in MOD_FOLDERS:
        if not build_one(mod):
            failures.append(mod)

    print("\n" + "=" * 50)
    if failures:
        print(f"Builds failed for: {', '.join(failures)}")
        print(f"({len(MOD_FOLDERS) - len(failures)}/{len(MOD_FOLDERS)} succeeded)")
    else:
        print(f"All {len(MOD_FOLDERS)} mods built successfully!")
    return len(failures) == 0


if __name__ == "__main__":
    success = build_all_mods()
    sys.exit(0 if success else 1)
