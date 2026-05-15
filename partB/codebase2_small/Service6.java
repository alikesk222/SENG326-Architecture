package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 6. */
public class Service6 {
    private final List<String> items = new ArrayList<>();
    private int counter6;
    public Service6(final int initialCount) { this.counter6 = initialCount; }
    public void addItem(final String item) { items.add(item); counter6++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter6; }
    public boolean hasItems() { return !items.isEmpty(); }
}
