package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 10. */
public class Service10 {
    private final List<String> items = new ArrayList<>();
    private int counter10;
    public Service10(final int initialCount) { this.counter10 = initialCount; }
    public void addItem(final String item) { items.add(item); counter10++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter10; }
    public boolean hasItems() { return !items.isEmpty(); }
}
