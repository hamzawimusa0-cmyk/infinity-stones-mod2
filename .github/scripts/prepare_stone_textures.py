from pathlib import Path
from PIL import Image

ROOT = Path("src/main/resources/assets/infinity_stones/textures/item")
STONES = ("power_stone", "reality_stone", "time_stone", "space_stone", "soul_stone")

for name in STONES:
    path = ROOT / f"{name}.png"
    image = Image.open(path).convert("RGBA")
    alpha = image.getchannel("A")
    bounds = alpha.getbbox()
    if not bounds:
        raise RuntimeError(f"{path} has no visible pixels")

    stone = image.crop(bounds)
    # Keep the original square texture canvas, but use almost all of it for the stone.
    canvas_size = max(image.size)
    target = int(canvas_size * 0.92)
    scale = min(target / stone.width, target / stone.height)
    size = (max(1, round(stone.width * scale)), max(1, round(stone.height * scale)))
    stone = stone.resize(size, Image.Resampling.NEAREST)

    canvas = Image.new("RGBA", image.size, (0, 0, 0, 0))
    position = ((canvas.width - stone.width) // 2, (canvas.height - stone.height) // 2)
    canvas.alpha_composite(stone, position)
    canvas.save(path)
    print(f"Prepared {name}: crop={bounds}, output={canvas.size}, stone={size}")
