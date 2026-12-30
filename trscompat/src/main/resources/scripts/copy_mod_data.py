import shutil

# pack assets & data into the datapack so it sits on top
shutil.copytree(
    "data",
    "datapack/data",
    dirs_exist_ok=True,
)

shutil.copytree(
    "assets",
    "datapack/assets",
    dirs_exist_ok=True,
)
