package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 17. */
public class Service17 {
    private final List<String> items = new ArrayList<>();
    private int counter17;
    public Service17(final int initialCount) { this.counter17 = initialCount; }
    public void addItem(final String item) { items.add(item); counter17++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter17; }
    public boolean hasItems() { return !items.isEmpty(); }
}
