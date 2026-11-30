package rwh.dao;

import rwh.model.HarvestLog;

import java.time.LocalDate;
import java.util.List;

public class HarvestLogDAO implements DAO<HarvestLog> {
    private static final JdbcHelper.RowMapper<HarvestLog> MAPPER = rs -> new HarvestLog(
            rs.getInt("id"), rs.getInt("building_id"), LocalDate.parse(rs.getString("log_date")),
            rs.getDouble("harvested"), rs.getDouble("stored"), rs.getDouble("overflow"));

    @Override
    public int insert(HarvestLog h) {
        return JdbcHelper.insert(
                "INSERT INTO harvest_log(building_id, log_date, harvested, stored, overflow) VALUES(?,?,?,?,?)",
                h.buildingId(), h.date().toString(), h.harvestedL(), h.storedL(), h.overflowL());
    }

    @Override
    public List<HarvestLog> findAll() {
        return JdbcHelper.query("SELECT * FROM harvest_log ORDER BY log_date DESC, id DESC", MAPPER);
    }

    public List<HarvestLog> findByMonth(int year, int month) {
        return JdbcHelper.query("SELECT * FROM harvest_log WHERE log_date LIKE ?", MAPPER,
                JdbcHelper.monthPattern(year, month));
    }

    public List<HarvestLog> findByYear(int year) {
        return JdbcHelper.query("SELECT * FROM harvest_log WHERE log_date LIKE ?", MAPPER,
                JdbcHelper.yearPattern(year));
    }

    @Override
    public void delete(int id) {
        JdbcHelper.update("DELETE FROM harvest_log WHERE id = ?", id);
    }
}
