package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 45. */
public class Service45 {
    private final List<String> items = new ArrayList<>();
    private int counter45;
    public Service45(final int initialCount) { this.counter45 = initialCount; }
    public void addItem(final String item) { items.add(item); counter45++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter45; }
    public boolean hasItems() { return !items.isEmpty(); }
}
