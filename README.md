# Terrain Physics Simulator

A Java Swing simulator for dropping spheres onto 3D terrain. The plan is to use an LLM to turn a text prompt into a terrain description, then let users select and drop objects, control the simulation, and save or load scenes.

## User stories and owners

| Owner | User story |
| --- | --- |
| Person A | Describe a landscape and generate terrain. |
| Person B | Pick an object, set its drop speed, and drop it on the mini-map. |
| Person C | Play, pause, stop, rewind, and change simulation speed. |
| Person D | Save a scene and reopen it later. Person D also owns the 3D renderer. |

The planned terrain APIs and shared architecture are described in [plan.md](plan.md). The preview starts on the 48 × 48 Town scene (hills, buildings and trees) with one bowling ball. Heights are in metres and adjacent samples are two metres apart. The scene picker also offers rolling hills, a simple city and a flat 16 × 16 debugging scene.

## Terrain generation plan

The user describes an imagined landscape, such as "rolling hills with a valley" or "a simple city". The LLM returns a JSON list of hills, valleys, ramps, and blocks. Java validates the description and `TerrainBuilder` converts it into a heightmap; the LLM does not generate the height grid directly.

The LLM is the only planned external terrain source. Real-world elevation import and weather integration are outside scope. `LlmTerrainSource` calls OpenRouter's free model router (`openrouter/free`) and reads an OpenRouter key from `LLM_API_KEY`; never commit a key. Set `LLM_MODEL` to use a specific OpenRouter model instead. The prompt panel's Generate button routes through `GenerateTerrainInteractor` to whichever source `AppBuilder` wires up: `LlmTerrainSource` when `LLM_API_KEY` is set, otherwise `OfflineTerrainSource`, so the app still works with no API key.

Generation will run in the background. Invalid responses, timeouts, or network failures will show an error and keep the existing scene. Saved scenes include the heightmap and reopen without an LLM call.

## Current status

- The app supports 3D terrain rendering, camera orbit and zoom, object drops from the mini-map, sphere physics, play/pause/stop, a simulation-speed slider, and JSON scene save/load.
- The prompt panel's Generate button describes a landscape through an LLM (OpenRouter, via `LlmTerrainSource`) when `LLM_API_KEY` is set, or the offline keyword-based source otherwise. Rewind is still planned.
- `SampleTerrains.hills()`, `SampleTerrains.city()` and `SampleTerrains.town()` provide offline terrain for development and tests.
- Terrains can hold buildings and trees (`Obstacle`). Balls bounce off walls, trunks and canopies and can roll on roofs. Buildings are drawn with lit and dark windows, trees with a trunk and round canopy, and both appear on the mini-map.
- A sky is drawn behind the 3D view. It turns with the camera's yaw and tilts with its pitch. Each app start picks a random sky; use the **Sky** picker or **Random sky** at the top right to change it. Switching scenes keeps the chosen sky. The skies are 16 cubemaps plus one panorama, listed in `src/main/resources/texture/skyboxes.txt`. The change-skybox use case lives in `use_case/change_skybox`, `SkyboxRepository` (data_access) reads the index and pictures, and `Skybox`/`SkyboxPanel` (view) draw the sky and the controls.
- The app opens on the Town scene. Use the scene picker at the top to switch to Rolling hills, Simple city or Flat (debug). Saving a scene does not keep its buildings and trees yet.

## Run the preview

1. Open this Maven project in IntelliJ and select JDK 26 as the project SDK.
2. Select **Main** from the IntelliJ run configurations and click **Run**. This configuration enables native access for FlatLaf.
3. **Left-drag** (or middle-drag) in the 3D view to orbit the terrain. Drag sideways to turn (yaw) and vertically to tilt (pitch). Holding **Option** on macOS or **Alt** on other systems while left-dragging also works. With the pointer over the 3D view, scroll physically **down to zoom in** and **up to zoom out** around the terrain centre. The view reverses the wheel input on macOS for Natural scrolling.
4. Pick a preset under **Drop object**, set its downward speed and **Drop height** (0–20 m above the terrain, default 2 m), and click a spot on the mini-map.
5. Click **Play** to roll the ball down the hills, **Pause** to hold its current position, and **Stop** to restore the state captured on the first Play. Play after Pause resumes the same run. Drag the **Speed** slider to run the simulation from 0.25× to 4×; the speed is saved with the scene. Drag **Gravity** to change the downward acceleration for every ball on the next physics tick (0–25 m/s², default 9.81). At zero gravity, airborne balls retain their current velocity. Gravity is also saved with the scene.
6. Use **Save Scene** to export the current scene to JSON and **Load Scene** to reopen it. A successful load pauses the simulation.

## Model View Presenter

Swing calls a listener in the view when the user clicks Save or Load or drags to orbit the scene. The listener immediately calls `ScenePresenter`. For file actions, the presenter opens the chooser through the view and passes the selection to the appropriate controller. The model consists of the save/load interactors, the current scene, and the JSON storage gateway.

The interactor reports success, failure, or a file requiring replacement to the same presenter through its output boundary. The presenter updates `SimulationViewModel`. The view model calls `displayChanged` on the presenter, which calls `display` on the Swing view. Camera movement follows the same display update path and changes only the camera pose.

Person A owns LLM terrain generation, response validation, and the prompt/loading UI. Person D’s renderer and scene files accept a rectangular grid of heights in metres and its cell spacing through the existing terrain mapper.

For terminal builds, set `JAVA_HOME` to JDK 26. On macOS, run `export JAVA_HOME=$(/usr/libexec/java_home -v 26)`. Run `mvn compile exec:java` to launch the app, `mvn test` for the suite or `mvn -Dtest=PlaneTerrainTest test` for the flat-terrain cases.

If the app runs into missing package errors, reload maven and run the application again.

## Code style

`checkstyle.xml` holds the team's style rules: Google Java Style with 4-space indents and underscores allowed in package names. Run `mvn checkstyle:check` to list violations; `mvn verify` runs it too. Violations are reported as warnings and don't fail the build yet. In IntelliJ, the CheckStyle-IDEA plugin already uses this file, so open the **CheckStyle** tool window to check the current file.
