package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 14. */
public class Service14 {
    private final List<String> items = new ArrayList<>();
    private int counter14;
    public Service14(final int initialCount) { this.counter14 = initialCount; }
    public void addItem(final String item) { items.add(item); counter14++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter14; }
    public boolean hasItems() { return !items.isEmpty(); }
}
