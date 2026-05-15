package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 24. */
public class Service24 {
    private final List<String> items = new ArrayList<>();
    private int counter24;
    public Service24(final int initialCount) { this.counter24 = initialCount; }
    public void addItem(final String item) { items.add(item); counter24++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter24; }
    public boolean hasItems() { return !items.isEmpty(); }
}
