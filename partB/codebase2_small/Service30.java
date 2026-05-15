package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 30. */
public class Service30 {
    private final List<String> items = new ArrayList<>();
    private int counter30;
    public Service30(final int initialCount) { this.counter30 = initialCount; }
    public void addItem(final String item) { items.add(item); counter30++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter30; }
    public boolean hasItems() { return !items.isEmpty(); }
}
