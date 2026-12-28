import java.util.*;

/** ParkSmart: Mall Parking Occupancy (console prototype, Java 11+). */
public class ParkSmart {
    static final int MAX_PLATE = 10000;   // plate IDs are 0..9999

    /* ---------- LCG synthetic data. Replace constants with your course's values. ---------- */
    static long seed = 12345;
    static int nextInt(int bound) {
        seed = (1103515245L * seed + 12345L) % 2147483648L;
        return (int) ((seed >> 16) % bound);
    }

    static long ops;   // basic operation counter for benchmarks

    /* ---------- W1: re-entry without exit. Returns {repeats, distinct, firstRepeat or -1} ---------- */
    static int[] reentryFast(int[] plates) {            // O(n + MAX_PLATE)
        int[] count = new int[MAX_PLATE];
        int repeats = 0, distinct = 0, first = -1;
        for (int p : plates) {
            ops++;
            if (count[p]++ == 0) distinct++;
            else {
                repeats++;
                if (first == -1) first = p;
            }
        }
        return new int[]{repeats, distinct, first};
    }

    static int[] reentrySlow(int[] plates) {            // O(n^2) baseline
        int repeats = 0, distinct = 0, first = -1;
        for (int i = 0; i < plates.length; i++) {
            boolean seen = false;
            for (int j = 0; j < i && !seen; j++) {
                ops++;
                seen = plates[j] == plates[i];
            }
            if (!seen) distinct++;
            else {
                repeats++;
                if (first == -1) first = plates[i];
            }
        }
        return new int[]{repeats, distinct, first};
    }

    /* ---------- W4: right/down routes from top-left to bottom-right ('#' = blocked) ---------- */
    static final long MOD = 1_000_000_007L;

    static long routesDP(char[][] g) {                  // O(RC)
        int cols = g[0].length;
        long[] dp = new long[cols];
        dp[0] = 1;
        for (char[] row : g) {
            for (int c = 0; c < cols; c++) {
                ops++;
                if (row[c] == '#') dp[c] = 0;
                else if (c > 0) dp[c] = (dp[c] + dp[c - 1]) % MOD;
            }
        }
        return dp[cols - 1];
    }

    static long routesPlain(char[][] g, int r, int c) { // exponential baseline
        ops++;
        if (r >= g.length || c >= g[0].length || g[r][c] == '#') return 0;
        if (r == g.length - 1 && c == g[0].length - 1) return 1;
        return (routesPlain(g, r + 1, c) + routesPlain(g, r, c + 1)) % MOD;
    }

    /* ---------- W5: free slots in a block (1 = free, 0 = taken) ---------- */
    static int[][] buildPrefix(int[][] g) {             // O(RC)
        int[][] p = new int[g.length + 1][g[0].length + 1];
        for (int r = 0; r < g.length; r++)
            for (int c = 0; c < g[0].length; c++) {
                ops++;
                p[r + 1][c + 1] = g[r][c] + p[r][c + 1] + p[r + 1][c] - p[r][c];
            }
        return p;
    }

    static int freeFast(int[][] p, int r1, int c1, int r2, int c2) {   // O(1)
        ops++;
        return p[r2 + 1][c2 + 1] - p[r1][c2 + 1] - p[r2 + 1][c1] + p[r1][c1];
    }

    static int freeSlow(int[][] g, int r1, int c1, int r2, int c2) {   // O(block)
        int sum = 0;
        for (int r = r1; r <= r2; r++)
            for (int c = c1; c <= c2; c++) {
                ops++;
                sum += g[r][c];
            }
        return sum;
    }

    /* ---------- W6: most non-overlapping bookings on one charger, {start, end} ---------- */
    static List<int[]> scheduleEV(int[][] requests) {   // O(n log n)
        int[][] sorted = requests.clone();
        Arrays.sort(sorted, Comparator.comparingInt((int[] a) -> a[1]));
        List<int[]> chosen = new ArrayList<>();
        int freeAt = Integer.MIN_VALUE;
        for (int[] b : sorted)
            if (b[0] >= freeAt) {
                chosen.add(b);
                freeAt = b[1];
            }
        return chosen;
    }

    /* ---------- W8: first slab whose upper limit >= stay; returns length if beyond all ---------- */
    static final int[] SLAB_LIMITS = {60, 120, 180, 240, 360};   // minutes

