import shutil

# Source-of-truth files (tracked by git) -> gitignored datapack output.
# Folder names match the mod's reload-listener paths 1:1, so this is a plain tree copy:
#   better_research_station/research_recipes  -> datapack/data/better_research_station/better_research_station/research_recipes
#   better_research_station/crafting_recipes -> .../crafting_recipes
shutil.copytree(
    "better_research_station",
    "datapack/data/better_research_station/better_research_station",
    dirs_exist_ok=True,
)
