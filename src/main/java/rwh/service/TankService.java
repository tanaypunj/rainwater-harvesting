package rwh.service;

import rwh.dao.HarvestLogDAO;
import rwh.dao.RainfallDAO;
import rwh.dao.TankDAO;
import rwh.dao.UsageDAO;
import rwh.exception.InsufficientWaterException;
import rwh.exception.InvalidInputException;
import rwh.model.*;

import java.time.LocalDate;

/** Business logic: rainfall -> harvest -> tank -> overflow, and water usage. */
public class TankService {
    private final TankDAO tankDao;
    private final RainfallDAO rainfallDao;
    private final UsageDAO usageDao;
    private final HarvestLogDAO logDao;

    public TankService(TankDAO tankDao, RainfallDAO rainfallDao, UsageDAO usageDao, HarvestLogDAO logDao) {
        this.tankDao = tankDao;
        this.rainfallDao = rainfallDao;
        this.usageDao = usageDao;
        this.logDao = logDao;
    }

    /** Creates a tank for the building, or changes its capacity (level is capped to the new capacity). */
    public StorageTank saveTank(int buildingId, double capacityL) {
        StorageTank existing = tankDao.findByBuilding(buildingId);
        double level = existing == null ? 0 : Math.min(existing.getCurrentLevelL(), capacityL);
        tankDao.insert(new StorageTank(0, buildingId, capacityL, level));   // validates capacity
        return tankDao.findByBuilding(buildingId);
    }

    /** Records rainfall for a given date, fills the tank and logs stored / overflow volumes. */
    public HarvestLog recordRainfall(Building building, LocalDate date, double rainfallMm) {
        if (building == null) throw new InvalidInputException("Select a building");
        if (date == null) throw new InvalidInputException("Select a date");
        if (date.isAfter(LocalDate.now())) throw new InvalidInputException("Date cannot be in the future");

        double harvested = HarvestCalculator.calculate(building, rainfallMm);   // validates mm
        StorageTank tank = tankDao.findByBuilding(building.getId());
        double stored;
        double overflow;
        if (tank == null) {                      // no tank: everything is overflow / runoff
            stored = 0;
            overflow = harvested;
        } else {
            overflow = tank.addWater(harvested);
            stored = harvested - overflow;
            tankDao.updateLevel(tank.getId(), tank.getCurrentLevelL());
        }
        rainfallDao.insert(new RainfallRecord(0, building.getId(), date, rainfallMm));
        HarvestLog log = new HarvestLog(0, building.getId(), date, harvested, stored, overflow);
        logDao.insert(log);
        return log;
    }

    /** Overload: rainfall that fell today. */
    public HarvestLog recordRainfall(Building building, double rainfallMm) {
        return recordRainfall(building, LocalDate.now(), rainfallMm);
    }

    /** Draws water from the building's tank. */
    public void recordUsage(Building building, LocalDate date, double litres, String purpose)
            throws InsufficientWaterException {
        if (building == null) throw new InvalidInputException("Select a building");
        if (date == null) throw new InvalidInputException("Select a date");
        if (date.isAfter(LocalDate.now())) throw new InvalidInputException("Date cannot be in the future");
        StorageTank tank = tankDao.findByBuilding(building.getId());
        if (tank == null) throw new InsufficientWaterException("No tank is registered for " + building.getName());
        tank.useWater(litres);
        tankDao.updateLevel(tank.getId(), tank.getCurrentLevelL());
        String p = (purpose == null || purpose.isBlank()) ? "General" : purpose.trim();
        usageDao.insert(new UsageRecord(0, building.getId(), date, litres, p));
    }
}
