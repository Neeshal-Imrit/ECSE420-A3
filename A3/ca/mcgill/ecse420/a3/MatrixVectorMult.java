import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.Random;

public class MatrixVectorMult {
    static int THRESHOLD = 64;
    static class ParallelTask extends RecursiveAction {
        int iLo, iHi, jLo, jHi;
        double[][] A; double[] x, y;

        ParallelTask(double[][] A, double[] x, double[] y, int iLo, int iHi, int jLo, int jHi) {
            this.A = A; this.x = x; this.y = y;
            this.iLo = iLo; this.iHi = iHi; this.jLo = jLo; this.jHi = jHi;
        }

        @Override
        protected void compute() {
            if (iHi - iLo <= THRESHOLD && jHi - jLo <= THRESHOLD) {
                for (int i = iLo; i < iHi; i++) {
                    double sum = 0;
                    for (int j = jLo; j < jHi; j++) {
                        sum += A[i][j] * x[j];
                    }
                    synchronized (y) { y[i] += sum; } 
                }
            } else {
                int iMid = (iLo + iHi) / 2;
                int jMid = (jLo + jHi) / 2;
                invokeAll(
                    new ParallelTask(A, x, y, iLo, iMid, jLo, jMid),
                    new ParallelTask(A, x, y, iLo, iMid, jMid, jHi),
                    new ParallelTask(A, x, y, iMid, iHi, jLo, jMid),
                    new ParallelTask(A, x, y, iMid, iHi, jMid, jHi)
                );
            }
        }
    }
}