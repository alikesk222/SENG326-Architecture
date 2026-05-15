package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 37. */
public class Service37 {
    private final List<String> items = new ArrayList<>();
    private int counter37;
    public Service37(final int initialCount) { this.counter37 = initialCount; }
    public void addItem(final String item) { items.add(item); counter37++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter37; }
    public boolean hasItems() { return !items.isEmpty(); }
}
