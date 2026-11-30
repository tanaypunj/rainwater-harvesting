package rwh.dao;

import rwh.model.RainfallRecord;

import java.time.LocalDate;
import java.util.List;

public class RainfallDAO implements DAO<RainfallRecord> {
    private static final JdbcHelper.RowMapper<RainfallRecord> MAPPER = rs -> new RainfallRecord(
            rs.getInt("id"), rs.getInt("building_id"),
            LocalDate.parse(rs.getString("rain_date")), rs.getDouble("rainfall_mm"));

    @Override
    public int insert(RainfallRecord r) {
        return JdbcHelper.insert("INSERT INTO rainfall(building_id, rain_date, rainfall_mm) VALUES(?,?,?)",
                r.buildingId(), r.date().toString(), r.rainfallMm());
    }

    @Override
    public List<RainfallRecord> findAll() {
        return JdbcHelper.query("SELECT * FROM rainfall ORDER BY rain_date DESC, id DESC", MAPPER);
    }

    public List<RainfallRecord> findByMonth(int year, int month) {
        return JdbcHelper.query("SELECT * FROM rainfall WHERE rain_date LIKE ?", MAPPER,
                JdbcHelper.monthPattern(year, month));
    }

    @Override
    public void delete(int id) {
        JdbcHelper.update("DELETE FROM rainfall WHERE id = ?", id);
    }
}
