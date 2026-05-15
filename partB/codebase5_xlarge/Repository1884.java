package com.example.xlarge;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
/** Repository class 1884. */
public class Repository1884 {
    private final List<String> records = new ArrayList<>();
    private final String tableName;
    private int totalFetched;
    public Repository1884(final String tableName) {
        this.tableName = tableName;
        this.totalFetched = 0;
    }
    public void save(final String record) { records.add(record); }
    public Optional<String> findById(final int id) {
        if (id < 0 || id >= records.size()) { return Optional.empty(); }
        totalFetched++;
        return Optional.of(records.get(id));
    }
    public List<String> findAll() { totalFetched += records.size(); return records; }
    public String getTableName() { return tableName; }
    public int getTotalFetched() { return totalFetched; }
    public int count() { return records.size(); }
}
