package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 35. */
public class Service35 {
    private final List<String> items = new ArrayList<>();
    private int counter35;
    public Service35(final int initialCount) { this.counter35 = initialCount; }
    public void addItem(final String item) { items.add(item); counter35++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter35; }
    public boolean hasItems() { return !items.isEmpty(); }
}
