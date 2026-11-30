package rwh.dao;

import rwh.model.UsageRecord;

import java.time.LocalDate;
import java.util.List;

public class UsageDAO implements DAO<UsageRecord> {
    private static final JdbcHelper.RowMapper<UsageRecord> MAPPER = rs -> new UsageRecord(
            rs.getInt("id"), rs.getInt("building_id"), LocalDate.parse(rs.getString("use_date")),
            rs.getDouble("litres"), rs.getString("purpose"));

    @Override
    public int insert(UsageRecord u) {
        return JdbcHelper.insert("INSERT INTO usage_log(building_id, use_date, litres, purpose) VALUES(?,?,?,?)",
                u.buildingId(), u.date().toString(), u.litres(), u.purpose());
    }

    @Override
    public List<UsageRecord> findAll() {
        return JdbcHelper.query("SELECT * FROM usage_log ORDER BY use_date DESC, id DESC", MAPPER);
    }

    public List<UsageRecord> findByMonth(int year, int month) {
        return JdbcHelper.query("SELECT * FROM usage_log WHERE use_date LIKE ?", MAPPER,
                JdbcHelper.monthPattern(year, month));
    }

    public List<UsageRecord> findByYear(int year) {
        return JdbcHelper.query("SELECT * FROM usage_log WHERE use_date LIKE ?", MAPPER,
                JdbcHelper.yearPattern(year));
    }

    @Override
    public void delete(int id) {
        JdbcHelper.update("DELETE FROM usage_log WHERE id = ?", id);
    }
}
