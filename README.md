# Dratini Evolution Snake

A Java Swing Snake game built around the **Dratini → Dragonair → Dragonite** evolution line — not a reskin of ordinary Snake. Eating berries levels your Pokémon up: at 10 berries Dratini evolves into Dragonair mid-game, and at 25 berries it becomes Dragonite and wins the game.

![Dratini #147 → Dragonair #148 → Dragonite #149 evolution line](pokemon_dratini_evolution_line-321312501.jpg)

## Preview

<!-- TODO: replace the src below with the https://github.com/user-attachments/assets/... URL obtained by dragging preview.mp4 into a GitHub issue/PR editor (see Preview note in repo) -->
<video controls muted playsinline width="720" src="preview.mp4"></video>

Gameplay video — Dratini evolving into Dragonair at 10 berries. If the player doesn't load, download [preview.mp4](preview.mp4).

## Why this is an evolution game, not ordinary Snake

The progression mirrors Dratini's evolution line above, stage for stage:

| Berries eaten | Stage | In the game |
| --- | --- | --- |
| 0–9 | **Dratini** #147 | Starting form, drawn from the 18 sprites in `src/assets/dratini/` |
| 10 | **Dragonair** #148 | The whole sprite set swaps to `src/assets/dragonair/` (18 sprites) instantly, mid-run — darker blue, wing ears, horn, and orb-tipped tail |
| 25 | **Dragonite** #149 | Win condition: the game ends with *"You became Dragonite!"* and the full Dragonite artwork (`src/assets/dragonite.png`) |

- **Berries are experience.** Each berry grows the body by one segment and increments the score — the same growth that pushes Dratini toward evolution, rather than endless survival scoring.
- **Evolution is a gameplay event, not a colour change.** `EVOLVE_AT = 10` and `WIN_AT = 25` (`src/gamePanel.java:25`) gate two different sprite sets, selected per segment every tick (`src/gamePanel.java:169`). Head (direction + open/closed mouth for 3 ticks after eating), straight, corner, and tail pieces are all chosen from the current stage's set — Dratini gains Dragonair's wings, horn, and tail orb at exactly 10 berries.
- **Dragonite ends the game on purpose.** Dragonite is bipedal with arms and wings, so it cannot be drawn as a segmented snake-body — reaching it is the victory screen, not a third sprite set (see `src/gamePanel.java:304`).
- The `Gemini_Generated_Image*.png` files at the root are the original Dratini/Dragonair sprite sheets the `src/assets/` pieces were cut from; they are not loaded at runtime.

## Manual

1. Run the app using the **Main** run configuration in IntelliJ IDEA (run from the project root — assets and `best-score.txt` are loaded by relative path).
2. Steer with the **arrow keys**. The game starts immediately heading right, and you cannot reverse into yourself.
3. Eat **berries** to grow. Each berry adds one segment and +1 to the score; the head opens its mouth briefly after eating. A short beep plays per berry (silently skipped if no audio device is available).
4. At **10 berries**, Dratini evolves into Dragonair — the whole body changes sprite set without stopping.
5. At **25 berries**, you become Dragonite and win. Press **Replay** to play again.
6. Hitting a wall or your own body ends the game — press **Replay** to restart. The best score is saved to `best-score.txt` and shown on screen.

## Project Structure

```
snake/
├── src/
│   ├── Main.java                  # Application entry point
│   ├── gameFrame.java             # Window setup (JFrame)
│   ├── gamePanel.java             # Game loop, logic, evolution stages, sprites, sound, best score
│   └── assets/
│       ├── dratini/               # 18 Dratini sprites (head/body/corner/tail)
│       ├── dragonair/             # 18 Dragonair sprites (same 18 pieces)
│       ├── berry.png              # Food
│       └── dragonite.png          # Final evolution artwork (win screen)
├── pokemon_dratini_evolution_line-321312501.jpg   # Evolution-line reference used above
├── Gemini_Generated_Image.png     # Source sprite sheet: Dratini
├── Gemini_Generated_Image (1).png # Source sprite sheet: Dragonair
├── preview.mp4
├── best-score.txt                 # Persisted best score
├── snake.iml                      # IntelliJ module configuration
└── README.md
```

## Requirements

- Java 27
- IntelliJ IDEA (or any JDK 27 install, run from the project root)
- No external dependencies — Swing, AWT, and the JDK sound API only
