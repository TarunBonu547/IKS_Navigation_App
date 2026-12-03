# Siddhantanav (IKS Navigation App)

Siddhantanav is an Android navigation prototype that combines offline Hyderabad
maps and pedestrian routing with compass/step sensors, a Surya Siddhanta-inspired
solar-heading calibration, and experimental Indian Knowledge Systems (IKS)
navigation displays. It also includes tools for recording field-test data.

This README describes the implementation currently in the repository. Some
astronomical, route-weighting, positioning, and dead-reckoning components are
deliberately simplified prototypes; their presence is not evidence of measured
navigation accuracy or traditional astronomical precision.

## What the app does

- Displays a locally stored Hyderabad map using Mapsforge/VTM.
- Imports a local OpenStreetMap PBF into GraphHopper and calculates pedestrian
  routes without requiring an online routing service.
- Shows a route planner, route alternatives, and a live navigation screen.
- Reads the Android rotation-vector sensor for compass headings and the hardware
  step detector for step counting.
- Offers raw, fixed `+1.85°`, and solar-calibrated heading modes.
- Computes solar position with a pure-Java Surya Siddhanta-inspired model and
  can use a short outdoor aiming session to estimate a local heading offset.
- Records heading, distance, clock-label, and setup observations to CSV for
  later analysis.
- Displays simplified Siddhanta-related calculations and IKS-themed interfaces.

## Current implementation and limitations

The following details matter when interpreting the app or its field-test data:

- The first route is selected from GraphHopper's fastest foot route and returned
  alternatives. The current Siddhanta score is a simple distance adjustment
  implemented in `SiddhantaWeighting`; it uses a fixed northward preference and
  a 5% reward in a narrow bearing range. It is not a custom road-network
  weighting model.
- Live route progress is advanced along the selected route geometry when the
  step detector reports a step. It is not a GPS-matched position or a
  turn-by-turn instruction engine.
- Step count is measured by the device step-detector sensor. Estimated distance
  depends on a user-calibrated stride length; without one, the app cannot
  produce a stride-based distance estimate.
- The default reference point is in Hyderabad (Charminar). The app can attempt
  a cell-tower-based location estimate using its packaged tower table and
  Android permissions; it is not a substitute for a validated GPS fix.
- The active sun lock requires a visible Sun, at least 20 sensor samples, a
  solar altitude between 10° and 60°, a stable heading spread, and a matching
  camera elevation. A successful lock is considered valid for 10 minutes.
- The clock-test dialog records an operator-entered `0` or `3` minute label. It
  does **not** change the Android system clock.
- `SiddhantaCalculator` and `SuryaSiddhantaCalc` contain explicitly simplified
  calculations. The separate `SuryaSiddhantaSolar` implementation drives the
  sun-heading calibration and has JVM tests, but test coverage does not itself
  establish field accuracy.
- The standalone grid and vector pathfinding classes are not the route planner
  used by the app's main navigation flow.

## Repository layout

```text
.
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── assets/           # Cell-tower CSV and route fixture JSON
│       │   ├── java/             # Android screens and navigation/calculation code
│       │   └── res/              # Layouts, menus, icons, strings, and themes
│       ├── test/                 # JVM unit tests
│       └── androidTest/          # Device/emulator tests
├── gradle/                       # Wrapper and dependency version catalog
├── offline-assets/               # Local-only map and routing PBF data (not in Git)
├── analyze_logs.py               # CSV validation and field-test table generation
├── crop_hyderabad_pbf.py         # Optional Hyderabad road-data cropping utility
├── push_offline_assets.ps1       # Copies local offline assets to one ADB device
├── SuryaSiddhantaSolar.java      # Standalone root-level copy of the solar model
└── Siddhantanav_*                # Research paper and project planning materials
```

### Main runtime classes

