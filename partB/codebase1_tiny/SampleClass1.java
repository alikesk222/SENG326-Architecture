package com.example.tiny;
/** Sample class 1 for Checkstyle benchmark. */
public class SampleClass1 {
    private int value1;
    public SampleClass1(int v) { this.value1 = v; }
    public int getValue() { return value1; }
    public void setValue(final int v) { this.value1 = v; }
    public String toString() { return "SampleClass1{value=" + value1 + "}"; }
}
