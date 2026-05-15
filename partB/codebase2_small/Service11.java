package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 11. */
public class Service11 {
    private final List<String> items = new ArrayList<>();
    private int counter11;
    public Service11(final int initialCount) { this.counter11 = initialCount; }
    public void addItem(final String item) { items.add(item); counter11++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter11; }
    public boolean hasItems() { return !items.isEmpty(); }
}
