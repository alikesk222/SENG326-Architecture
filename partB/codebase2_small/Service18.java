package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 18. */
public class Service18 {
    private final List<String> items = new ArrayList<>();
    private int counter18;
    public Service18(final int initialCount) { this.counter18 = initialCount; }
    public void addItem(final String item) { items.add(item); counter18++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter18; }
    public boolean hasItems() { return !items.isEmpty(); }
}
