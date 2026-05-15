package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 20. */
public class Service20 {
    private final List<String> items = new ArrayList<>();
    private int counter20;
    public Service20(final int initialCount) { this.counter20 = initialCount; }
    public void addItem(final String item) { items.add(item); counter20++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter20; }
    public boolean hasItems() { return !items.isEmpty(); }
}
