package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 8. */
public class Service8 {
    private final List<String> items = new ArrayList<>();
    private int counter8;
    public Service8(final int initialCount) { this.counter8 = initialCount; }
    public void addItem(final String item) { items.add(item); counter8++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter8; }
    public boolean hasItems() { return !items.isEmpty(); }
}
