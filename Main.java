import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class Main {

    private static final int INSERT_COUNT = 10_000;
    private static final int SEARCH_COUNT = 100;
    private static final int DELETE_COUNT = 1_000;
    private static final Path OUTPUT_DIR = Paths.get("benchmark-results");

    private static final class Record {
        final String phase;
        final int index;
        final int value;
        final long timeNanos;
        final long operations;

        Record(String phase, int index, int value, long timeNanos, long operations) {
            this.phase = phase;
            this.index = index;
            this.value = value;
            this.timeNanos = timeNanos;
            this.operations = operations;
        }

        String toCsvRow() {
            return phase + "," + index + "," + value + "," + timeNanos + "," + operations;
        }
    }

    public static void main(String[] args) throws IOException {
        Random random = new Random();
        Integer[] values = createRandomSequence(INSERT_COUNT, random);

        TwoThreeTree<Integer> tree = new TwoThreeTree<>();

        List<Record> insertRecords = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            tree.resetOperationCount();
            long start = System.nanoTime();
            tree.insert(values[i]);
            long elapsed = System.nanoTime() - start;
            insertRecords.add(new Record("insert", i + 1, values[i], elapsed, tree.getOperationCount()));
        }

        Integer[] searchValues = sampleValues(values, SEARCH_COUNT, random);
        List<Record> searchRecords = new ArrayList<>();
        for (int i = 0; i < searchValues.length; i++) {
            tree.resetOperationCount();
            long start = System.nanoTime();
            boolean found = tree.contains(searchValues[i]);
            long elapsed = System.nanoTime() - start;
            searchRecords.add(new Record("search", i + 1, searchValues[i], elapsed, tree.getOperationCount()));
            if (!found) throw new IllegalStateException("Search failed: " + searchValues[i]);
        }

        Integer[] deleteValues = sampleValues(values, DELETE_COUNT, random);
        List<Record> deleteRecords = new ArrayList<>();
        for (int i = 0; i < deleteValues.length; i++) {
            tree.resetOperationCount();
            long start = System.nanoTime();
            tree.delete(deleteValues[i]);
            long elapsed = System.nanoTime() - start;
            deleteRecords.add(new Record("delete", i + 1, deleteValues[i], elapsed, tree.getOperationCount()));
        }

        Files.createDirectories(OUTPUT_DIR);
        writeCsv(OUTPUT_DIR.resolve("insert.csv"), insertRecords);
        writeCsv(OUTPUT_DIR.resolve("search.csv"), searchRecords);
        writeCsv(OUTPUT_DIR.resolve("delete.csv"), deleteRecords);
        writeSummary(OUTPUT_DIR.resolve("summary.csv"), insertRecords, searchRecords, deleteRecords);

        System.out.println("Benchmark completed. Results in: " + OUTPUT_DIR.toAbsolutePath());
        printSummary("insert", insertRecords);
        printSummary("search", searchRecords);
        printSummary("delete", deleteRecords);
    }

    private static Integer[] createRandomSequence(int size, Random random) {
        Integer[] values = new Integer[size];
        for (int i = 0; i < size; i++) values[i] = i;
        for (int i = size - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Integer t = values[i];
            values[i] = values[j];
            values[j] = t;
        }
        return values;
    }

    private static Integer[] sampleValues(Integer[] source, int count, Random random) {
        Integer[] copy = Arrays.copyOf(source, source.length);
        for (int i = copy.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Integer t = copy[i];
            copy[i] = copy[j];
            copy[j] = t;
        }
        return Arrays.copyOf(copy, count);
    }

    private static void writeCsv(Path path, List<Record> records) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("phase,index,value,time_nanos,operations");
        for (Record r : records) lines.add(r.toCsvRow());
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    private static void writeSummary(Path path,
                                     List<Record> insertRecords,
                                     List<Record> searchRecords,
                                     List<Record> deleteRecords) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("phase,avg_time_nanos,avg_operations,count");
        lines.add(summaryRow("insert", insertRecords));
        lines.add(summaryRow("search", searchRecords));
        lines.add(summaryRow("delete", deleteRecords));
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    private static String summaryRow(String phase, List<Record> records) {
        double avgTime = records.stream().mapToLong(r -> r.timeNanos).average().orElse(0);
        double avgOps = records.stream().mapToLong(r -> r.operations).average().orElse(0);
        return phase + "," + avgTime + "," + avgOps + "," + records.size();
    }

    private static void printSummary(String phase, List<Record> records) {
        double avgTime = records.stream().mapToLong(r -> r.timeNanos).average().orElse(0);
        double avgOps = records.stream().mapToLong(r -> r.operations).average().orElse(0);
        System.out.println(phase + ": avg_time=" + avgTime + " ns, avg_ops=" + avgOps);
    }
}

