package ca.mcgill.ecse420.a3;

import java.util.concurrent.RecursiveAction;
import java.util.concurrent.ForkJoinPool;

public class MultiplyParallel extends RecursiveAction {
    private double[][] A;
    private double[] x;
    private double[] y;
    private int rowStart, rowEnd;
    private int threshold;

    public MultiplyParallel(double[][] A, double[] x, double[] y, int rowStart, int rowEnd, int threshold) {
        this.A = A;
        this.x = x;
        this.y = y;
        this.rowStart = rowStart;
        this.rowEnd = rowEnd;
        this.threshold = threshold;
    }

    @Override
    protected void compute() {
        int range = rowEnd - rowStart;
        if (range <= threshold) {
            for (int i = rowStart; i < rowEnd; i++) {
                double sum = 0;
                for (int j = 0; j < x.length; j++) {
                    sum += A[i][j] * x[j];
                }
                y[i] = sum;
            }
        } else {
            int mid = rowStart + range / 2;
            invokeAll(new MultiplyParallel(A, x, y, rowStart, mid, threshold),
                      new MultiplyParallel(A, x, y, mid, rowEnd, threshold));
        }
    }

    public static void main(String[] args) {
        int n = 4000;
        double[][] A = new double[n][n];
        double[] x = new double[n];
        for(int i=0; i<n; i++) { x[i] = Math.random(); for(int j=0; j<n; j++) A[i][j] = Math.random(); }

        // Sequential
        long start = System.currentTimeMillis();
        double[] ySeq = MultiplySequential.multiplySequential(A, x);
        long end = System.currentTimeMillis();
        System.out.println("Sequential Time: " + (end - start) + "ms");

        // Parallel
        int[] thresholds = {1, 2 ,3 ,10, 100, 500, 1000, 4000};
        for (int t : thresholds) {
            double[] yPar = new double[n];
            ForkJoinPool pool = new ForkJoinPool();
            start = System.currentTimeMillis();
            pool.invoke(new MultiplyParallel(A, x, yPar, 0, n, t));
            end = System.currentTimeMillis();
            System.out.println("Parallel (Threshold " + t + "): " + (end - start) + "ms");
        }
    }
}