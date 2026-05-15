package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 19. */
public class Service19 {
    private final List<String> items = new ArrayList<>();
    private int counter19;
    public Service19(final int initialCount) { this.counter19 = initialCount; }
    public void addItem(final String item) { items.add(item); counter19++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter19; }
    public boolean hasItems() { return !items.isEmpty(); }
}
