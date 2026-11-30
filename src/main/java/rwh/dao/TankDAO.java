package rwh.dao;

import rwh.model.StorageTank;

import java.util.List;

public class TankDAO implements DAO<StorageTank> {
    private static final JdbcHelper.RowMapper<StorageTank> MAPPER = rs -> new StorageTank(
            rs.getInt("id"), rs.getInt("building_id"), rs.getDouble("capacity"), rs.getDouble("current_level"));

    /** Insert, or update capacity/level if the building already has a tank (one tank per building). */
    @Override
    public int insert(StorageTank t) {
        return JdbcHelper.insert(
                "INSERT INTO tank(building_id, capacity, current_level) VALUES(?,?,?) " +
                "ON CONFLICT(building_id) DO UPDATE SET capacity = excluded.capacity, " +
                "current_level = excluded.current_level",
                t.getBuildingId(), t.getCapacityL(), t.getCurrentLevelL());
    }

    @Override
    public List<StorageTank> findAll() {
        return JdbcHelper.query("SELECT * FROM tank ORDER BY building_id", MAPPER);
    }

    public StorageTank findByBuilding(int buildingId) {
        List<StorageTank> list = JdbcHelper.query("SELECT * FROM tank WHERE building_id = ?", MAPPER, buildingId);
        return list.isEmpty() ? null : list.get(0);
    }

    public void updateLevel(int tankId, double level) {
        JdbcHelper.update("UPDATE tank SET current_level = ? WHERE id = ?", level, tankId);
    }

    @Override
    public void delete(int id) {
        JdbcHelper.update("DELETE FROM tank WHERE id = ?", id);
    }
}
