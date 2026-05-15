package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 23. */
public class Service23 {
    private final List<String> items = new ArrayList<>();
    private int counter23;
    public Service23(final int initialCount) { this.counter23 = initialCount; }
    public void addItem(final String item) { items.add(item); counter23++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter23; }
    public boolean hasItems() { return !items.isEmpty(); }
}