| Class or package | Responsibility |
|---|---|
| `MainActivity` | Owns the screen/navigation shell, map view, route-selection flow, sensor listeners, step handling, solar-lock workflow, and CSV recording. |
| `RoutingManager` | Imports or loads a local PBF with GraphHopper, maintains the local graph cache, and calculates fastest and alternative foot routes. |
| `HomeDashboardFragment` | Shows system readiness and links to the app's feature screens. |
| `RoutePlannerFragment` | Lets the user select endpoints on the map, calculate routes, choose a route, and begin navigation. |
| `LiveNavigationFragment` | Presents the selected route's active/paused state, remaining route distance, heading, and step count. |
| `CompassFragment`, `CompassDialView` | Display the sensor heading and let the user select a heading method or record a heading trial. |
| `SunCalibrationFragment` | Displays solar position, calibration status/sample progress, and starts a sun lock. |
| `FeatureScreenFragment` | Implements the step-counter/stride workflow, experimental-data export, settings, Siddhanta tools, and About screen. |
| `SolarHeadingCalibrator` | Validates sample count, circular heading spread, solar altitude, and camera elevation; computes and applies the calibration offset. |
| `SuryaSiddhantaSolar` | Pure-Java solar position calculation used by sun calibration. The compiled app uses the copy under `app/src/main/java/...`; the root-level `.java` file is a separate copy. |
| `SiddhantaCalculator`, `SuryaSiddhantaCalc` | Simplified panchanga/ghati/lagna/desantara-style calculations used by existing UI elements. |
| `SiddhantaWeighting` | Applies the current simple directional adjustment when comparing route geometry. |
| `TowerRepository`, `CellPositioningModule` | Load the packaged tower table and support the optional cell-information positioning path. |

### Supporting and prototype code

- `Graph`, `Node`, `Edge`, `MapGrid`, `NavSurface`, `AStarGridFinder`,
  `VectorPathEngine`, and `core/SmartGridEngine` provide graph/grid/pathfinding
  experiments; the main route workflow uses GraphHopper instead.
- `NavigationEngine` contains a separate dead-reckoning and route-snapping
  implementation; the current `MainActivity` flow advances a pointer through
  route points on step events instead.
- `SensorHandler` is an alternative sensor wrapper; the active screen flow
  registers its sensor listeners in `MainActivity`.
- `AROverlayView`, `LandmarkBottomSheet`, `RouteStreamAdapter`, and map/compass
  custom views support UI or secondary map experiments.
- `data/NakshatraData`, `input/InputHandler`, and `core/DirectionCalculator`
  are small calculation/input helpers.
- `app/src/main/java/javax/lang/model/SourceVersion.java` is an Android
  compatibility shim included for the GraphHopper runtime dependency.
- `app/src/main/assets/route_*.json` are route fixtures; the active route
  calculation imports the PBF through GraphHopper rather than reading these
  JSON files.

## Requirements

### Android build

- Windows PowerShell, Android Studio, or another environment capable of running
  the Gradle wrapper.
- JDK 21 (the Gradle daemon toolchain is configured for Java 21).
- Android SDK Platform 36 and a compatible Android Gradle Plugin installation;
  the project pins AGP `9.0.1` and Gradle wrapper `9.2.1`.
- For device deployment: Android platform tools (`adb`) and one authorized
  device. The app declares `minSdk 26` and targets SDK 36.

The repository ignores `local.properties`. Create or update it for your
machine's Android SDK, for example:

```properties
sdk.dir=C\:\\Android\\sdk
```

`gradle.properties` also contains a machine-specific `org.gradle.java.home`
override. If that JDK path does not exist on your machine, update it to a valid
JDK 21 installation or remove the override and configure `JAVA_HOME`. Do not
commit machine-local SDK/JDK paths.

### Offline data

The map and routing data are large local files and are excluded from Git:

- `offline-assets/hyderabad.map` — Mapsforge map file required by the map view.
- `offline-assets/routing_data_city_core.osm.pbf` — optional smaller PBF; used
  first when present.
- `offline-assets/routing_data.pbf` — fallback routing PBF, required by the
  provided asset-push script.

The checked-in `.gitignore` excludes `*.map`, `*.pbf`, and `offline-assets/`.
Obtain or generate these files separately. The app expects the files on the
device at:

```text
/sdcard/Android/data/com.example.iksnavigationapp/files/
```

The app's first GraphHopper initialization imports the preferred PBF and writes
a `graph_hyderabad_v2` cache beside it. Subsequent launches try to load this
cache and will retry a fresh import if an existing cache fails to load. Keep
sufficient free device storage for the input PBF and imported graph.

## Build, test, and install

Run commands from the project root (`IKS_Navigation_App`) in PowerShell:

