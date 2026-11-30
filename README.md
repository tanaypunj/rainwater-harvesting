# Rainwater Harvesting & Groundwater Recharge Monitoring System

Java 17+ | JavaFX 21 | SQLite (JDBC) | Maven

## Run
```
mvn javafx:run
```
Click **Load sample data** (top right) for a ready-made demo, or register your own buildings.
The database file `rwh.db` is created in the working directory on first launch.

Console check of the core logic (no JavaFX / DB needed):
```
mvn compile
java -cp target/classes rwh.ConsoleDemo
```

## How it maps to the requirements
| # | Requirement | Where |
|---|---|---|
| 1 | Register buildings and roof areas | `BuildingTab`, `BuildingDAO`, `Building`, `RoofSurface` subclasses |
| 2 | Record rainfall | `RainfallTab`, `RainfallDAO`, `TankService.recordRainfall` |
| 3 | Estimate harvest potential | `HarvestCalculator` (area x rainfall x coefficient), live estimate in `RainfallTab` |
| 4 | Tank capacity and levels | `StorageTank`, `TankTab`, `TankDAO` |
| 5 | Record usage | `UsageTab`, `TankService.recordUsage`, `UsageDAO` |
| 6 | Overflow and utilization | `StorageTank.addWater` returns overflow; `HarvestLog`; `TankTab` |
| 7 | Monthly reports | `ReportService`, `ReportTab`, `FileExporter` (CSV/TXT) |

## Java concepts used
- **Constructors / this**: `Building`, `StorageTank` (chained constructors with `this(...)`)
- **static / final**: `DBConnection`, `HarvestCalculator` constants, final fields in models
- **Method overloading**: `HarvestCalculator.calculate(...)` (3 forms), `TankService.recordRainfall(...)` (2 forms)
- **Inheritance**: `RoofSurface` -> `ConcreteRoof`, `MetalRoof`, `TileRoof`
- **Interfaces**: `Calculable`, `Reportable`, generic `DAO<T>`
- **Arrays**: `double[12]` yearly totals, readings array in the calculator
- **Collections**: `List`, `Map`, streams/`Collectors.groupingBy` in `ReportService`
- **Exceptions**: `InvalidInputException`, `InsufficientWaterException`, `DataAccessException`
- **File handling**: `FileExporter` (try-with-resources, `PrintWriter`)
- **JDBC**: `DBConnection`, `JdbcHelper`, five DAOs, SQLite schema
- **JavaFX**: `TabPane` with five tabs, `TableView`, `BarChart`, `ProgressBar`, `FileChooser`

## Package layout
```
rwh/model  rwh/service  rwh/dao  rwh/util  rwh/exception  rwh/ui
```
