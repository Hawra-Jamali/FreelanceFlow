public class MyMergeSort {

    // Sorts the array from smallest to largest.
    // Time: O(n log n) in every case. Extra space: O(n).
    @SuppressWarnings("unchecked")
    public static <T extends Comparable<T>> void sort(T[] array) {
        if (array == null || array.length < 2) {
            return;
        }
        T[] helper = (T[]) new Comparable[array.length]; // one helper array, made once
        mergeSort(array, helper, 0, array.length - 1);
    }

    // Splits the range in half, sorts each half, then merges them.
    private static <T extends Comparable<T>> void mergeSort(T[] array, T[] helper, int low, int high) {
        if (low >= high) {
            return; // 0 or 1 item is already sorted
        }
        int mid = (low + high) / 2;
        mergeSort(array, helper, low, mid);
        mergeSort(array, helper, mid + 1, high);
        merge(array, helper, low, mid, high);
    }

    // Merges two sorted halves: [low..mid] and [mid+1..high]. O(n) for the range.
    private static <T extends Comparable<T>> void merge(T[] array, T[] helper, int low, int mid, int high) {
        for (int i = low; i <= high; i++) {
            helper[i] = array[i];
        }
        int left = low;
        int right = mid + 1;
        int k = low;

        while (left <= mid && right <= high) {
            // "<=" takes from the left on ties, which keeps equal items in order (stable).
            if (helper[left].compareTo(helper[right]) <= 0) {
                array[k] = helper[left];
                left++;
            } else {
                array[k] = helper[right];
                right++;
            }
            k++;
        }
        // If the left half has items remaining, copy them. (Right leftovers are already in place.)
        while (left <= mid) {
            array[k] = helper[left];
            left++;
            k++;
        }
    }

    // ================= TESTING ONLY =================

    private static <T> void print(String label, T[] array) {
        StringBuilder sb = new StringBuilder(label);
        for (int i = 0; i < array.length; i++) {
            sb.append(array[i]);
            if (i < array.length - 1) {
                sb.append(", ");
            }
        }
        System.out.println(sb);
    }

    // Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        String[] clients = {"Sara Khan", "Ali Raza", "Zainab Noor", "Bilal Ahmed", "Hina Shah"};
        sort(clients);
        print("Clients A-Z: ", clients);

        Integer[] numbers = {42, 7, 19, 7, 3, 88, 19};
        sort(numbers);
        print("Numbers (with duplicates): ", numbers);

        Integer[] empty = {};
        sort(empty);
        System.out.println("Empty array: length " + empty.length);

        Integer[] single = {5};
        sort(single);
        print("Single item: ", single);

        Integer[] reversed = new Integer[10];
        for (int i = 0; i < reversed.length; i++) {
            reversed[i] = 10 - i;
        }
        sort(reversed);
        print("Reversed input: ", reversed);

        // Stress test: 200,000 random numbers
        java.util.Random random = new java.util.Random(7);
        Integer[] big = new Integer[200000];
        for (int i = 0; i < big.length; i++) {
            big[i] = random.nextInt(1000000);
        }
        sort(big);
        boolean sorted = true;
        for (int i = 1; i < big.length; i++) {
            if (big[i - 1] > big[i]) {
                sorted = false;
                break;
            }
        }
        System.out.println("200,000 numbers sorted correctly: " + sorted);
    }
}