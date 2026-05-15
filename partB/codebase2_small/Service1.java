package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 1. */
public class Service1 {
    private final List<String> items = new ArrayList<>();
    private int counter1;
    public Service1(final int initialCount) { this.counter1 = initialCount; }
    public void addItem(final String item) { items.add(item); counter1++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter1; }
    public boolean hasItems() { return !items.isEmpty(); }
}
