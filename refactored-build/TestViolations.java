import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.TreeMap;
import java.util.TreeSet;

/** Helper A for coupling checks. */
class HelperA { int val; HelperA(int v) { this.val = v; } }
/** Helper B for coupling checks. */
class HelperB { int val; HelperB(int v) { this.val = v; } }
/** Helper C for coupling checks. */
class HelperC { int val; HelperC(int v) { this.val = v; } }
/** Helper D for coupling checks. */
class HelperD { int val; HelperD(int v) { this.val = v; } }

/**
 * SENG 326 Task 2 - Test file for pre/post refactoring execution demo.
 * This file deliberately contains violations of ALL Metrics and Size checks.
 *
 * Violations triggered:
 *   Metrics: BooleanExpressionComplexity, ClassDataAbstractionCoupling,
 *            ClassFanOutComplexity, CyclomaticComplexity,
 *            JavaNCSS, NPathComplexity
 *   Sizes:   AnonInnerLength, ExecutableStatementCount,
 *            FileLength, LambdaBodyLength, LineLength,
 *            MethodCount, MethodLength, OuterTypeNumber,
 *            ParameterNumber, RecordComponentNumber
 */
public class TestViolations {

    // ClassDataAbstractionCoupling: instantiates > 2 distinct custom types
    // ClassFanOutComplexity: references > 3 distinct classes
    private HelperA ha = new HelperA(1);
    private HelperB hb = new HelperB(2);
    private HelperC hc = new HelperC(3);

    // RecordComponentNumber: > 2 components triggers violation
    record BigRecord(String a, int b, long c) {}

    /**
     * CyclomaticComplexity > 3, NPathComplexity > 5,
     * BooleanExpressionComplexity > 2,
     * MethodLength > 8 lines, ExecutableStatementCount > 5,
     * JavaNCSS > 5.
     */
    public String complexMethod(int x, int y, int z) {
        String result = "";
        // BooleanExpressionComplexity: 3 operators in one expression (> max=2)
        if (x > 0 && y > 0 && z > 0 && ha.val > 0) {
            result = "all positive";
        } else if (x < 0 || y < 0 || z < 0) {
            result = "some negative";
        } else if (x == 0 && y == 0) {
            result = "zeros";
        } else {
            result = "mixed";
        }
        if (result.isEmpty()) {
            result = "unknown";
        }
        return result;
    }

    /**
     * ParameterNumber > 3 params triggers violation.
     */
    public void manyParams(int a, int b, int c, int d) {
        listA.add(String.valueOf(a + b + c + d));
    }

    /**
     * AnonInnerLength > 5 lines.
     */
    public void anonInner() {
        Runnable r = new Runnable() {
            @Override
            public void run() {
                int x = 1;
                int y = 2;
                int z = x + y;
                int w = z * 2;
                System.out.println(w);
                System.out.println(z);
            }
        };
        r.run();
    }

    /**
     * LambdaBodyLength > 3 lines.
     */
    public void longLambda() {
        Runnable r = () -> {
            int a = 1;
            int b = 2;
            int c = a + b;
            int d = c * 3;
            System.out.println(d);
        };
        r.run();
    }

    /**
     * ClassFanOutComplexity: references HelperA-D and ArrayList = 5 types.
     */
    public void fanOut() {
        HelperD hd = new HelperD(4);
        ArrayList<String> tmp = new ArrayList<>();
        tmp.add(String.valueOf(ha.val + hb.val + hc.val + hd.val));
    }

    /** Extra method 1 for MethodCount > 3. */
    public void extraMethod1() { System.out.println("extra1"); }

    /** Extra method 2 for MethodCount > 3. */
    public void extraMethod2() { System.out.println("extra2"); }
}

// OuterTypeNumber: second outer type triggers violation
class SecondOuterClass {
    private LinkedList<String> linked = new LinkedList<>();
    private TreeMap<String, Integer> treeMap = new TreeMap<>();
    private TreeSet<String> treeSet = new TreeSet<>();

    /** ClassFanOutComplexity: references many distinct types. */
    public void fanOutMethod() {
        linked.add("x");
        treeMap.put("k", 1);
        treeSet.add("v");
        ArrayList<String> local = new ArrayList<>();
        local.add("y");
    }
}
