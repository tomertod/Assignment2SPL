package spl.lae;

import parser.*;
import memory.*;
import scheduling.*;

import java.util.ArrayList;
import java.util.List;

public class LinearAlgebraEngine {

    private SharedMatrix leftMatrix = new SharedMatrix();
    private SharedMatrix rightMatrix = new SharedMatrix();
    private TiredExecutor executor;

    public LinearAlgebraEngine(int numThreads) {
        // TODO: create executor with given thread count
        this.executor = new TiredExecutor(  numThreads);
    }

    public ComputationNode run(ComputationNode computationRoot) {
    computationRoot.associativeNesting(); 
    
    try {
        while (true) {
            ComputationNode target = computationRoot.findResolvable();
            if (target == null) {
                System.out.println(getWorkerReport());
                return computationRoot; 
            }
            loadAndCompute(target); 
        }
    } finally {
        try {
            executor.shutdown();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Shutdown interrupted");
        }
    }
}

    public void loadAndCompute(ComputationNode node) {
    List<ComputationNode> children = node.getChildren();

    int numChildren = children.size();
    if (node.getNodeType() == ComputationNodeType.TRANSPOSE || node.getNodeType() == ComputationNodeType.NEGATE) {
        if (numChildren != 1) {
            throw new IllegalArgumentException("Unary operator requires 1 operand");
        }
    }

    leftMatrix.loadRowMajor(children.get(0).getMatrix());
    if (numChildren > 1) {
        double[][] rightData = children.get(1).getMatrix();
        if (node.getNodeType() == ComputationNodeType.MULTIPLY) {
            rightMatrix.loadColumnMajor(rightData);
        } else {
            if (leftMatrix.length() != rightData.length || leftMatrix.get(0).length() != rightData[0].length) {
                throw new IllegalArgumentException("Matrices dimensions do not match for addition");
            }
            rightMatrix.loadRowMajor(rightData);
        }
    }

    List<Runnable> tasks = null;
    switch (node.getNodeType()) {
        case ADD: tasks = createAddTasks(); break;
        case MULTIPLY: tasks = createMultiplyTasks(); break;
        case NEGATE: tasks = createNegateTasks(); break;
        case TRANSPOSE: tasks = createTransposeTasks(); break;
        default: throw new IllegalArgumentException("Unsupported operation");
    }

    Runnable lastTask = null;
    if (node.getNodeType() == ComputationNodeType.MULTIPLY || node.getNodeType() == ComputationNodeType.TRANSPOSE) {
        lastTask = tasks.remove(tasks.size() - 1);
    }
    executor.submitAll(tasks);

    if (lastTask != null) {
        lastTask.run();
    }

    node.resolve(leftMatrix.readRowMajor());
}

    public List<Runnable> createAddTasks() {
        // TODO: return tasks that perform row-wise addition
        List<Runnable> tasks = new ArrayList<>();
        int numRows = leftMatrix.length();
        for(int i =0; i < numRows; i++)
        {
            final int rowInd = i;
            tasks.add(() -> {
                SharedVector v1 = leftMatrix.get(rowInd);
                SharedVector v2 = rightMatrix.get(rowInd);
                v1.add(v2);                         
            });
        }
        return tasks;
    }

    public List<Runnable> createMultiplyTasks() {
        // TODO: return tasks that perform row × matrix multiplication
        List<Runnable> tasks = new ArrayList<>();
        int colsA = leftMatrix.get(0).length();
        int rowsB = rightMatrix.length(); // because of loadAndCompute, if we need
        // to multiply, rightMatrix is already in column-major

        int rowsA = leftMatrix.length();
        int colsB = rightMatrix.get(0).length();

        if(colsA != rowsB) throw new IllegalArgumentException
        ("Matrices dimensions do not match for multiplication");
        double[][] resultRow = new double[rowsA][colsB];
        for(int i = 0; i < rowsA; i++)
        {
            final int ind = i;
            tasks.add(() -> {
                SharedVector v1 = leftMatrix.get(ind);
                for(int j = 0; j < colsB; j++)
                {
                    SharedVector v2 = rightMatrix.get(j);
                    resultRow[ind][j] = v1.dot(v2);
                }
            });
        }
        tasks.add(() -> { leftMatrix.loadRowMajor(resultRow);});
        return tasks;
    }

    public List<Runnable> createNegateTasks() {
        // TODO: return tasks that negate rows
        List<Runnable> tasks = new ArrayList<>();
        int numRows = leftMatrix.length();  
        for(int i = 0; i < numRows; i++)
        {
            final int rowInd = i;
            tasks.add(() -> {
                SharedVector v1 = leftMatrix.get(rowInd);
                v1.negate();                         
            });
        }
        return tasks;
    }

    public List<Runnable> createTransposeTasks() {
    List<Runnable> tasks = new ArrayList<>();
    int rows = leftMatrix.length();
    int cols = leftMatrix.get(0).length();

    double[][] resultCol = new double[cols][rows];

    for(int i = 0; i < rows; i++) {
        final int rowInd = i;
        tasks.add(() -> {
            SharedVector v1 = leftMatrix.get(rowInd);
            for(int j = 0; j < cols; j++) {
                resultCol[j][rowInd] = v1.get(j);
            }
        });
    }
    
    tasks.add(() -> { 
        leftMatrix.loadRowMajor(resultCol); 
    });
    
    return tasks;
}
    

    public String getWorkerReport() {
        // TODO: return summary of worker activity
        return executor.getWorkerReport();
    }
}
