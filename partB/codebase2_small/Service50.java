package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 50. */
public class Service50 {
    private final List<String> items = new ArrayList<>();
    private int counter50;
    public Service50(final int initialCount) { this.counter50 = initialCount; }
    public void addItem(final String item) { items.add(item); counter50++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter50; }
    public boolean hasItems() { return !items.isEmpty(); }
}
