package memory;

import java.util.concurrent.locks.ReadWriteLock;

public class SharedVector {

    private double[] vector;
    private VectorOrientation orientation;
    private ReadWriteLock lock = new java.util.concurrent.locks.ReentrantReadWriteLock();

    public SharedVector(double[] vector, VectorOrientation orientation) {
        // TODO: store vector data and its orientation
        this.vector = vector;
        this.orientation = orientation;
    }

    public double get(int index) {
        // TODO: return element at index (read-locked)
        this.readLock(); // locked so we can read the value without interference from another thread
        try {
            if(index < 0 || index >= vector.length) {
                throw new IndexOutOfBoundsException("Index: " + index + ", Length: " + vector.length);
            }
            double value = vector[index];
            return value;
        }
        finally {
            this.readUnlock();
        }
    }

    public int length() {
    this.readLock(); // locked so we can read the length without interference from another thread
    try { return vector.length; }
    finally { this.readUnlock();
    }
}

    public VectorOrientation getOrientation() {
        // TODO: return vector orientation
        return orientation;
    }

    public void writeLock() {
        // TODO: acquire write lock
        lock.writeLock().lock(); // lockes so we can use the vector for writing
    }

    public void writeUnlock() {
        // TODO: release write lock
        lock.writeLock().unlock();
    }

    public void readLock() {
        // TODO: acquire read lock
        lock.readLock().lock(); //  locked so we can read the value without interference from another thread          
    }

    public void readUnlock() {
        // TODO: release read lock
        lock.readLock().unlock();
    }

    public void transpose() {
        // TODO: transpose vector
        this.writeLock(); // locked so we can change the orientation without interference from another thread
        try {
            if(this.orientation == VectorOrientation.ROW_MAJOR) this.orientation = VectorOrientation.COLUMN_MAJOR;
            else this.orientation = VectorOrientation.ROW_MAJOR;
        }
        finally {
            this.writeUnlock();
        } 
    }

    public void add(SharedVector other) {
        // TODO: add two vectors
        SharedVector first = this;
        SharedVector second = other;
        if (System.identityHashCode(this) > System.identityHashCode(other)) {
        first = other;
        second = this;
    }
        first.writeLock();
        second.writeLock(); // both vectors being locked for writing so no other thread can interfere
        try {
            if(this.vector.length != other.vector.length) {
            throw new IllegalArgumentException("Vectors must be of the same length to add.");
        }
        for (int i = 0; i < this.vector.length; i++) {
            this.vector[i] += other.vector[i];
        }
        }
        finally {
            second.writeUnlock();
            first.writeUnlock();
        }
    }

    public void negate() {
        // TODO: negate vector
        this.writeLock(); // locked so we can change the vector values without interference from another thread
        try {
            for(int i = 0; i < this.length(); i++) {
                this.vector[i] = -this.vector[i];
            }
        }
        finally {
            this.writeUnlock();
        } 
    }

    public double dot(SharedVector other) {
        // TODO: compute dot product (row · column)
        if(this.length() != other.length() || this.orientation == other.orientation) {
            throw new IllegalArgumentException("Vectors must be of the same length to compute dot product.");
        }
        SharedVector first = this;
        SharedVector second = other;
        if(System.identityHashCode(this) > System.identityHashCode(other)) {
        first = other;
        second = this;
        }
        first.readLock();
        second.readLock(); // both locked for reading so no other thread can interfere
        double result = 0;
        try {
            for(int i = 0; i < this.vector.length; i++) {
            result += this.vector[i] * other.vector[i];
        }
        return result;
        }
        finally {
            second.readUnlock();
            first.readUnlock();
        }
    }

    public void vecMatMul(SharedMatrix matrix) {
        // TODO: compute row-vector × matrix
        if(vector.length != matrix.length()) {
            throw new IllegalArgumentException("Vector length must match matrix row count for multiplication.");
        }
        // else
        double[][] matData = matrix.readRowMajor(); // read matrix data in row-major order
        if (matData == null || matData.length == 0) return;
        this.writeLock(); // locked so we can change the vector values without interference from another thread
        try {
            double[] result = new double[matData[0].length]; // number of columns in matrix
            for(int i =0; i < matData[0].length; i++) { // for each column
                result[i] = 0;
                for(int j =0; j < matData.length; j++) { // for each row
                    result[i] += this.vector[j] * matData[j][i];
                }
            }
            this.vector = result; 
            this.orientation = VectorOrientation.ROW_MAJOR;
        }
        finally {
            this.writeUnlock();
        }
    }
}
