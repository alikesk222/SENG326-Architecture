package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 40. */
public class Service40 {
    private final List<String> items = new ArrayList<>();
    private int counter40;
    public Service40(final int initialCount) { this.counter40 = initialCount; }
    public void addItem(final String item) { items.add(item); counter40++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter40; }
    public boolean hasItems() { return !items.isEmpty(); }
}
