package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 21. */
public class Service21 {
    private final List<String> items = new ArrayList<>();
    private int counter21;
    public Service21(final int initialCount) { this.counter21 = initialCount; }
    public void addItem(final String item) { items.add(item); counter21++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter21; }
    public boolean hasItems() { return !items.isEmpty(); }
}
