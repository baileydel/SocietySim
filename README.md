# SocietySim

A 2D village simulation written in Java with LWJGL and OpenGL. Villagers run
on their own: they farm, bake, chop trees, mine stone, eat and sleep, while you
watch, speed up time, and give the occasional order.

![The starting village: a house, a farm, trees, stones and the debug overlay](docs/screenshot.png)

This is an unfinished prototype.

## What it simulates

The world starts with one village containing a walled house, a farm with four
plots, and two farmers carrying wheat seeds. Trees and stones are scattered
around it.

- **Villagers** have hunger, health, stamina and happiness. A villager whose
  hunger reaches 100% dies.
- **Farming:** villagers plant wheat in farm plots and harvest it when it has
  grown.
- **Food:** a hungry villager bakes bread from wheat if it can, and otherwise
  eats whatever food it is carrying.
- **Gathering:** trees give wood, sticks and, for the rare fruit tree, apples.
  Stones give cobblestone and shrink as they are mined.
- **Sleep:** villagers sleep between 22:00 and 06:00.
- **Time:** a calendar tracks minutes, days, months, years and seasons. One
  in-game minute is 5 ticks, and the simulation runs at 20 ticks per second at
  1x speed.

Each villager has a "brain" that collects candidate tasks from its behaviours
and its job, then picks one by priority. It commits to a task for a while
rather than switching constantly. Movement uses A* pathfinding over a grid, and
walls block movement.

## Requirements

- JDK 8 or newer (tested with JDK 17)
- A GPU with OpenGL support

Maven is not needed; the Maven wrapper is included. LWJGL natives are selected
automatically for Windows, Linux and macOS. Only Windows has been tested.

## Build and run

Run both commands from the repository root. The game loads its textures from
`src/main/resources` by relative path, so it will not find them from any other
directory.

```
./mvnw clean package
java -jar target/societysim-1.0-SNAPSHOT.jar
```

On macOS, GLFW needs the first thread:

```
java -XstartOnFirstThread -jar target/societysim-1.0-SNAPSHOT.jar
```

There are no automated tests.

## Controls

### Camera

| Input | Action |
|---|---|
| `W` `A` `S` `D` | Pan (hold `Shift` to pan faster) |
| Left-drag, middle-drag, or `Shift` + right-drag | Pan |
| Scroll wheel, `+` / `-` | Zoom |
| `R` | Reset the camera |
| `F` | Follow the selected villager |
| `M` | Toggle smooth panning |

### Time

| Input | Action |
|---|---|
| `Space` | Pause or resume |
| `1` `2` `3` `4` | Set speed to 1x, 2x, 4x, 8x |
| Buttons at the top of the window | Pause, and cycle the speed |

### Interaction

| Input | Action |
|---|---|
| Left-click | Select a villager, building, farm plot, tree or stone |
| Hover | Show a tooltip for the object under the cursor |
| Right-click, with a villager selected | Send the villager to that spot |
| Right-click, with a tree or stone selected | Order the nearest villager to harvest or mine it |
| Double-click a villager, then drag | Drag the villager around |
| `Shift` + `W` | Toggle wall placement; left-click then places walls |

### Debug

| Input | Action |
|---|---|
| `F3` | Debug overlay |
| `F4` | Detailed rendering stats |
| `F5` | World stats |
| `F6` | Frustum culling stats |
| `F7` | Force trackpad zoom mode |
| `F8` | Print pathfinding stats and rebuild the grid |
| `P` | Progress bars |
| `T` | Villager paths |
| `C` | Frustum culling |

## Code layout

Everything is under `src/main/java/com/example/societysim/`.

| Package | Contents |
|---|---|
| `engine` | Window, camera, simulation tick loop, calendar, keyboard and mouse input |
| `world` | The game world and the manager that spawns trees and stones |
| `entity` | Villagers and inventories |
| `ai` | The brain and the behaviours that propose tasks |
| `tasks` | Units of work: plant, harvest, cook, eat, sleep, mine, chop, wander |
| `job` | Farmer and baker jobs |
| `buildings` | Village, house, farm and farm plots |
| `objects` | Trees, stones and walls |
| `items` | Wheat, bread, apples, wood, sticks, cobblestone |
| `pathfinding` | A* pathfinder and its grid |
| `rendering` | Batched OpenGL renderer, shaders, text, frustum culling, debug overlay |
| `ui` | Buttons, tooltips, selection and inventory grids |