```powershell
.\gradlew.bat --version
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

Install on a connected device:

```powershell
adb devices
.\gradlew.bat installDebug
adb shell am start -n com.example.iksnavigationapp/.MainActivity
```

The APK is produced under `app/build/outputs/apk/debug/`.

JVM unit tests do not require a phone or the offline map/PBF. Instrumented tests
require an Android device or emulator:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

`RoutingManagerInstrumentedTest` imports or loads the routing PBF and may take
several minutes on its first run; the asset must already be copied into the
app-specific external files directory. It has a 10-minute initialization
timeout.

## Preparing and copying offline data

### Push the local data to one connected device

Place the required files in `offline-assets/`, enable USB debugging, and ensure
exactly one authorized device is listed by `adb devices -l`. Then run:

```powershell
.\push_offline_assets.ps1
```

The script requires `hyderabad.map` and `routing_data.pbf`; it also copies
`routing_data_city_core.osm.pbf` if that optional file exists. It intentionally
stops if it finds zero or more than one authorized ADB device.

To push files manually:

```powershell
$package = "com.example.iksnavigationapp"
$destination = "/sdcard/Android/data/$package/files"
adb shell mkdir -p $destination
adb push .\offline-assets\hyderabad.map "$destination/hyderabad.map"
adb push .\offline-assets\routing_data.pbf "$destination/routing_data.pbf"
adb push .\offline-assets\routing_data_city_core.osm.pbf "$destination/routing_data_city_core.osm.pbf"
```

The last command is optional. If using a single PBF, GraphHopper falls back to
`routing_data.pbf`. The city-core file takes precedence when both are present.

### Crop a road PBF (optional)

`crop_hyderabad_pbf.py` uses `pyosmium` (imported as `osmium`) to select
highway ways intersecting its configured central-Hyderabad bounding box and
write the selected ways and referenced nodes to a smaller PBF:

```powershell
python -m pip install osmium
python .\crop_hyderabad_pbf.py .\input.osm.pbf .\offline-assets\routing_data_city_core.osm.pbf
```

The crop utility does not create the Mapsforge `.map` file; that map must be
obtained or generated separately.

## App screens and user workflows

### Map and route planning

1. Open **Map** or **Route planner**.
2. Select the start and destination by choosing each endpoint and tapping the
   map. The app initially uses a Hyderabad reference location if no location
   fix has been set.
3. Calculate routes after the offline routing engine reports ready.
4. Compare the displayed route cards and select one. The selected route is
   drawn over the local map.
5. Start navigation to enter the live navigation screen.

The map is loaded from `hyderabad.map`; GraphHopper reads one of the PBF files.
Both are needed for a fully usable offline map-and-routing experience.

### Live navigation and step counting

The app requests Activity Recognition permission before registering the Android
step detector. During active navigation, accepted step events update the step
count and advance the navigation pointer through the selected route's geometry.
Navigation can be paused, resumed, recentered, or ended from the live screen.
This is prototype step-based progress, not continuous GPS tracking.

The Step Counter screen can also:

- Count steps for a distance trial.
- Calibrate stride from a known distance; the saved stride is calculated as
  known distance divided by counted steps.
- Record a trial with route ID, known distance, endpoint error, and the
  estimated distance (when a calibrated stride is available).

### Compass and sun calibration

The compass reads the device's rotation-vector sensor. Select one of:

- **Raw** — use the sensor azimuth without an offset.
- **Fixed +1.85°** — add the prototype fixed offset.
- **Sun calibrated** — apply the latest valid solar-calibration offset; if no
  valid lock exists, the displayed heading falls back to raw.

To create a sun lock:

1. Go outdoors when the Sun is visible and between 10° and 60° above the
   horizon. Never look directly at the Sun.
2. Point the rear camera side of the phone toward the Sun and hold it steady
   while the app samples for about two seconds.
3. The calibrator requires at least 20 samples, a heading spread no greater
   than 3°, and—when camera elevation samples are available—agreement with the
   computed solar altitude within 6°.
4. A successful lock computes the wrapped difference between solar azimuth and
   the circular mean of camera aim azimuth samples. The result is retained in
   memory and is valid for up to 10 minutes.

The calibration coordinates come from the selected start point or the
Charminar fallback. The lock is therefore local to those coordinates and the
phone's current magnetic environment; recalibrate after significant movement
or when the lock expires.

### Siddhanta and experimental-data screens

The Siddhanta tools display current calculations from the existing calculator
classes. Their simplified algorithms and assumptions are documented in the
source; treat the displays as prototype output, not validated almanac data.

Experimental data supports:

- **Heading trials:** one sensor sample is recorded with raw, fixed-offset, and
  calibrated headings, along with the entered route ID, trial ID, true bearing,
  solar position, lock validity, coordinates, and selected mode.
- **Distance trials:** records step count, true distance, endpoint error,
  observed stride (`true distance / steps`), and estimated distance using the
  saved calibrated stride when available.
- **Clock tests:** records the entered `0` or `3` minute condition label,
  calibration offset, and solar position. It does not alter the device clock.
- **Setup:** records device/app version, device placement, test site, and
  optional notes once for a test session.

## CSV storage, export, and analysis

CSV files are written to the app-specific external files directory, normally:

```text
/sdcard/Android/data/com.example.iksnavigationapp/files/
```

The analysis script expects these exact filenames and headers:

| File | Recorded data |
|---|---|
| `heading_test.csv` | `timestamp,trial_id,route_id,true_bearing,raw_az,fixed185_az,calibrated_az,sun_az,sun_alt,offset,lock_ok,lat,lon,selected_method` |
| `distance_test.csv` | `timestamp,trial_id,route_id,steps,true_distance_m,end_error_m,stride_m,est_distance_m` |
| `clock_test.csv` | `timestamp,clock_error_min,offset_deg,sun_az,sun_alt` |
| `setup_test.csv` | `timestamp,device_model,android_version,app_version,placement,site,notes` |

Pull the app files to a local folder (replace the example destination as
needed):

```powershell
adb pull /sdcard/Android/data/com.example.iksnavigationapp/files .\field-logs
```

`analyze_logs.py` uses `pandas`, validates that all four CSVs and their headers
are present, then writes heading, distance, and clock summary tables to
`analysis_out/tables.md`:

```powershell
python -m pip install pandas
python .\analyze_logs.py .\field-logs
```

The heading report keeps raw and fixed-offset rows even without a valid lock,
but excludes rows without `lock_ok=1` from calibrated-heading statistics. The
distance report calculates percentage error from the logged estimated and true
distances. The clock report compares offsets against the circular mean of
zero-minute-label rows. Missing or schema-mismatched CSVs are reported as
errors rather than silently analyzed.

The app can also export existing CSVs from the Experimental Data screen to the
device's `Download/iks_logs/` folder.

## Tests

- `ExampleUnitTest` — basic JVM test.
- `SuryaSiddhantaSolarTest` — checks the solar position for Hyderabad at
  `2026-12-01T03:00:00Z` against the expected approximate azimuth and altitude.
- `SolarHeadingCalibratorTest` — covers circular averaging, wrapping, invalid
  sun altitude, sample spread, and camera elevation checks.
- `FeatureNavigationInstrumentedTest` — checks that dashboard cards open their
  corresponding feature fragments.
- `RoutingManagerInstrumentedTest` — initializes the offline routing engine
  and requests a route between known Hyderabad points; requires the PBF on the
  test device.

Run JVM tests with `.\gradlew.bat testDebugUnitTest`; run device tests with
`.\gradlew.bat connectedDebugAndroidTest`.

## Research and other project files

- `Siddhantanav_Revised_Paper.docx` and `Siddhantanav_Task_Plan.*` are research
  and workflow documents, not build inputs.
- Root-level screenshots are validation/research artifacts and are not needed
  to build or run the application.
- `analysis_out/` is generated output and is ignored by Git.
- `test_bom.txt` is a small repository-side test artifact, not an app runtime
  dependency.

## Troubleshooting

| Symptom | Check |
|---|---|
| Gradle cannot find Java or reports a missing `jlink` | Confirm JDK 21 is installed, check `JAVA_HOME`, and update/remove the machine-specific `org.gradle.java.home` override in `gradle.properties`. |
| Android SDK is not found | Create a local `local.properties` with the correct `sdk.dir`; do not commit it. |
| Map screen says the map is missing | Push `hyderabad.map` to the app-specific external files directory and relaunch. |
| Routing engine fails to load | Confirm a readable `routing_data_city_core.osm.pbf` or `routing_data.pbf` exists in that directory and that the device has storage for the generated graph cache. Check logcat for `RoutingManager`. |
| Compass or steps are unavailable | Check that the device exposes a rotation-vector sensor or step-detector sensor and that the relevant runtime permission was granted. |
| Sun lock fails | Check Sun visibility and altitude, keep the phone steady, aim the rear camera toward the Sun without looking at it, and verify that the displayed coordinates are appropriate. |
| Log analysis rejects files | Ensure all four expected CSV files were pulled from the app and that their headers match the versions listed above. |

## Dependencies

The Android module uses AndroidX, Material Components, CameraX, Mapsforge/VTM,
GraphHopper, Osmosis PBF support, JTS, and Java library desugaring. Versions are
centralized in `gradle/libs.versions.toml`; module-specific configuration and
dependencies are in `app/build.gradle`.
