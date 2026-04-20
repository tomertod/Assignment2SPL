package memory;

public class SharedMatrix {

    private volatile SharedVector[] vectors = {}; // underlying vectors

    public SharedMatrix() {
        // TODO: initialize empty matrix
        vectors = new SharedVector[0];
    }

    public SharedMatrix(double[][] matrix) {
        // TODO: construct matrix as row-major SharedVectors
        this.vectors = new SharedVector[matrix.length];
        for(int i = 0; i < matrix.length; i++) {
            this.vectors[i] = new SharedVector(matrix[i], VectorOrientation.ROW_MAJOR);
        }
    }

    public void loadRowMajor(double[][] matrix) {
        // TODO: replace internal data with new row-major matrix
        if (matrix == null || matrix.length == 0) return;
        SharedVector[] newVectors = new SharedVector[matrix.length]; 
        for(int i = 0; i < matrix.length; i++) {
            newVectors[i] = new SharedVector(matrix[i], VectorOrientation.ROW_MAJOR);
        }
        this.vectors = newVectors;
    }

    public void loadColumnMajor(double[][] matrix) {
        // TODO: replace internal data with new column-major matrix
        if (matrix == null || matrix.length == 0) return;
        int rows = matrix.length;
        int cols = matrix[0].length;  
        SharedVector[] newVectors = new SharedVector[cols]; // building the new vectors array
        for(int j = 0; j < cols; j++)
        {
            double[] colData = new double[rows];
            for(int i = 0; i < rows; i++)
            {
                colData[i] = matrix[i][j]; // copying each data from the i'th row and j'th column
            }
            newVectors[j] = new SharedVector(colData, VectorOrientation.COLUMN_MAJOR); // initialize the vector
        }
        this.vectors = newVectors; // update the matrix's vectors as newVectors
    }

    public double[][] readRowMajor() {
        // TODO: return matrix contents as a row-major double[][]
        SharedVector[] localVecs = this.vectors; // local copy
        acquireAllVectorReadLocks(localVecs); // we lock all of our vectors for reading
        try {
            if(localVecs == null || localVecs.length == 0) return new double [0][0];
            boolean isRowMajor = localVecs[0].getOrientation() == VectorOrientation.ROW_MAJOR;
            int rows = isRowMajor ? localVecs.length : localVecs[0].length();
            int cols = isRowMajor ? localVecs[0].length() : localVecs.length;
            // if isRowMajor is true, then number of rows is the number of vectors,
            // else, it's the number of elements in each vector
            double[][] result = new double[rows][cols];

            for(int i = 0; i < localVecs.length; i++) {
                for(int j = 0; j < localVecs[i].length(); j++) {
                    if(isRowMajor) {
                        result[i][j] = localVecs[i].get(j);
                    } else { // the matrix is stored in column-major, so we swap i and j
                        result[j][i] = localVecs[i].get(j);
                    }
                }
            }
            return result;
        }
        finally {
            releaseAllVectorReadLocks(localVecs); // release all read locks
        }
    }
    // I changed the vectors -> localVecs
    public SharedVector get(int index) {
        // TODO: return vector at index
        return vectors[index];
    }

    public int length() {
        // TODO: return number of stored vectors
        return vectors.length;
    }

    public VectorOrientation getOrientation() {
        // TODO: return orientation
        if(vectors == null || vectors.length == 0) {
            throw new IllegalStateException( "Matrix is empty, no orientation defined. ");
        }
        return vectors[0].getOrientation();
    }

    private void acquireAllVectorReadLocks(SharedVector[] vecs) {
        // TODO: acquire read lock for each vector
        if(vecs == null) return;
        for(SharedVector vec : vecs)
            {
                if(vec != null) {
                    vec.readLock(); // aquiring read lock for each vector in vecs
                }   
            } 
    }

    private void releaseAllVectorReadLocks(SharedVector[] vecs) {
        // TODO: release read locks
        if(vecs == null) return;
        for(SharedVector vec : vecs)
        {
            if(vec != null) {
                vec.readUnlock(); // releasing read lock for each vector in vecs
            }   
        }
    }

    private void acquireAllVectorWriteLocks(SharedVector[] vecs) {
        // TODO: acquire write lock for each vector
        if(vecs == null) return;
        for(SharedVector vec : vecs)
        {
            if(vec != null) {
                vec.writeLock(); // aquiring write lock for each vector in vecs
            }   
        }
    }

    private void releaseAllVectorWriteLocks(SharedVector[] vecs) {
        // TODO: release write locks
        if(vecs == null) return;
        for(SharedVector vec : vecs)       
        {
            if(vec != null) {
                vec.writeUnlock(); // releasing write lock for each vector in vecs
            }   
        }
    }
}
