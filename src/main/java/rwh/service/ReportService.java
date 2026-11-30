package rwh.service;

import rwh.dao.BuildingDAO;
import rwh.dao.HarvestLogDAO;
import rwh.dao.RainfallDAO;
import rwh.dao.TankDAO;
import rwh.dao.UsageDAO;
import rwh.model.*;

import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Builds the monthly water harvesting report (per building and totals). */
public class ReportService implements Reportable {
    private final BuildingDAO buildingDao;
    private final RainfallDAO rainfallDao;
    private final TankDAO tankDao;
    private final UsageDAO usageDao;
    private final HarvestLogDAO logDao;

    public ReportService(BuildingDAO buildingDao, RainfallDAO rainfallDao, TankDAO tankDao,
                         UsageDAO usageDao, HarvestLogDAO logDao) {
        this.buildingDao = buildingDao;
        this.rainfallDao = rainfallDao;
        this.tankDao = tankDao;
        this.usageDao = usageDao;
        this.logDao = logDao;
    }

    /** One summary row per building for the chosen month. */
    public List<MonthlySummary> monthlySummaries(int year, int month) {
        List<HarvestLog> logs = logDao.findByMonth(year, month);
        Map<Integer, Double> rain = rainfallDao.findByMonth(year, month).stream()
                .collect(Collectors.groupingBy(RainfallRecord::buildingId,
                        Collectors.summingDouble(RainfallRecord::rainfallMm)));
        Map<Integer, Double> used = usageDao.findByMonth(year, month).stream()
                .collect(Collectors.groupingBy(UsageRecord::buildingId,
                        Collectors.summingDouble(UsageRecord::litres)));
        Map<Integer, StorageTank> tanks = tankDao.findAll().stream()
                .collect(Collectors.toMap(StorageTank::getBuildingId, Function.identity()));

        List<MonthlySummary> rows = new ArrayList<>();
        for (Building b : buildingDao.findAll()) {
            double harvested = sum(logs, b.getId(), 0);
            double stored = sum(logs, b.getId(), 1);
            double overflow = sum(logs, b.getId(), 2);
            StorageTank t = tanks.get(b.getId());
            rows.add(new MonthlySummary(b.getName(),
                    rain.getOrDefault(b.getId(), 0.0), harvested, stored,
                    used.getOrDefault(b.getId(), 0.0), overflow,
                    t == null ? 0 : t.getUtilizationPercent()));
        }
        return rows;
    }

    private static double sum(List<HarvestLog> logs, int buildingId, int field) {
        double total = 0;
        for (HarvestLog l : logs) {
            if (l.buildingId() != buildingId) continue;
            total += switch (field) {
                case 0 -> l.harvestedL();
                case 1 -> l.storedL();
                default -> l.overflowL();
            };
        }
        return total;
    }

    /** Harvested litres per month for a year (index 0 = January). */
    public double[] yearlyHarvest(int year) {
        double[] totals = new double[12];
        for (HarvestLog l : logDao.findByYear(year)) totals[l.date().getMonthValue() - 1] += l.harvestedL();
        return totals;
    }

    /** Used litres per month for a year (index 0 = January). */
    public double[] yearlyUsage(int year) {
        double[] totals = new double[12];
        for (UsageRecord u : usageDao.findByYear(year)) totals[u.date().getMonthValue() - 1] += u.litres();
        return totals;
    }

    @Override
    public String generateReport(int year, int month) {
        List<MonthlySummary> rows = monthlySummaries(year, month);
        StringBuilder sb = new StringBuilder();
        sb.append("MONTHLY WATER HARVESTING REPORT - ")
          .append(Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)).append(' ').append(year)
          .append("\n").append("=".repeat(100)).append('\n');
        sb.append(String.format("%-24s %10s %12s %12s %12s %12s %8s%n",
                "Building", "Rain (mm)", "Harvest (L)", "Stored (L)", "Used (L)", "Overflow (L)", "Tank %"));
        sb.append("-".repeat(100)).append('\n');

        double rain = 0, harvest = 0, stored = 0, used = 0, overflow = 0, utilSum = 0;
        for (MonthlySummary r : rows) {
            sb.append(String.format("%-24s %10.1f %,12.0f %,12.0f %,12.0f %,12.0f %7.1f%%%n",
                    trim(r.buildingName(), 24), r.rainfallMm(), r.harvestedL(), r.storedL(),
                    r.usedL(), r.overflowL(), r.tankUtilizationPercent()));
            rain += r.rainfallMm(); harvest += r.harvestedL(); stored += r.storedL();
            used += r.usedL(); overflow += r.overflowL(); utilSum += r.tankUtilizationPercent();
        }
        sb.append("-".repeat(100)).append('\n');
        sb.append(String.format("%-24s %10.1f %,12.0f %,12.0f %,12.0f %,12.0f %7.1f%%%n",
                "TOTAL", rain, harvest, stored, used, overflow, rows.isEmpty() ? 0 : utilSum / rows.size()));
        sb.append('\n');
        if (harvest > 0) {
            sb.append(String.format("Storage efficiency : %.1f%% of harvested water was stored%n", stored / harvest * 100));
            sb.append(String.format("Overflow           : %,.0f L (%.1f%%) - route to a recharge pit/well to restore groundwater%n",
                    overflow, overflow / harvest * 100));
        } else {
            sb.append("No rainfall harvested in this month.\n");
        }
        sb.append("Average current tank utilization shown in the Tank % column.\n");
        return sb.toString();
    }

    private static String trim(String s, int max) { return s.length() <= max ? s : s.substring(0, max - 1) + "~"; }
}
