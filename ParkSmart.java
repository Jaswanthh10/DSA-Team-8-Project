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

    /* ---------- required output ---------- */
    static void title(String text) {
        System.out.println("\n--- " + text + " ---");
    }

    static void showResults() {
        System.out.println("===== PARKSMART: MALL PARKING REPORT =====");

        int[] plates = {3301, 4410, 3301, 5120, 4410, 6008};
        int[] w1 = reentryFast(plates);
        title("1. Repeat Entries (no exit recorded)");
        System.out.println("Cars entered (plate numbers): " + Arrays.toString(plates));
        System.out.println("Different cars              : " + w1[1]);
        System.out.println("Repeat entries found        : " + w1[0]);
        System.out.println("First plate to repeat       : " + w1[2]);

        char[][] lot = {"...".toCharArray(), ".#.".toCharArray(), "...".toCharArray()};
        title("2. Routes to a Free Slot");
        System.out.println("Parking map (. = open, # = blocked):");
        for (char[] row : lot) System.out.println("    " + new String(row));
        System.out.println("Ways to drive from top-left to bottom-right: " + routesDP(lot));

        int[][] slots = {{1, 0, 1, 1}, {0, 1, 1, 0}, {1, 1, 0, 1}};
        title("3. Free Slots in a Zone");
        System.out.println("Parking grid (1 = free, 0 = taken):");
        for (int[] row : slots) System.out.println("    " + Arrays.toString(row));
        System.out.println("Free slots in rows 1-2, columns 2-3: " + freeFast(buildPrefix(slots), 0, 1, 1, 2));

        int[][] requests = {{1, 3}, {2, 5}, {4, 6}, {5, 9}, {6, 8}, {8, 10}};
        List<int[]> chosen = scheduleEV(requests);
        title("4. EV Charger Bookings");
        System.out.println("Requests received: " + requests.length);
        System.out.println("Bookings accepted: " + chosen.size());
        for (int[] b : chosen) System.out.println("    from time " + b[0] + " to " + b[1]);

        title("5. Parking Fee Slab");
        int slab = feeSlab(SLAB_LIMITS, 135);
        System.out.println("Car stayed: 135 minutes");
        System.out.println("Fee slab  : Slab " + (slab + 1) + " (up to " + SLAB_LIMITS[slab] + " minutes)");

        int[] w12 = simulateGate(new int[]{1, 2, 2, 1, 0, 1, 0}, 2, 1);
        title("6. Entry Gate Queue (1 gate, 2 minutes per car)");
        System.out.println("Cars served                   : " + w12[0]);
        System.out.println("Total waiting time (all cars) : " + w12[1] + " minutes");
        System.out.println("Longest wait for one car      : " + w12[2] + " minutes");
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
        if (args.length > 0 && args[0].equals("bench")) benchmarks();
        else showResults();
    }
}