    static int feeSlab(int[] limits, int stay) {        // O(log s)
        int lo = 0, hi = limits.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (limits[mid] < stay) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /* ---------- W12: FIFO gate queue. arrivals[t] = cars at minute t. {served, totalWait, maxWait} ---------- */
    static int[] simulateGate(int[] arrivals, int service, int gates) {
        ArrayDeque<Integer> queue = new ArrayDeque<>();  // arrival times
        int[] freeAt = new int[gates];
        int served = 0, total = 0, max = 0;
        for (int t = 0; t < arrivals.length || !queue.isEmpty(); t++) {
            if (t < arrivals.length)
                for (int i = 0; i < arrivals[t]; i++) queue.add(t);
            for (int g = 0; g < gates; g++)
                if (freeAt[g] <= t && !queue.isEmpty()) {
                    int wait = t - queue.poll();
                    total += wait;
                    max = Math.max(max, wait);
                    served++;
                    freeAt[g] = t + service;
                }
        }
        return new int[]{served, total, max};
    }

    /* ---------- tests ---------- */
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) throw new AssertionError(name);
    }

    static void runTests() {
        int[] plates = {3301, 4410, 3301, 5120, 4410, 6008};
        check("W1 re-entry", Arrays.equals(reentryFast(plates), new int[]{2, 4, 3301}));
        check("W1 matches baseline", Arrays.equals(reentryFast(plates), reentrySlow(plates)));
        check("W1 empty log", Arrays.equals(reentryFast(new int[0]), new int[]{0, 0, -1}));

        char[][] lot = {"...".toCharArray(), ".#.".toCharArray(), "...".toCharArray()};
        check("W4 routes = 2", routesDP(lot) == 2 && routesPlain(lot, 0, 0) == 2);
        check("W4 blocked start", routesDP(new char[][]{{'#', '.'}}) == 0);

        int[][] slots = {{1, 0, 1, 1}, {0, 1, 1, 0}, {1, 1, 0, 1}};
        int[][] pre = buildPrefix(slots);
        check("W5 block = 3", freeFast(pre, 0, 1, 1, 2) == 3 && freeSlow(slots, 0, 1, 1, 2) == 3);

        int[][] requests = {{1, 3}, {2, 5}, {4, 6}, {5, 9}, {6, 8}, {8, 10}};
        check("W6 bookings = 4", scheduleEV(requests).size() == 4);

        check("W8 135 min -> slab 2", feeSlab(SLAB_LIMITS, 135) == 2);
        check("W8 exact limit", feeSlab(SLAB_LIMITS, 120) == 1);
        check("W8 over last slab", feeSlab(SLAB_LIMITS, 400) == SLAB_LIMITS.length);

        int[] arrivals = {1, 2, 2, 1, 0, 1, 0};
        check("W12 one gate", Arrays.equals(simulateGate(arrivals, 2, 1), new int[]{7, 28, 7}));
        int[] two = simulateGate(arrivals, 2, 2);
        System.out.println("      2 gates: served=" + two[0] + " totalWait=" + two[1] + "m max=" + two[2] + "m");
    }

    /* ---------- doubling experiments (operation counts) ---------- */
    static void benchmarks() {
        System.out.println("\nW1: n, linear-array ops, nested-loop ops");
        for (int n = 1000; n <= 8000; n *= 2) {
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = nextInt(MAX_PLATE);
            ops = 0; reentryFast(a); long fast = ops;
            ops = 0; reentrySlow(a);
            System.out.println(n + "  " + fast + "  " + ops);
        }
        System.out.println("\nW4: size, DP ops, plain recursion ops (open grid)");
        for (int n = 4; n <= 12; n += 2) {
            char[][] g = new char[n][n];
            for (char[] row : g) Arrays.fill(row, '.');
            ops = 0; routesDP(g); long fast = ops;
            ops = 0; routesPlain(g, 0, 0);
            System.out.println(n + "x" + n + "  " + fast + "  " + ops);
        }
        System.out.println("\nW5: size, prefix ops (build + 1000 queries), re-sum ops");
        for (int n = 16; n <= 128; n *= 2) {
            int[][] g = new int[n][n];
            for (int[] row : g)
                for (int c = 0; c < n; c++) row[c] = nextInt(2);
            ops = 0;
            int[][] p = buildPrefix(g);
            for (int q = 0; q < 1000; q++) freeFast(p, 0, 0, n - 1, n - 1);
            long fast = ops;
            ops = 0;
            for (int q = 0; q < 1000; q++) freeSlow(g, 0, 0, n - 1, n - 1);
            System.out.println(n + "x" + n + "  " + fast + "  " + ops);
        }
    }

    public static void main(String[] args) {
        runTests();
        benchmarks();
    }
}
